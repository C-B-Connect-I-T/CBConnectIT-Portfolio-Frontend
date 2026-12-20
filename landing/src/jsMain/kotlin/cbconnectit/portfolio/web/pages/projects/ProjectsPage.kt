package cbconnectit.portfolio.web.pages.projects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cbconnectit.portfolio.web.components.H1Heading
import cbconnectit.portfolio.web.components.H2Heading
import cbconnectit.portfolio.web.components.SocialBar
import cbconnectit.portfolio.web.components.layouts.PageLayout
import cbconnectit.portfolio.web.data.models.domain.Project
import cbconnectit.portfolio.web.data.models.domain.Tag
import cbconnectit.portfolio.web.navigation.Navigation
import cbconnectit.portfolio.web.navigation.ProjectTagFilter
import cbconnectit.portfolio.web.styles.Typography
import cbconnectit.portfolio.web.utils.Constants
import cbconnectit.portfolio.web.utils.Identifiers
import cbconnectit.portfolio.web.utils.PageSeoConfig
import cbconnectit.portfolio.web.utils.Res
import cbconnectit.portfolio.web.utils.markdownParagraph
import com.materialkobweb.components.Spacer
import com.materialkobweb.components.widgets.DsMultiSelect
import com.materialkobweb.components.widgets.FilledButton
import cbconnectit.portfolio.web.styles.toColorScheme
import com.materialkobweb.utils.rememberViewModel
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.TextAlign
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
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxHeight
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxSize
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexDirection
import com.varabyte.kobweb.compose.ui.modifiers.flexWrap
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.order
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.textAlign
import com.varabyte.kobweb.compose.ui.modifiers.textDecorationLine
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.thenIf
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.UpdateHistoryMode
import com.varabyte.kobweb.silk.components.graphics.Image
import com.varabyte.kobweb.silk.components.text.SpanText
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.theme.breakpoint.rememberBreakpoint
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.web.css.AlignItems
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexDirection
import org.jetbrains.compose.web.css.FlexWrap
import org.jetbrains.compose.web.css.em
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

/**
 * The projects list, optionally filtered on tags by Canonical Slug (`/projects?tags=android,kotlin`). Two Legacy ID
 * URLs land here too: `?projectId=<id>` goes on to the Project Page, and an id tag filter (`?tag1=<id>`) is replaced
 * by its slug form once the tags are loaded.
 */
@Page("/projects")
@Composable
fun ProjectsPage() {
    val ctx = rememberPageContext()
    val legacyProjectId = ctx.route.params[Identifiers.PathParams.ProjectId]?.takeIf { it.isNotBlank() }

    if (legacyProjectId != null) {
        LaunchedEffect(legacyProjectId) {
            ctx.router.navigateTo(Navigation.Screen.Projects.getProject(legacyProjectId), UpdateHistoryMode.REPLACE)
        }
        return
    }

    val viewModel = rememberViewModel(key = ctx.route.pathQueryAndFragment) {
        ProjectsViewModel(ProjectTagFilter.fromParams(ctx.route.params))
    }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is ProjectsContract.Effect.ReplaceUrl ->
                    ctx.router.navigateTo(effect.pathQueryAndFragment, UpdateHistoryMode.REPLACE)
            }
        }
    }

    ProjectsPageContent(state, viewModel::sendIntent)
}

@Composable
private fun ProjectsPageContent(
    state: ProjectsContract.State,
    sendIntent: (ProjectsContract.Intent) -> Unit
) {
    PageLayout(
        title = Res.String.ProjectsSeoTitle,
        // The canonical is the route path without the tag query: a filtered list is the same page
        seo = PageSeoConfig(description = Res.String.ProjectsSeoDescription),
        showMenuItems = false,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TitleAndDropDown(state.tags, state.filterTags, {
                sendIntent(ProjectsContract.Intent.UpdateFilterTags(it.id))
            })

            if (state.filteredProjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(90.percent)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    SpanText(
                        text = "No projects found for this filter.",
                        modifier = Modifier
                            .fontSize(32.px)
                            .textAlign(TextAlign.Center)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(68.px)
                ) {
                    state.filteredProjects.forEachIndexed { index, project ->
                        val leftAligned = index % 2 == 0

                        ProjectSection(project = project, leftAligned = leftAligned)
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleAndDropDown(
    tags: List<Tag>,
    filterTags: List<String>,
    toggleFilterTag: (tag: Tag) -> Unit
) {
    val breakpoint = rememberBreakpoint()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .maxWidth(Constants.SECTION_WIDTH.px)
            .padding(topBottom = 50.px, leftRight = 10.percent),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.px)
    ) {
        H1Heading(
            text = Res.String.Projects,
            typography = Typography.HeadlineLarge,
            modifier = Modifier
                .fillMaxWidth()
                // Keeps the spacing of the raw <h1> this replaced (H1Heading drops the browser's default margins)
                .margin(topBottom = 0.67.em)
                .fontSize(32.px)
                .fontWeight(FontWeight.Bold)
        )

        DsMultiSelect(
            modifier = Modifier.fillMaxWidth(if (breakpoint > Breakpoint.SM) 60.percent else 100.percent),
            id = Identifiers.ProjectsPage.dropBtn,
            label = "",
            placeholder = "All Categories",
            items = tags.map { it.name },
            selectedItems = tags.filter { filterTags.contains(it.id) }.map { it.name }
        ) { selectedTag ->
            toggleFilterTag(tags.first { it.name == selectedTag })
        }
    }
}

@Composable
private fun ProjectSection(leftAligned: Boolean, project: Project) {
    val breakpoint = rememberBreakpoint()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .thenIf(!leftAligned) {
                Modifier.backgroundColor(ColorMode.current.toColorScheme.secondaryContainer)
                    .color(ColorMode.current.toColorScheme.onSecondaryContainer)
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .maxWidth(Constants.SECTION_WIDTH.px)
                .display(DisplayStyle.Flex)
                .flexDirection(if (breakpoint > Breakpoint.MD) FlexDirection.Row else FlexDirection.Column)
                .alignItems(AlignItems.Center)
                .padding(topBottom = 50.px, leftRight = 10.percent)
                .gap(100.px)
        ) {
            ProjectImageWithLinks(
                project = project,
                modifier = Modifier.order(if (breakpoint > Breakpoint.MD && leftAligned) 0 else 1)
            )

            Column(Modifier.fillMaxWidth()) {
                H2Heading(
                    text = project.title,
                    typography = Typography.HeadlineLarge,
                    modifier = Modifier
                        .fontSize(32.px)
                        .fontWeight(FontWeight.Bold)
                )

                P(
                    attrs = Modifier
                        .fontSize(18.px)
                        .toAttrs {
                            markdownParagraph(project.shortDescription)
                        }
                )

                Box(
                    Modifier
                        .fillMaxWidth()
                        .display(DisplayStyle.Flex)
                        .flexDirection(FlexDirection.Row)
                        .flexWrap(FlexWrap.Wrap)
                        .gap(12.px)
                ) {
                    project.tags.forEach {
                        SpanText(
                            text = it.name,
                            modifier = Modifier
                                .padding(topBottom = 4.px, leftRight = 6.px)
                                .backgroundColor(if (leftAligned) ColorMode.current.toColorScheme.secondaryContainer else ColorMode.current.toColorScheme.inversePrimary)
                                .color(ColorMode.current.toColorScheme.onSecondaryContainer)
                                .fontSize(11.px)
                                .borderRadius(6.px)
                        )
                    }
                }

                A(
                    href = Navigation.Screen.Projects.getProject(project.slug),
                    attrs = Modifier
                        .margin(top = 24.px)
                        .textDecorationLine(TextDecorationLine.None)
                        .toAttrs()
                ) {
                    FilledButton(onClick = {}) {
                        Text(Res.String.ReadMore)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectImageWithLinks(modifier: Modifier = Modifier, project: Project) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(modifier = Modifier.width(250.px), src = project.image?.url ?: Res.Image.imagePlaceholder, alt = "")

        Spacer(Modifier.height(36.px))

        SocialBar(true, links = project.links, itemGap = 20.px)
    }
}
