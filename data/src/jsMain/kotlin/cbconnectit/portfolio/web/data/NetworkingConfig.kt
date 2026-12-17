package cbconnectit.portfolio.web.data

import cbconnectit.portfolio.web.data.NetworkingConfig.onAuthFailureCallback
import cbconnectit.portfolio.web.data.NetworkingConfig.refreshTokenCallback
import cbconnectit.portfolio.web.data.extensions.parseData
import cbconnectit.portfolio.web.data.models.NetworkResponse
import cbconnectit.portfolio.web.data.models.dto.responses.ErrorResponse
import com.varabyte.kobweb.browser.http.HttpMethod
import com.varabyte.kobweb.browser.http.ResponseBytesException
import kotlinx.browser.window
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.w3c.dom.url.URL
import org.w3c.fetch.CORS
import org.w3c.fetch.RequestInit
import org.w3c.fetch.RequestMode
import org.w3c.fetch.Response
import org.w3c.xhr.FormData
import kotlin.js.Promise

object NetworkingConfig {

    var baseUrl: String = ""
        private set

    internal var refreshTokenCallback: (suspend () -> Unit)? = null
        private set

    internal var onAuthFailureCallback: (() -> Unit)? = null
        private set

    var json: Json = Json
        private set

    fun init(
        baseUrl: String?,
        refreshToken: suspend () -> Unit,
        onAuthFailure: (() -> Unit)? = null,
        json: Json? = null
    ) {
        NetworkingConfig.baseUrl = baseUrl ?: ""
        refreshTokenCallback = refreshToken
        onAuthFailureCallback = onAuthFailure
        this.json = json ?: Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
    }

    fun getHeadersMap(isMultipart: Boolean = false): Map<String, Any> {
        val headersMap = buildMap {
            if (!isMultipart) {
                put("Content-Type", "application/json")
            }
            // Custom header to identify this as a web client using cookie-based auth
            put("X-Client-Type", "web")
            put("X-Auth-Method", "cookie")
        }

        return headersMap
    }
}

// <editor-fold desc="Regular calls">
suspend inline fun <reified T, reified S> postRequest(
    resource: String,
    body: T
): NetworkResponse<S, ErrorResponse> {
    val bodyJson = if (body !is FormData) {
        runCatching { NetworkingConfig.json.encodeToString(body) }
            .getOrElse { return NetworkResponse.UnknownError(it, null) }.encodeToByteArray()
    } else body

    return fetchWithBody(
        HttpMethod.POST,
        resource = resource,
        body = bodyJson,
        parseBody = { it.parseData() }
    )
}

suspend inline fun <reified T, reified S> putRequest(resource: String, body: T): NetworkResponse<S, ErrorResponse> {
    val bodyJson = if (body !is FormData) {
        runCatching { NetworkingConfig.json.encodeToString(body) }
            .getOrElse { return NetworkResponse.UnknownError(it, null) }.encodeToByteArray()
    } else body

    return fetchWithBody(
        HttpMethod.PUT,
        resource = resource,
        body = bodyJson,
        parseBody = { it.parseData() }
    )
}

suspend inline fun <reified S> getRequest(
    resource: String,
    queryOptions: QueryOptions = QueryOptions()
): NetworkResponse<S, ErrorResponse> {
    val url = URL(resource)
    queryOptions.offset?.let { url.searchParams.append("offset", it.toString()) }
    queryOptions.limit?.let { url.searchParams.append("limit", it.toString()) }
    if (queryOptions.sorts.isNotEmpty()) {
        val sort = queryOptions.sorts.joinToString(",") {
            val appender = if (it.ascending) "" else "-"
            "$appender${it.field}"
        }
        url.searchParams.append("sort", sort)
    }
    queryOptions.params.forEach { (key, value) ->
        url.searchParams.append(key, value)
    }

    return fetchWithBody(
        HttpMethod.GET,
        resource = url.toString(),
        parseBody = { it.parseData() }
    )
}

suspend inline fun <reified S> deleteRequest(resource: String): NetworkResponse<S, ErrorResponse> {
    return fetchWithBody(
        HttpMethod.DELETE,
        resource = resource,
        parseBody = { it.parseData() }
    )
}

private val refreshMutex = Mutex()
private const val REFRESH_RETRIES = 3

/** How many times a request is retried after a successful token refresh before its 401 is returned as is. */
private const val MAX_RETRIES_AFTER_REFRESH = 1

/**
 * Set of auth endpoints that should not trigger automatic token refresh to prevent deadlocks.
 * These endpoints are part of the authentication flow and may legitimately return 401.
 */
private val AUTH_ENDPOINTS = setOf(
    "/api/oauth/refresh",
    "/api/oauth/status",
    "/api/oauth/token",
    "/api/oauth/logout",
    "/api/oauth/register"
)

/**
 * Checks if the given resource URL is an authentication endpoint.
 */
private fun isAuthEndpoint(resource: String): Boolean {
    return AUTH_ENDPOINTS.any { authEndpoint ->
        resource.contains(authEndpoint)
    }
}

suspend fun <Res> fetchWithBody(
    method: HttpMethod,
    resource: String,
    body: dynamic? = null,
    retryCount: Int = 0,
    parseBody: (jsonString: String) -> Res
): NetworkResponse<Res, ErrorResponse> {
    val headers = NetworkingConfig.getHeadersMap(body !is ByteArray)

    return try {
        // Use custom fetch with credentials to send HTTP-only cookies
        val res = fetchWithCredentials(
            method,
            resource,
            headers,
            body ?: undefined,
        )

        val responseText = res.decodeToString()

        @Suppress("UNCHECKED_CAST")
        val data = if (responseText.isEmpty() || responseText.isBlank()) {
            // Handle empty responses by returning Unit cast to Res
            Unit as Res
        } else {
            parseBody(responseText)
        }
        NetworkResponse.Success(data, res)
    } catch (e: ResponseBytesException) {
        fun serverError(): NetworkResponse<Res, ErrorResponse> {
            val data = try {
                e.bodyBytes?.decodeToString().parseData<ErrorResponse>()
            } catch (_: Exception) {
                null
            }
            return NetworkResponse.ServerError(data, e.response)
        }

        when {
            // Only a 401 can be fixed by a refresh. Never refresh for auth endpoints (that would deadlock), and stop
            // once the request was already retried: a 401 right after a fresh token won't be fixed by another one.
            e.response.status.toInt() != UNAUTHORIZED_STATUS_CODE ||
                isAuthEndpoint(resource) ||
                retryCount >= MAX_RETRIES_AFTER_REFRESH -> serverError()

            // Attempt to refresh the token (via cookie rotation on the backend). If that fails, the app decides what
            // a lost session means (clear auth state, redirect, ...)
            !refreshToken() -> {
                onAuthFailureCallback?.invoke()
                serverError()
            }

            // Retry the original request once (cookies will be automatically sent)
            else -> fetchWithBody(
                method,
                resource = resource,
                body = body,
                retryCount = retryCount + 1,
                parseBody = parseBody
            )
        }
    } catch (e: Exception) {
        NetworkResponse.UnknownError(e, null)
    }
}

/**
 * Custom fetch wrapper that includes credentials to send HTTP-only cookies
 */
private suspend fun fetchWithCredentials(
    method: HttpMethod,
    resource: String,
    headers: Map<String, Any>,
    body: dynamic,
): Response {
    val headersObj = js("({})")
    headers.forEach { (key, value) ->
        headersObj[key] = value
    }

    val options = RequestInit(
        method = method.name,
        mode = RequestMode.CORS,
        headers = headersObj,
    )

    // Set credentials to include cookies
    // TODO: test out what this does in production with an url containing "https://www.cb-connect-it.com" or "https://cb-connect-it.com"
    options.asDynamic().credentials =
        if (NetworkingConfig.baseUrl.isNotBlank() && resource.startsWith(NetworkingConfig.baseUrl)) "include" else "omit"

    if (body != undefined) {
        options.asDynamic().body = body
    }

    return window.fetch(resource, options).await().also { response ->
        if (!response.ok) {
            val bodyText = response.text().await()
            val bodyBytes = bodyText.encodeToByteArray()
            throw ResponseBytesException(response, bodyBytes)
        }
    }
}

private suspend fun Response.decodeToString(): String {
    return this.text().await()
}

@Suppress("UNCHECKED_CAST_TO_EXTERNAL_INTERFACE")
private suspend fun <T> Promise<T>.await(): T = suspendCancellableCoroutine { cont ->
    this.then(
        onFulfilled = { cont.resumeWith(Result.success(it)) },
        onRejected = { cont.resumeWith(Result.failure(it)) }
    )
}

private suspend fun refreshToken(): Boolean = refreshMutex.withLock {
    val refreshCallback = refreshTokenCallback ?: return false

    repeat(REFRESH_RETRIES) {
        try {
            refreshCallback.invoke()
            return true
        } catch (_: Exception) {
            // Retry until REFRESH_RETRIES attempts are exhausted.
        }
    }
    false
}
// </editor-fold>

// <editor-fold desc="Query Parameters">
//enum class FilterOperator {
//    EQ, NE, GT, GTE, LT, LTE, LIKE
//}

//data class FilterCondition(
//    val field: String,
//    val operator: FilterOperator = FilterOperator.EQ,
//    val value: String
//)

data class SortCondition(
    val field: String,
    val ascending: Boolean = true
)

data class QueryOptions(
//    val filters: List<FilterCondition> = emptyList(),
    val sorts: List<SortCondition> = emptyList(),
    val limit: Int? = null,
    val offset: Int? = null,
    val params: Map<String, String> = emptyMap()
)
// </editor-fold>
