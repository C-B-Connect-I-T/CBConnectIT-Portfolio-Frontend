package cbconnectit.portfolio.web.pages.services.service

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cbconnectit.portfolio.web.components.DetailBanner
import cbconnectit.portfolio.web.components.H2Heading
import cbconnectit.portfolio.web.components.layouts.PageLayout
import cbconnectit.portfolio.web.data.models.domain.Service
import cbconnectit.portfolio.web.navigation.Navigation
import cbconnectit.portfolio.web.pages.ErrorPage
import cbconnectit.portfolio.web.styles.Typography
import cbconnectit.portfolio.web.utils.Breadcrumb
import cbconnectit.portfolio.web.utils.Constants
import cbconnectit.portfolio.web.utils.Identifiers
import cbconnectit.portfolio.web.utils.PageSeoConfig
import cbconnectit.portfolio.web.utils.Res
import cbconnectit.portfolio.web.utils.breadcrumbJsonLd
import cbconnectit.portfolio.web.utils.format
import cbconnectit.portfolio.web.utils.markdownParagraph
import cbconnectit.portfolio.web.utils.serviceJsonLd
import cbconnectit.portfolio.web.utils.siteOrigin
import com.materialkobweb.components.widgets.FilledButton
import cbconnectit.portfolio.web.styles.toColorScheme
import com.materialkobweb.utils.rememberViewModel
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.TextDecorationLine
import com.varabyte.kobweb.compose.foundation.layout.Arrangement
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxSize
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexDirection
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.order
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.scrollMargin
import com.varabyte.kobweb.compose.ui.modifiers.textDecorationLine
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.thenIf
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.UpdateHistoryMode
import com.varabyte.kobweb.silk.components.graphics.Image
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.theme.breakpoint.rememberBreakpoint
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import org.jetbrains.compose.web.css.AlignItems
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexDirection
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

/**
 * The Service Page of one top-level service, at `/services/{slug}` (ADR-0005). An id in place of the slug (from a
 * Legacy ID URL) loads the same service and is then replaced by its Canonical Slug.
 */
@Page("/services/{slug}")
@Composable
fun ServicePage() {
    val ctx = rememberPageContext()
    val slugOrId = ctx.route.params.getValue(Identifiers.PathParams.Slug)

    val viewModel = rememberViewModel(key = ctx.route.pathQueryAndFragment) { ServiceViewModel(slugOrId) }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.service?.slug, slugOrId) {
        val slug = state.service?.slug
        if (slug != null && slug != slugOrId) {
            ctx.router.navigateTo(Navigation.Screen.Services.getService(slug), UpdateHistoryMode.REPLACE)
        }
    }

    if (state.notFound) {
        ErrorPage()
    } else {
        ServicePageContent(state = state)
    }
}

@Composable
fun ServicePageContent(
    state: ServiceContract.State
) {
    val service = state.service
    val breakpoint = rememberBreakpoint()

    PageLayout(
        modifier = Modifier.fillMaxSize(),
        title = service?.let { Res.String.SubServicesDocumentTitle.format(it.title) } ?: Res.String.ServiceDocumentTitle,
        seo = service.toPageSeoConfig(),
        showMenuItems = false,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DetailBanner(
                title = service?.title ?: "",
                bannerImageUrl = service?.bannerImage?.url,
                description = service?.bannerDescription,
                breadcrumbs = service?.let(::serviceBreadcrumbs).orEmpty(),
            )

            val subServices = service?.subServices
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(68.px)
            ) {
                subServices?.forEachIndexed { index, service ->
                    val leftAligned = index % 2 == 0

                    SubServices(service, leftAligned)
                }
            }

            val extraInfo = service?.extraInfo
            if (!extraInfo.isNullOrEmpty()) {
                P(
                    attrs = Modifier
                        .margin(top = 68.px)
                        .maxWidth(Constants.SECTION_WIDTH.px)
                        .fillMaxWidth(if (breakpoint >= Breakpoint.MD) 80.percent else 90.percent)
                        .fontSize(22.px)
                        .toAttrs {
                            markdownParagraph(extraInfo)
                        }
                )
            }
        }
    }
}

private fun serviceBreadcrumbs(service: Service) = listOf(
    Breadcrumb(Res.String.Home, Navigation.Screen.Home.route),
    Breadcrumb(Res.String.ServiceDocumentTitle, Navigation.Screen.Services.route),
    Breadcrumb(service.title, Navigation.Screen.Services.getService(service.slug)),
)

/**
 * Only a loaded service is indexable, under its Canonical Slug URL: a loading page, a failed load and an unknown slug
 * are `noindex`.
 */
private fun Service?.toPageSeoConfig(): PageSeoConfig = when (this) {
    null -> PageSeoConfig(description = Res.String.ServicesSeoDescription, indexable = false)
    else -> {
        val description = shortDescription?.takeIf { it.isNotBlank() } ?: Res.String.ServiceSeoDescription.format(title)
        PageSeoConfig(
            description = description,
            canonicalPath = Navigation.Screen.Services.getService(slug),
            imageUrl = (bannerImage ?: image)?.url,
            ogType = "article",
            structuredData = listOf(
                serviceJsonLd(siteOrigin, this, description),
                breadcrumbJsonLd(siteOrigin, serviceBreadcrumbs(this)),
            ),
        )
    }
}

@Composable
fun SubServices(subService: Service, leftAligned: Boolean) {
    val breakpoint = rememberBreakpoint()

    Box(
        Modifier
            .fillMaxWidth()
            .thenIf(!leftAligned) {
                Modifier.backgroundColor(ColorMode.current.toColorScheme.secondaryContainer)
                    .color(ColorMode.current.toColorScheme.onSecondaryContainer)
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            Modifier
                .fillMaxWidth(if (breakpoint >= Breakpoint.MD) 80.percent else 100.percent)
                .maxWidth(Constants.SECTION_WIDTH.px)
                .scrollMargin(top = Constants.HEADER_HEIGHT.px)
                .display(DisplayStyle.Flex)
                .flexDirection(if (breakpoint > Breakpoint.MD) FlexDirection.Row else FlexDirection.Column)
                .alignItems(AlignItems.Center)
                .padding(topBottom = 50.px)
                .gap(if (breakpoint <= Breakpoint.MD) 40.px else 100.px)
        ) {
            Image(
                src = subService.image?.url ?: Res.Image.imagePlaceholder,
                modifier = Modifier
                    .width(275.px)
                    .maxWidth(250.px)
                    .order(if (breakpoint > Breakpoint.MD && leftAligned) 0 else 1)
                    .thenIf(breakpoint <= Breakpoint.MD) {
                        Modifier.fillMaxWidth(90.percent)
                    }
            )

            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.px)
            ) {
                H2Heading(
                    text = subService.title,
                    typography = Typography.HeadlineLarge,
                    modifier = Modifier
                        .fontSize(32.px)
                        .fontWeight(FontWeight.Bold)
                )

                P(
                    attrs = Modifier
                        .fontSize(18.px)
                        .toAttrs {
                            markdownParagraph(subService.description)
                        }
                )

                A(
                    // Keeping it like this for the possible support of multiple tags per sub-service
                    href = Navigation.Screen.Projects.getByTagQuery(listOfNotNull(subService.tag)),
                    attrs = Modifier
                        .fillMaxSize()
                        .textDecorationLine(TextDecorationLine.None)
                        .toAttrs()
                ) {
                    FilledButton(onClick = {}) {
                        Text(Res.String.LearnMore)
                    }
                }
            }
        }
    }
}
