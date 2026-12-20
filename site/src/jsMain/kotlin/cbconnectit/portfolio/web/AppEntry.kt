package cbconnectit.portfolio.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import cbconnectit.portfolio.web.auth.AuthModule
import cbconnectit.portfolio.web.auth.HttpAuthGateway
import cbconnectit.portfolio.web.data.NetworkingConfig
import cbconnectit.portfolio.web.styles.CbDarkColorScheme
import cbconnectit.portfolio.web.styles.CbLightColorScheme
import cbconnectit.portfolio.web.styles.InfoColor
import cbconnectit.portfolio.web.styles.OnInfoColor
import cbconnectit.portfolio.web.styles.OnSuccessColor
import cbconnectit.portfolio.web.styles.OnWarningColor
import cbconnectit.portfolio.web.styles.SuccessColor
import cbconnectit.portfolio.web.styles.WarningColor
import cbconnectit.portfolio.web.utils.Constants.COLOR_MODE_KEY
import cbconnectit.portfolio.web.utils.SiteGlobals
import com.materialkobweb.MaterialTheme
import com.materialkobweb.components.toast.ToastColors
import com.materialkobweb.components.toast.ToastContainer
import cbconnectit.portfolio.web.styles.toColorScheme
import com.materialkobweb.utils.Logger
import com.varabyte.kobweb.compose.css.ScrollBehavior
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.fontFamily
import com.varabyte.kobweb.compose.ui.modifiers.lineHeight
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.scrollBehavior
import com.varabyte.kobweb.core.App
import com.varabyte.kobweb.navigation.OpenLinkStrategy
import com.varabyte.kobweb.navigation.open
import com.varabyte.kobweb.silk.SilkApp
import com.varabyte.kobweb.silk.components.layout.Surface
import com.varabyte.kobweb.silk.components.layout.SurfaceVars
import com.varabyte.kobweb.silk.init.InitSilk
import com.varabyte.kobweb.silk.init.InitSilkContext
import com.varabyte.kobweb.silk.init.registerStyleBase
import com.varabyte.kobweb.silk.style.common.SmoothColorStyle
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import com.varabyte.kobweb.silk.theme.colors.loadFromLocalStorage
import com.varabyte.kobweb.silk.theme.colors.systemPreference
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.css.vh

@InitSilk
fun updateTheme(ctx: InitSilkContext) {
    MaterialTheme.setSchemes(lightScheme = CbLightColorScheme, darkScheme = CbDarkColorScheme)

    val colorMode = ColorMode.loadFromLocalStorage(COLOR_MODE_KEY) ?: ColorMode.systemPreference

    ctx.config.initialColorMode = colorMode

    // The site's copy is English. A Dutch version, when it comes, gets its own `/nl/` pages.
    document.documentElement?.setAttribute("lang", "en")

    // Script which runs at load time that needs to be kept in sync with `initialColorMode` above. This code checks
    // if the user's local color mode preference is different from what was exported by Kobweb, replacing it if
    // different to prevent a flash of color after the page loads.
    if (SiteGlobals.isExporting) {
        val node = document.createElement("script").apply {
            textContent = """
                {
                    const storedColor = localStorage.getItem('${COLOR_MODE_KEY}'); // 'LIGHT', 'DARK', or null
                    const desiredColor = storedColor
                         ? `silk-${'$'}{'$'}{storedColor.toLowerCase()}`
                         : (window.matchMedia('(prefers-color-scheme: light)').matches ? 'silk-light' : 'silk-dark');
                    const oppositeColor = desiredColor === 'silk-dark' ? 'silk-light' : 'silk-dark';
                    document.documentElement.classList.replace(oppositeColor, desiredColor);
                }
                """.trimIndent()
        }
        document.head?.appendChild(node)
    }

    ctx.stylesheet.apply {
        registerStyleBase("body") {
            Modifier
                .fontFamily(
                    "-apple-system", "BlinkMacSystemFont", "Segoe UI", "Roboto", "Oxygen", "Ubuntu",
                    "Cantarell", "Fira Sans", "Droid Sans", "Helvetica Neue", "sans-serif"
                )
                .lineHeight(1.4)
                .backgroundColor(SurfaceVars.BackgroundColor.value())
        }
    }
}

@App
@Composable
fun AppEntry(content: @Composable () -> Unit) {
    AuthModule.init(HttpAuthGateway)
    NetworkingConfig.init(
        baseUrl = SiteGlobals.baseUrl,
        refreshToken = { AuthModule.refreshSession() },
        onAuthFailure = {
            // The session can't be refreshed anymore: forget it and send the user home
            AuthModule.setUnauthenticated()
            window.open("/", OpenLinkStrategy.IN_PLACE)
        }
    )

    LaunchedEffect(Unit) {
        AuthModule.refreshAuthStatus()
    }

    LaunchedEffect(SiteGlobals.environment) {
        Logger.init(SiteGlobals.environment)
    }

    SilkApp {
        Surface(modifier = SmoothColorStyle.toModifier()) {
            val colorMode = ColorMode.current

            Box(
                modifier = Modifier
                    .minHeight(100.vh)
                    .scrollBehavior(ScrollBehavior.Smooth),
                content = { content() }
            )

            // Global toast container
            ToastContainer(
                toastColors = ToastColors(
                    successColor = colorMode.SuccessColor,
                    onSuccessColor = colorMode.OnSuccessColor,
                    warningColor = colorMode.WarningColor,
                    onWarningColor = colorMode.OnWarningColor,
                    errorColor = colorMode.toColorScheme.errorContainer,
                    onErrorColor = colorMode.toColorScheme.onErrorContainer,
                    infoColor = colorMode.InfoColor,
                    onInfoColor = colorMode.OnInfoColor
                )
            )
        }
    }
}
