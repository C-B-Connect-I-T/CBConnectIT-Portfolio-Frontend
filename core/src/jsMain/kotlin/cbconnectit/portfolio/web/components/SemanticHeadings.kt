package cbconnectit.portfolio.web.components

import androidx.compose.runtime.Composable
import cbconnectit.portfolio.web.styles.Typography
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.thenIfNotNull
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.GeneralKind
import com.varabyte.kobweb.silk.style.toModifier
import org.jetbrains.compose.web.css.CSSColorValue
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.H4
import org.jetbrains.compose.web.dom.H5
import org.jetbrains.compose.web.dom.H6
import org.jetbrains.compose.web.dom.Text

/*
 * Semantic headings (ADR-0004). Each `HxHeading` renders a real `<hx>` element, so pick the level from the
 * heading's place in the page outline (one `h1` per page, then `h2` for its sections, `h3` inside those, ...),
 * never from how big it should look. How it looks is the [Typography] token passed as `typography`, plus any
 * `modifier` on top (applied after the token, so it can override size or weight).
 *
 * `color` defaults to `null`, which inherits the parent's text color: headings often sit on coloured
 * surfaces (banners, secondary containers) that already set the right "on" color.
 */

/** The page title: exactly one per page. */
@Composable
fun H1Heading(
    modifier: Modifier = Modifier,
    typography: CssStyle<GeneralKind> = Typography.HeadlineLarge,
    color: CSSColorValue? = null,
    text: String
) {
    H1(attrs = headingModifier(modifier, typography, color).toAttrs()) { Text(text) }
}

/** A section of the page, directly under the `h1`. */
@Composable
fun H2Heading(
    modifier: Modifier = Modifier,
    typography: CssStyle<GeneralKind> = Typography.HeadlineMedium,
    color: CSSColorValue? = null,
    text: String
) {
    H2(attrs = headingModifier(modifier, typography, color).toAttrs()) { Text(text) }
}

/** A sub-section or item (a card title, for example) inside an `h2` section. */
@Composable
fun H3Heading(
    modifier: Modifier = Modifier,
    typography: CssStyle<GeneralKind> = Typography.HeadlineSmall,
    color: CSSColorValue? = null,
    text: String
) {
    H3(attrs = headingModifier(modifier, typography, color).toAttrs()) { Text(text) }
}

/** A heading nested under an `h3`. */
@Composable
fun H4Heading(
    modifier: Modifier = Modifier,
    typography: CssStyle<GeneralKind> = Typography.TitleLarge,
    color: CSSColorValue? = null,
    text: String
) {
    H4(attrs = headingModifier(modifier, typography, color).toAttrs()) { Text(text) }
}

/** A heading nested under an `h4`. */
@Composable
fun H5Heading(
    modifier: Modifier = Modifier,
    typography: CssStyle<GeneralKind> = Typography.TitleMedium,
    color: CSSColorValue? = null,
    text: String
) {
    H5(attrs = headingModifier(modifier, typography, color).toAttrs()) { Text(text) }
}

/** The deepest heading level, nested under an `h5`. */
@Composable
fun H6Heading(
    modifier: Modifier = Modifier,
    typography: CssStyle<GeneralKind> = Typography.TitleSmall,
    color: CSSColorValue? = null,
    text: String
) {
    H6(attrs = headingModifier(modifier, typography, color).toAttrs()) { Text(text) }
}

/** Drops the browser's default heading margins, then applies the token, the caller's modifier and the color. */
@Composable
private fun headingModifier(
    modifier: Modifier,
    typography: CssStyle<GeneralKind>,
    color: CSSColorValue?
): Modifier = Modifier
    .margin(0.px)
    .then(typography.toModifier())
    .then(modifier)
    .thenIfNotNull(color) { Modifier.color(it) }
