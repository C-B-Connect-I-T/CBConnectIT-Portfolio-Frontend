package cbconnectit.portfolio.web.auth

import cbconnectit.portfolio.web.data.models.dto.responses.AuthStatusResponse
import cbconnectit.portfolio.web.data.models.enums.UserRole
import cbconnectit.portfolio.web.data.repos.AuthRepo

/**
 * Connects [AuthModule] (`:core`) to [AuthRepo] (`:data`). `:site`, the composition root, wires the two together (ADR-0003).
 */
object HttpAuthGateway : AuthGateway {
    override suspend fun login(username: String, password: String) {
        AuthRepo.login(username, password)
    }

    override suspend fun checkAuthStatus(): AuthState {
        return AuthRepo.checkAuthStatus().toAuthState()
    }

    override suspend fun refreshToken() {
        AuthRepo.refreshToken()
    }

    override suspend fun logout() {
        AuthRepo.logout()
    }
}

private fun AuthStatusResponse.toAuthState() = AuthState(
    authenticated = authenticated,
    role = when (roleType) {
        UserRole.Admin -> AuthRole.Admin
        UserRole.Moderator -> AuthRole.Moderator
        UserRole.User, null -> AuthRole.Consumer
    },
    userId = userId
)
