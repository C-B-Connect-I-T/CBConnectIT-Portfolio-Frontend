package cbconnectit.portfolio.web.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import cbconnectit.portfolio.web.auth.AuthModule
import cbconnectit.portfolio.web.data.models.domain.Tag
import cbconnectit.portfolio.web.utils.Identifiers
import cbconnectit.portfolio.web.utils.PageSeoConfig
import cbconnectit.portfolio.web.utils.Res
import cbconnectit.portfolio.web.utils.UpdatePageSeo
import cbconnectit.portfolio.web.utils.documentTitle
import cbconnectit.portfolio.web.utils.encodeReturnUrl
import com.materialkobweb.components.widgets.DsSpinner
import com.varabyte.kobweb.browser.uri.encodeURIComponent
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxSize
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.OpenLinkStrategy
import com.varabyte.kobweb.navigation.UpdateHistoryMode
import com.varabyte.kobweb.navigation.open
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

sealed class Navigation(val route: String) {
    sealed class Screen(route: String) : Navigation(route) {
        data object Home : Screen("/") {
            val HomeSection = SectionItem("home", Res.String.Home, "", "#home")
            val AboutSection = SectionItem("about", Res.String.AboutMe, Res.String.AboutMeSubtitle, "#about")
            val ServiceSection = SectionItem("service", Res.String.Service, Res.String.ServiceSubtitle, "#service")
            val PortfolioSection = SectionItem("portfolio", Res.String.Portfolio, Res.String.PortfolioSubtitle, "#portfolio")
            val ExperienceSection = SectionItem("experience", Res.String.Experience, Res.String.ExperienceSubtitle, "#experience")
            val ContactSection = SectionItem("contact", Res.String.ContactMe, Res.String.ContactMeSubtitle, "#contact")
            val TestimonialSection = SectionItem("testimonial", Res.String.Testimonial, Res.String.TestimonialsSubtitle, "#testimonial")
            val AchievementsSection = SectionItem("achievements", Res.String.Achievements, Res.String.AchievementsSubtitle, "#achievements")
        }

        data object Services : Screen("/services") {
            /** The Service Page, by Canonical Slug (ADR-0005). An id works too, and the page swaps it for the slug. */
            fun getService(slug: String) = "$route/${encodeURIComponent(slug)}"

            /** The anchor of one service's section on the services page itself. */
            fun getServiceSection(slug: String) = "#${encodeURIComponent(slug)}"
        }

        data object Projects : Screen("/projects") {
            /** The projects list filtered on [tags], by Canonical Slug: `/projects?tags=android,kotlin` (ADR-0005). */
            fun getByTagQuery(tags: List<Tag>): String =
                if (tags.isEmpty()) {
                    route
                } else {
                    "$route?${Identifiers.PathParams.Tags}=" + tags.joinToString(",") { encodeURIComponent(it.slug) }
                }

            /** The Project Page, by Canonical Slug (ADR-0005). An id works too, and the page swaps it for the slug. */
            fun getProject(slug: String) = "$route/${encodeURIComponent(slug)}"
        }

        sealed class Admin(route: String) : Screen("/admin$route") {
            data object Home : Admin("")

            sealed class Companies(route: String) : Admin("/companies$route") {
                data object Index : Companies("")
                data class Manage(val id: String? = null) : Companies("/manage" + if (id != null) "?id=$id" else "")
            }

            sealed class Tags(route: String) : Admin("/tags$route") {
                data object Index : Tags("")
                data class Manage(val id: String? = null) : Tags("/manage" + if (id != null) "?id=$id" else "")
            }

            sealed class JobPositions(route: String) : Admin("/job-positions$route") {
                data object Index : JobPositions("")
                data class Manage(val id: String? = null) : JobPositions("/manage" + if (id != null) "?id=$id" else "")
            }

            sealed class Experiences(route: String) : Admin("/experiences$route") {
                data object Index : Experiences("")
                data class Manage(val id: String? = null) : Experiences("/manage" + if (id != null) "?id=$id" else "")
            }

            sealed class Testimonials(route: String) : Admin("/testimonials$route") {
                data object Index : Testimonials("")
                data class Manage(val id: String? = null) : Testimonials("/manage" + if (id != null) "?id=$id" else "")
            }
            sealed class Services(route: String) : Admin("/services$route") {
                data object Index : Services("")
                data class Manage(val id: String? = null) : Services("/manage" + if (id != null) "?id=$id" else "")
            }
            sealed class Projects(route: String) : Admin("/projects$route") {
                data object Index : Projects("")
                data class Manage(val id: String? = null) : Projects("/manage" + if (id != null) "?id=$id" else "")
            }
            data object Settings : Admin("/settings")
            data class Login(val returnTo: String? = null) :
                Admin("/login" + if (returnTo != null) "?returnTo=${encodeReturnUrl(returnTo)}" else "")
        }
    }

    sealed class External(route: String) : Navigation(route) {
        data object LinkedIn : Navigation("https://www.linkedin.com/in/christiano-bolla/")
        data object Github : Navigation("https://github.com/ShaHar91")
    }
}

data class SectionItem(val id: String, val title: String, val subtitle: String, val path: String)

private val logoutScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

fun logout(doNavigation: Boolean = true) = logoutScope.launch {
    // Navigate first so the authenticated guard is no longer active when auth state clears,
    // preventing it from racing to navigate to the login page.
    if (doNavigation) {
        window.open(Navigation.Screen.Home.route, OpenLinkStrategy.IN_PLACE)
    }

    // Call backend to clear HTTP-only cookies (auth state changes after navigation)
    AuthModule.logout()
}

// Guard to protect routes that should only really be accessible to un-authenticated users
// e.g. a logged in user can't really benefit of the login and register pages, so they should be redirected to the home page if they try to access those routes while being logged in
@Composable
fun unauthenticatedGuard(content: @Composable () -> Unit) {
    NoIndexGuardedPage()

    val authStatus = AuthModule.authStatus.collectAsState()
    val isAuthenticated = authStatus.value?.authenticated

    when (isAuthenticated) {
        true -> {
            // If the user is already logged in, redirect to the home page
            val pageContext = rememberPageContext()
            LaunchedEffect(Unit) {
                pageContext.router.navigateTo(
                    pathQueryAndFragment = Navigation.Screen.Admin.Home.route,
                    updateHistoryMode = UpdateHistoryMode.REPLACE
                )
            }
        }

        null -> {
            // Still loading, show a spinner or something
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                DsSpinner()
            }
        }

        else -> content()
    }
}

// Guard to protect routes that require authentication
// If user is not logged in, redirect to login page with returnTo parameter
@Composable
fun authenticatedGuard(content: @Composable () -> Unit) {
    NoIndexGuardedPage()

    val authStatus = AuthModule.authStatus.collectAsState()
    val isAuthenticated = authStatus.value?.authenticated

    val pageContext = rememberPageContext()

    when (isAuthenticated) {
        false -> {
            // User is not authenticated, redirect to login with return URL
            LaunchedEffect(Unit) {
                pageContext.router.navigateTo(
                    pathQueryAndFragment = Navigation.Screen.Admin.Login(
                        returnTo = pageContext.route.pathQueryAndFragment
                    ).route,
                    updateHistoryMode = UpdateHistoryMode.REPLACE
                )
            }
        }

        null -> {
            // Still loading, show a spinner
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                DsSpinner()
            }
        }

        else -> content()
    }
}

/**
 * Pages behind a guard (the back office and its login) are never indexed. Set here, before the guard decides what to
 * show, because the exported HTML of these pages is only the guard's spinner.
 */
@Composable
private fun NoIndexGuardedPage() {
    UpdatePageSeo(
        title = documentTitle(Res.String.AdminTitle),
        seo = PageSeoConfig(description = Res.String.AdminSeoDescription, indexable = false)
    )
}
