package cbconnectit.portfolio.web.data.repos

import cbconnectit.portfolio.web.data.NetworkingConfig
import cbconnectit.portfolio.web.data.getRequest
import cbconnectit.portfolio.web.data.models.NetworkResponse
import cbconnectit.portfolio.web.data.models.dto.requests.CreateTokenDto
import cbconnectit.portfolio.web.data.models.dto.responses.AuthStatusResponse
import cbconnectit.portfolio.web.data.models.dto.responses.ErrorResponse
import cbconnectit.portfolio.web.data.postRequest

/**
 * HTTP calls for the cookie-based auth endpoints. The backend keeps the tokens in HTTP-only cookies; the auth
 * state itself lives in `AuthModule` (`:core`), which reaches this repo through the gateway set up in `:site`.
 */
object AuthRepo {
    private val oauthUrl = "${NetworkingConfig.baseUrl}/api/oauth"

    suspend fun login(username: String, password: String) {
        val response: NetworkResponse<Unit, ErrorResponse> = postRequest("$oauthUrl/token", CreateTokenDto(username, password))
        response.throwOnFailure()
    }

    /**
     * The backend reads the refresh token from its HTTP-only cookie, so the body is empty.
     */
    suspend fun refreshToken() {
        val response: NetworkResponse<Unit, ErrorResponse> = postRequest("$oauthUrl/refresh", emptyMap<String, String>())
        response.throwOnFailure()
    }

    /**
     * Asks the backend whether the auth cookies are valid. A failed call counts as not authenticated.
     */
    suspend fun checkAuthStatus(): AuthStatusResponse {
        val response: NetworkResponse<AuthStatusResponse, ErrorResponse> = getRequest("$oauthUrl/status")

        return when (response) {
            is NetworkResponse.Success -> response.body
            is NetworkResponse.ServerError, is NetworkResponse.Error -> AuthStatusResponse(authenticated = false)
        }
    }

    /**
     * Asks the backend to clear the auth cookies.
     */
    suspend fun logout() {
        val response: NetworkResponse<Unit, ErrorResponse> = postRequest("$oauthUrl/logout", emptyMap<String, String>())
        response.throwOnFailure()
    }

    @Suppress("TooGenericExceptionThrown")
    private fun NetworkResponse<Unit, ErrorResponse>.throwOnFailure() {
        when (this) {
            is NetworkResponse.Success -> Unit
            is NetworkResponse.ServerError -> throw RuntimeException(body?.errorDescription ?: "Server error")
            is NetworkResponse.Error -> throw error ?: Exception("Unknown error")
        }
    }
}
