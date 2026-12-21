package cbconnectit.portfolio.web.components

import androidx.compose.runtime.Composable
import cbconnectit.portfolio.web.styles.Typography
import cbconnectit.portfolio.web.styles.toColorScheme
import cbconnectit.portfolio.web.utils.Breadcrumb
import cbconnectit.portfolio.web.utils.Constants
import cbconnectit.portfolio.web.utils.Res
import cbconnectit.portfolio.web.utils.markdownParagraph
import com.materialkobweb.components.Spacer
import com.varabyte.kobweb.compose.css.Background
import com.varabyte.kobweb.compose.css.BackgroundImage
import com.varabyte.kobweb.compose.css.BackgroundPosition
import com.varabyte.kobweb.compose.css.BackgroundSize
import com.varabyte.kobweb.compose.css.CSSPosition
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.functions.linearGradient
import com.varabyte.kobweb.compose.css.functions.url
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.attrsModifier
import com.varabyte.kobweb.compose.ui.modifiers.background
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.components.text.SpanText
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.theme.breakpoint.rememberBreakpoint
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.P

/**
 * The banner on top of a Project Page or a Service Page: the banner image behind a primary-coloured overlay, the
 * breadcrumb trail, the page's `h1` and an optional Markdown description.
 *
 * @param breadcrumbs the trail from the home page to the page itself; the last one is the current page and is not a
 * link. Empty shows no trail.
 */
@Composable
fun DetailBanner(
    title: String,
    bannerImageUrl: String?,
    description: String?,
    breadcrumbs: List<Breadcrumb> = emptyList(),
) {
    val breakpoint = rememberBreakpoint()
    val colorScheme = ColorMode.current.toColorScheme
    val overlay = colorScheme.primary.toRgb().copy(alpha = 210)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Background.of(
                    image = BackgroundImage.of(url(bannerImageUrl ?: Res.Image.imagePlaceholder)),
                    size = BackgroundSize.Cover,
                    position = BackgroundPosition.of(CSSPosition(50.percent, 50.percent))
                ),
                Background.of(BackgroundImage.of(linearGradient(overlay, overlay)))
            )
    ) {
        Column(
            Modifier
                .maxWidth(Constants.SECTION_WIDTH.px)
                .fillMaxWidth(if (breakpoint >= Breakpoint.MD) 80.percent else 90.percent)
                .margin(topBottom = if (breakpoint >= Breakpoint.MD) 108.px else 56.px),
        ) {
            if (breadcrumbs.isNotEmpty()) {
                BreadcrumbTrail(breadcrumbs)
                Spacer(Modifier.height(16.px))
            }

            H1Heading(
                text = title,
                typography = Typography.HeadlineLarge,
                modifier = Modifier
                    .color(colorScheme.onPrimary)
                    .maxWidth(if (breakpoint > Breakpoint.MD) 65.percent else 85.percent)
                    .fontSize(32.px)
                    .fontWeight(FontWeight.Bold)
            )

            Spacer(Modifier.height(12.px))

            description?.takeIf { it.isNotBlank() }?.let {
                P(
                    attrs = Modifier
                        .color(colorScheme.onPrimary)
                        .maxWidth(if (breakpoint > Breakpoint.MD) 65.percent else 85.percent)
                        .margin(topBottom = 0.px)
                        .fontSize(22.px)
                        .toAttrs {
                            markdownParagraph(it)
                        }
                )
            }
        }
    }
}

@Composable
private fun BreadcrumbTrail(breadcrumbs: List<Breadcrumb>) {
    val onPrimary = ColorMode.current.toColorScheme.onPrimary
    val textModifier = Modifier.color(onPrimary).fontSize(14.px)

    Nav(attrs = { attr("aria-label", "Breadcrumb") }) {
        breadcrumbs.forEachIndexed { index, breadcrumb ->
            if (index > 0) SpanText(" › ", textModifier)

            if (index == breadcrumbs.lastIndex) {
                SpanText(breadcrumb.name, textModifier.fontWeight(FontWeight.Bold).attrsModifier { attr("aria-current", "page") })
            } else {
                Link(path = breadcrumb.path, text = breadcrumb.name, modifier = textModifier)
            }
        }
    }
}
