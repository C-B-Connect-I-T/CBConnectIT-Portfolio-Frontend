package cbconnectit.portfolio.web.components.layouts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import cbconnectit.portfolio.web.components.BackToTopButton
import cbconnectit.portfolio.web.components.LandingHeader
import cbconnectit.portfolio.web.navigation.Navigation
import cbconnectit.portfolio.web.pages.sections.FooterSection
import cbconnectit.portfolio.web.utils.PageSeoConfig
import cbconnectit.portfolio.web.utils.UpdatePageSeo
import cbconnectit.portfolio.web.utils.documentTitle
import cbconnectit.portfolio.web.utils.logoImage
import com.materialkobweb.components.DsPageLayout
import com.materialkobweb.components.sections.NavigationItem
import com.materialkobweb.components.sections.OverflowMenu
import com.varabyte.kobweb.compose.foundation.layout.Arrangement
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.theme.breakpoint.rememberBreakpoint
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import org.jetbrains.compose.web.css.px

@Composable
fun PageLayout(
    modifier: Modifier = Modifier,
    title: String,
    seo: PageSeoConfig,
    showMenuItems: Boolean = true,
    content: @Composable () -> Unit
) {
    val fullTitle = documentTitle(title)
    UpdatePageSeo(title = fullTitle, seo = seo)

    val breakpoint = rememberBreakpoint()
    var overflowMenuOpened by remember { mutableStateOf(false) }

    LaunchedEffect(breakpoint) {
        if (breakpoint <= Breakpoint.MD) return@LaunchedEffect
        overflowMenuOpened = false
    }

    DsPageLayout(
        modifier = modifier,
        title = fullTitle,
        header = {
            LandingHeader(showMenuItems) {
                overflowMenuOpened = true
            }
        },
        overflowMenu = {
            OverflowMenu(
                logoImage = logoImage(ColorMode.current),
                onMenuClosed = { overflowMenuOpened = false }
            ) { closeMenu ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.px)
                ) {
                    val list = listOf(
                        Navigation.Screen.Home.HomeSection,
                        Navigation.Screen.Home.AboutSection,
                        Navigation.Screen.Home.ServiceSection,
                        Navigation.Screen.Home.PortfolioSection,
                        Navigation.Screen.Home.ExperienceSection,
                        Navigation.Screen.Home.ContactSection,
                    )

                    list.forEach { item ->
                        NavigationItem(
                            href = item.path,
                            title = item.title
                        ) { closeMenu() }
                    }
                }
            }
        },
        overflowMenuOpened = overflowMenuOpened,
        footer = {
            FooterSection(showMenuItems)
        },
        content = {
            content()

            BackToTopButton()
        }
    )
}
