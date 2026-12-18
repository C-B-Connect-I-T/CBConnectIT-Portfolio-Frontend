package cbconnectit.portfolio.web.auth

import com.materialkobweb.utils.Logger
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthModuleTest {

    private class RecordingGateway : AuthGateway {
        var status = AuthState(authenticated = false)
        var refreshFails = false
        var logoutFails = false
        val calls = mutableListOf<String>()

        override suspend fun login(username: String, password: String) {
            calls += "login"
            status = AuthState(authenticated = true, role = AuthRole.Admin, userId = "user-1")
        }

        override suspend fun checkAuthStatus(): AuthState {
            calls += "status"
            return status
        }

        override suspend fun refreshToken() {
            calls += "refresh"
            if (refreshFails) error("refresh cookie expired")
        }

        override suspend fun logout() {
            calls += "logout"
            if (logoutFails) error("network down")
        }
    }

    private lateinit var gateway: RecordingGateway

    @BeforeTest
    fun setUp() {
        Logger.init("test")
        gateway = RecordingGateway()
        AuthModule.init(gateway)
        AuthModule.setUnauthenticated()
    }

    @Test
    fun loginReadsTheSessionBackFromTheBackend() = runTest {
        val state = AuthModule.login("admin@example.com", "secret")

        assertEquals(listOf("login", "status"), gateway.calls)
        assertTrue(state.authenticated)
        assertEquals(state, AuthModule.authStatus.value)
        assertTrue(AuthModule.isAdmin())
        assertFalse(AuthModule.isModerator())
    }

    @Test
    fun refreshSessionRotatesThenRereadsTheStatus() = runTest {
        gateway.status = AuthState(authenticated = true, userId = "user-1")

        AuthModule.refreshSession()

        assertEquals(listOf("refresh", "status"), gateway.calls)
        assertEquals("user-1", AuthModule.authStatus.value?.userId)
    }

    @Test
    fun failedRefreshPropagatesSoNetworkingConfigCanRetryOrGiveUp() = runTest {
        gateway.refreshFails = true

        assertFailsWith<IllegalStateException> { AuthModule.refreshSession() }
        assertEquals(listOf("refresh"), gateway.calls, "status is not re-read after a failed refresh")
    }

    @Test
    fun logoutClearsLocalStateEvenWhenTheRequestFails() = runTest {
        AuthModule.login("admin@example.com", "secret")
        gateway.logoutFails = true

        AuthModule.logout()

        assertEquals(AuthState(authenticated = false), AuthModule.authStatus.value)
    }

    @Test
    fun logoutClearsLocalStateAfterASuccessfulRequest() = runTest {
        AuthModule.login("admin@example.com", "secret")

        AuthModule.logout()

        assertEquals(listOf("login", "status", "logout"), gateway.calls)
        assertEquals(AuthState(authenticated = false), AuthModule.authStatus.value)
    }
}
