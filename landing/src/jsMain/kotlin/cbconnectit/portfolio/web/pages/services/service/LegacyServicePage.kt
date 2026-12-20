package cbconnectit.portfolio.web.pages.services.service

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import cbconnectit.portfolio.web.navigation.Navigation
import cbconnectit.portfolio.web.utils.Identifiers
import cbconnectit.portfolio.web.utils.PageSeoConfig
import cbconnectit.portfolio.web.utils.Res
import cbconnectit.portfolio.web.utils.UpdatePageSeo
import cbconnectit.portfolio.web.utils.documentTitle
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.UpdateHistoryMode

/**
 * The Legacy ID URL of a service, `/services/service/?serviceId=<id>`, kept so old and shared links still work: it
 * only redirects to the Service Page, which swaps the id for the Canonical Slug. Without an id it goes to the
 * services list. Never indexed.
 */
@Page("/services/service")
@Composable
fun LegacyServicePage() {
    val ctx = rememberPageContext()
    val serviceId = ctx.route.params[Identifiers.PathParams.ServiceId]?.takeIf { it.isNotBlank() }

    UpdatePageSeo(
        title = documentTitle(Res.String.ServiceDocumentTitle),
        seo = PageSeoConfig(description = Res.String.ServicesSeoDescription, indexable = false),
    )

    LaunchedEffect(serviceId) {
        val target = serviceId?.let(Navigation.Screen.Services::getService) ?: Navigation.Screen.Services.route
        ctx.router.navigateTo(target, UpdateHistoryMode.REPLACE)
    }
}
