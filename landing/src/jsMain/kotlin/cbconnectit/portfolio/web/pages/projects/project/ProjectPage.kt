package cbconnectit.portfolio.web.pages.projects.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cbconnectit.portfolio.web.components.DetailBanner
import cbconnectit.portfolio.web.components.SocialBar
import cbconnectit.portfolio.web.components.layouts.PageLayout
import cbconnectit.portfolio.web.data.models.domain.Project
import cbconnectit.portfolio.web.navigation.Navigation
import cbconnectit.portfolio.web.pages.ErrorPage
import cbconnectit.portfolio.web.styles.toColorScheme
import cbconnectit.portfolio.web.utils.Breadcrumb
import cbconnectit.portfolio.web.utils.Constants
import cbconnectit.portfolio.web.utils.Identifiers
import cbconnectit.portfolio.web.utils.PageSeoConfig
import cbconnectit.portfolio.web.utils.Res
import cbconnectit.portfolio.web.utils.breadcrumbJsonLd
import cbconnectit.portfolio.web.utils.format
import cbconnectit.portfolio.web.utils.markdownParagraph
import cbconnectit.portfolio.web.utils.projectJsonLd
import cbconnectit.portfolio.web.utils.siteOrigin
import com.materialkobweb.components.Spacer
import com.materialkobweb.utils.rememberViewModel
import com.varabyte.kobweb.compose.css.TextDecorationLine
import com.varabyte.kobweb.compose.foundation.layout.Arrangement
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxSize
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexDirection
import com.varabyte.kobweb.compose.ui.modifiers.flexWrap
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.textDecorationLine
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.UpdateHistoryMode
import com.varabyte.kobweb.silk.components.graphics.Image
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.theme.breakpoint.rememberBreakpoint
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import org.jetbrains.compose.web.css.AlignItems
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexDirection
import org.jetbrains.compose.web.css.FlexWrap
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.P

/**
 * The Project Page of one project, at `/projects/{slug}` (ADR-0005). An id in place of the slug (from a Legacy ID URL)
 * loads the same project and is then replaced by its Canonical Slug.
 */
@Page("/projects/{slug}")
@Composable
fun ProjectPage() {
    val ctx = rememberPageContext()
    val slugOrId = ctx.route.params.getValue(Identifiers.PathParams.Slug)

    val viewModel = rememberViewModel(key = ctx.route.pathQueryAndFragment) { ProjectViewModel(slugOrId) }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.project?.slug, slugOrId) {
        val slug = state.project?.slug
        if (slug != null && slug != slugOrId) {
            ctx.router.navigateTo(Navigation.Screen.Projects.getProject(slug), UpdateHistoryMode.REPLACE)
        }
    }

    if (state.notFound) {
        ErrorPage()
    } else {
        ProjectPageContent(state.project)
    }
}

@Composable
private fun ProjectPageContent(project: Project?) {
    PageLayout(
        modifier = Modifier.fillMaxSize(),
        title = project?.let { Res.String.ProjectDocumentTitle.format(it.title) } ?: Res.String.Projects,
        seo = project.toPageSeoConfig(),
        showMenuItems = false,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DetailBanner(
                title = project?.title ?: "",
                bannerImageUrl = project?.bannerImage?.url,
                description = project?.shortDescription,
                breadcrumbs = project?.let(::projectBreadcrumbs).orEmpty(),
            )

            if (project != null) ProjectDetails(project)
        }
    }
}

@Composable
private fun ProjectDetails(project: Project) {
    val breakpoint = rememberBreakpoint()

    Box(
        modifier = Modifier
            .fillMaxWidth(if (breakpoint >= Breakpoint.MD) 80.percent else 90.percent)
            .maxWidth(Constants.SECTION_WIDTH.px)
            .display(DisplayStyle.Flex)
            .flexDirection(if (breakpoint > Breakpoint.MD) FlexDirection.Row else FlexDirection.Column)
            .alignItems(if (breakpoint > Breakpoint.MD) AlignItems.FlexStart else AlignItems.Center)
            .padding(topBottom = 50.px)
            .gap(if (breakpoint <= Breakpoint.MD) 40.px else 100.px)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                modifier = Modifier.width(250.px),
                src = project.image?.url ?: Res.Image.imagePlaceholder,
                alt = project.image?.altText.orEmpty()
            )

            Spacer(Modifier.height(36.px))

            SocialBar(true, links = project.links, itemGap = 20.px)
        }

        Column(Modifier.fillMaxWidth()) {
            P(
                attrs = Modifier
                    .fontSize(18.px)
                    .toAttrs {
                        markdownParagraph(project.description)
                    }
            )

            ProjectTagLinks(project)
        }
    }
}

/** Each tag links to the projects list filtered on that tag. */
@Composable
private fun ProjectTagLinks(project: Project) {
    val colorScheme = ColorMode.current.toColorScheme

    Box(
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.Row)
            .flexWrap(FlexWrap.Wrap)
            .gap(12.px)
    ) {
        project.tags.forEach { tag ->
            Link(
                path = Navigation.Screen.Projects.getByTagQuery(listOf(tag)),
                text = tag.name,
                modifier = Modifier
                    .padding(topBottom = 4.px, leftRight = 6.px)
                    .backgroundColor(colorScheme.secondaryContainer)
                    .color(colorScheme.onSecondaryContainer)
                    .fontSize(11.px)
                    .borderRadius(6.px)
                    .textDecorationLine(TextDecorationLine.None)
            )
        }
    }
}

private fun projectBreadcrumbs(project: Project) = listOf(
    Breadcrumb(Res.String.Home, Navigation.Screen.Home.route),
    Breadcrumb(Res.String.Projects, Navigation.Screen.Projects.route),
    Breadcrumb(project.title, Navigation.Screen.Projects.getProject(project.slug)),
)

/**
 * Only a loaded project is indexable, under its Canonical Slug URL: a loading page, a failed load and an unknown slug
 * are `noindex`.
 */
private fun Project?.toPageSeoConfig(): PageSeoConfig = when (this) {
    null -> PageSeoConfig(description = Res.String.ProjectsSeoDescription, indexable = false)
    else -> {
        val description = shortDescription.takeIf { it.isNotBlank() } ?: Res.String.ProjectSeoDescription.format(title)
        PageSeoConfig(
            description = description,
            canonicalPath = Navigation.Screen.Projects.getProject(slug),
            imageUrl = (bannerImage ?: image)?.url,
            ogType = "article",
            structuredData = listOf(
                projectJsonLd(siteOrigin, this, description),
                breadcrumbJsonLd(siteOrigin, projectBreadcrumbs(this)),
            ),
        )
    }
}
