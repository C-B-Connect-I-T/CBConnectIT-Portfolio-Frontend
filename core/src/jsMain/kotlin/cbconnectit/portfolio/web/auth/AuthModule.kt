package cbconnectit.portfolio.web.auth

import com.materialkobweb.utils.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.cancellation.CancellationException

enum class AuthRole {
    Admin,
    Moderator,
    Consumer
}

data class AuthState(
    val authenticated: Boolean,
    val role: AuthRole = AuthRole.Consumer,
    val userId: String? = null
)

/**
 * The auth operations [AuthModule] needs, implemented in `:site` on top of `:data` (ADR-0003).
 * Kept free of Portfolio's DTOs so this file can move to a shared library unchanged.
 */
interface AuthGateway {
    suspend fun login(username: String, password: String)
    suspend fun checkAuthStatus(): AuthState
    suspend fun refreshToken()
    suspend fun logout()
}

/**
 * The single source of truth for the auth state. `null` means the status has not been checked yet.
 */
object AuthModule {
    private const val TAG = "AuthModule"

    private val _authStatus = MutableStateFlow<AuthState?>(null)
    val authStatus: StateFlow<AuthState?> = _authStatus.asStateFlow()

    private var gateway: AuthGateway? = null

    fun init(gateway: AuthGateway) {
        this.gateway = gateway
    }

    suspend fun refreshAuthStatus(): AuthState {
        return requireGateway().checkAuthStatus().also { _authStatus.value = it }
    }

    suspend fun login(username: String, password: String): AuthState {
        requireGateway().login(username, password)
        return refreshAuthStatus()
    }

    suspend fun refreshSession(): AuthState {
        requireGateway().refreshToken()
        return refreshAuthStatus()
    }

    suspend fun logout() {
        val result = runCatching { requireGateway().logout() }

        // Whatever the logout call returned, the local session is over.
        setUnauthenticated()

        val error = result.exceptionOrNull() ?: return
        if (error is CancellationException) throw error
        Logger.warn(TAG, "Logout request failed; cleared the local auth state anyway.", error)
    }

    fun setUnauthenticated() {
        _authStatus.value = AuthState(authenticated = false)
    }

    fun isAdmin(): Boolean = _authStatus.value?.role == AuthRole.Admin

    fun isModerator(): Boolean = _authStatus.value?.role == AuthRole.Moderator

    private fun requireGateway(): AuthGateway = requireNotNull(gateway) { "AuthModule gateway is not configured." }
}
