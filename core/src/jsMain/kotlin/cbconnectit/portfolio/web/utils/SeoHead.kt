package cbconnectit.portfolio.web.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.varabyte.kobweb.core.rememberPageContext
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.asList

private const val JSON_LD_ID = "person-website-jsonld"
private const val PAGE_JSON_LD_CLASS = "page-jsonld"

/**
 * The public origin used for canonical, `og:url` and JSON-LD URLs. `BASE_URL` is the site's own host in every
 * environment (the backend shares it), and it is baked in at export time, when `window.location` is the exporter's
 * localhost. Local development without `BASE_URL` falls back to the current origin.
 */
val siteOrigin: String
    get() = SiteGlobals.baseUrl.ifBlank { window.location.origin }

/**
 * Writes the page's title-related, robots, canonical, Open Graph and Twitter tags into `<head>`, plus the `Person` and
 * `WebSite` JSON-LD for indexable pages. Kobweb's export snapshots the DOM, so the tags end up in the exported HTML.
 *
 * Every tag is set or removed on each call, so nothing from the previous page survives client-side navigation.
 *
 * @param title the full document title, as the browser tab shows it (see [documentTitle]).
 */
@Composable
fun UpdatePageSeo(title: String, seo: PageSeoConfig) {
    val routePath = rememberPageContext().route.path

    LaunchedEffect(title, seo, routePath) {
        // Indexable pages keep their canonical and JSON-LD on dev and staging too, so every export looks the same;
        // only the robots tag differs per environment.
        val indexablePage = seo.indexable && !isAdminPath(routePath)
        val canonicalUrl = if (indexablePage) absoluteUrl(siteOrigin, seo.canonicalPath ?: canonicalPathFor(routePath)) else null

        setMeta("name", "robots", robotsContent(seo.indexable, routePath, SiteGlobals.environment))

        setMeta("name", "description", seo.description)

        setMeta("property", "og:title", title)
        setMeta("property", "og:description", seo.description)
        setMeta("property", "og:type", seo.ogType)
        setMeta("property", "og:site_name", Res.String.SiteName)
        setMeta("property", "og:image", seo.imageUrl ?: absoluteUrl(siteOrigin, Res.Image.mainImage))
        setMeta("property", "og:url", canonicalUrl)
        setCanonicalLink(canonicalUrl)

        setMeta("name", "twitter:card", "summary")
        setMeta("name", "twitter:title", title)
        setMeta("name", "twitter:description", seo.description)

        setPersonAndWebsiteJsonLd(if (indexablePage) personAndWebsiteJsonLd(siteOrigin).toString() else null)
        setPageJsonLd(if (indexablePage) seo.structuredData.map { it.toString() } else emptyList())
    }
}

/** Sets `<meta [attribute]="[key]" content="[content]">`, creating it if needed; a `null` [content] removes it. */
private fun setMeta(attribute: String, key: String, content: String?) {
    val existing = document.head?.querySelector("meta[$attribute='$key']")
    when {
        content == null -> existing?.remove()
        existing != null -> existing.setAttribute("content", content)
        else -> document.head?.appendChild(
            document.createElement("meta").apply {
                setAttribute(attribute, key)
                setAttribute("content", content)
            }
        )
    }
}

/** Points `<link rel="canonical">` at [url]; `null` removes it (a page that must not be indexed has no canonical). */
private fun setCanonicalLink(url: String?) {
    val existing = document.head?.querySelector("link[rel='canonical']")
    when {
        url == null -> existing?.remove()
        existing != null -> existing.setAttribute("href", url)
        else -> document.head?.appendChild(
            document.createElement("link").apply {
                setAttribute("rel", "canonical")
                setAttribute("href", url)
            }
        )
    }
}

/** Replaces the page's own JSON-LD scripts (see [PageSeoConfig.structuredData]) with [jsons]. */
private fun setPageJsonLd(jsons: List<String>) {
    document.head?.querySelectorAll("script.$PAGE_JSON_LD_CLASS")?.asList()?.forEach { (it as? Element)?.remove() }

    jsons.forEach { json ->
        document.head?.appendChild(
            document.createElement("script").apply {
                className = PAGE_JSON_LD_CLASS
                setAttribute("type", "application/ld+json")
                textContent = json
            }
        )
    }
}

private fun setPersonAndWebsiteJsonLd(json: String?) {
    document.getElementById(JSON_LD_ID)?.remove()
    if (json == null) return

    document.head?.appendChild(
        document.createElement("script").apply {
            id = JSON_LD_ID
            setAttribute("type", "application/ld+json")
            textContent = json
        }
    )
}
