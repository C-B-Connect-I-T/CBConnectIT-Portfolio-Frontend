package cbconnectit.portfolio.web.utils

import cbconnectit.portfolio.web.data.models.domain.Project
import cbconnectit.portfolio.web.data.models.domain.Service
import cbconnectit.portfolio.web.navigation.Navigation
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * What a page tells search engines about itself. [UpdatePageSeo] turns it into `<head>` tags.
 *
 * @param description the meta description, unique per page (aim for 120 to 160 characters).
 * @param canonicalPath the path (and query, if it identifies the content) crawlers should index this page under.
 * `null` means the page's own route path without its query, which suits pages whose query only filters.
 * @param indexable `false` for pages that must never be indexed (404, admin, a detail page whose content did not
 * load). Even when `true`, only the production environment is indexable, see [robotsContent].
 * @param imageUrl the absolute `og:image` for link previews; `null` means the site's main image.
 * @param ogType the `og:type`: `website`, or `article` for a Project or Service Page.
 * @param structuredData extra JSON-LD for this page (for example [projectJsonLd] and [breadcrumbJsonLd]), written
 * next to the site-wide `Person` and `WebSite` graph, and only on indexable pages.
 */
data class PageSeoConfig(
    val description: String,
    val canonicalPath: String? = null,
    val indexable: Boolean = true,
    val imageUrl: String? = null,
    val ogType: String = "website",
    val structuredData: List<JsonObject> = emptyList(),
)

object Seo {
    const val PRODUCTION = "production"
    const val INDEX = "index,follow"
    const val NO_INDEX = "noindex,nofollow"
}

/** True for `/admin` and everything below it, but not for a public path that merely starts with "admin". */
fun isAdminPath(path: String): Boolean = path == "/admin" || path.startsWith("/admin/")

/**
 * The `robots` meta value: only indexable pages in production get indexed; dev, staging and every `/admin` page are
 * always `noindex,nofollow`, whatever the page asks for.
 */
fun robotsContent(indexable: Boolean, path: String, environment: String): String =
    if (indexable && environment == Seo.PRODUCTION && !isAdminPath(path)) Seo.INDEX else Seo.NO_INDEX

/** Kobweb reports the home page as `/index` (from `@Page("/index")`); crawlers know it as `/`. */
fun canonicalPathFor(routePath: String): String =
    if (routePath == "/index") "/" else routePath.trimEnd('/').ifEmpty { "/" }

/** The browser tab and `og:title`: "Page | C.B. Connect I.T.". */
fun documentTitle(title: String): String = Res.String.DocumentTitle.format(title)

/** Joins the site origin and a path without doubling or dropping the slash between them. */
fun absoluteUrl(origin: String, path: String): String = origin.trimEnd('/') + "/" + path.trimStart('/')

/**
 * `Person` (Christiano) and `WebSite` (this site) as one JSON-LD graph, the identity search engines tie the site to.
 * Built with kotlinx.serialization so every value is escaped correctly.
 */
fun personAndWebsiteJsonLd(siteOrigin: String): JsonObject {
    val siteUrl = absoluteUrl(siteOrigin, "/")
    val personId = "${siteUrl}#person"

    return buildJsonObject {
        put("@context", "https://schema.org")
        putJsonArray("@graph") {
            add(
                buildJsonObject {
                    put("@type", "Person")
                    put("@id", personId)
                    put("name", Res.String.IntroductionName)
                    put("jobTitle", Res.String.IntroductionFunction)
                    put("description", Res.String.IntroductionBody)
                    put("url", siteUrl)
                    put("image", absoluteUrl(siteOrigin, Res.Image.mainImage))
                    putJsonObject("worksFor") {
                        put("@type", "Organization")
                        put("name", Res.String.SiteName)
                        put("url", siteUrl)
                    }
                    put(
                        "sameAs",
                        buildJsonArray {
                            add(Navigation.External.LinkedIn.route)
                            add(Navigation.External.Github.route)
                        }
                    )
                }
            )
            add(
                buildJsonObject {
                    put("@type", "WebSite")
                    put("@id", "${siteUrl}#website")
                    put("url", siteUrl)
                    put("name", Res.String.SiteName)
                    put("description", Res.String.SiteDescription)
                    put("inLanguage", "en")
                    putJsonObject("publisher") { put("@id", personId) }
                }
            )
        }
    }
}

private const val SCHEMA_CONTEXT = "https://schema.org"

/**
 * A Project as a schema.org `CreativeWork`, matching the backend's Crawler Page for the same project, so search
 * engines see the same thing whether they render the page or get the Crawler Page.
 */
fun projectJsonLd(siteOrigin: String, project: Project, description: String): JsonObject {
    val url = absoluteUrl(siteOrigin, Navigation.Screen.Projects.getProject(project.slug))

    return buildJsonObject {
        put("@context", SCHEMA_CONTEXT)
        put("@type", "CreativeWork")
        put("@id", url)
        put("name", project.title)
        put("description", description)
        put("url", url)
        (project.bannerImage ?: project.image)?.let { put("image", it.url) }
        project.tags.map { it.name }.takeIf { it.isNotEmpty() }?.let { put("keywords", it.joinToString(", ")) }
        put("creator", siteOrganization(siteOrigin))
    }
}

/** A Service as a schema.org `Service`, matching the backend's Crawler Page for the same service. */
fun serviceJsonLd(siteOrigin: String, service: Service, description: String): JsonObject {
    val url = absoluteUrl(siteOrigin, Navigation.Screen.Services.getService(service.slug))

    return buildJsonObject {
        put("@context", SCHEMA_CONTEXT)
        put("@type", "Service")
        put("@id", url)
        put("name", service.title)
        put("description", description)
        put("url", url)
        (service.bannerImage ?: service.image)?.let { put("image", it.url) }
        put("provider", siteOrganization(siteOrigin))
    }
}

/** One step of a breadcrumb trail: its name and its path on this site. */
data class Breadcrumb(val name: String, val path: String)

/** A schema.org `BreadcrumbList` for [breadcrumbs], from the home page down to the current page. */
fun breadcrumbJsonLd(siteOrigin: String, breadcrumbs: List<Breadcrumb>): JsonObject = buildJsonObject {
    put("@context", SCHEMA_CONTEXT)
    put("@type", "BreadcrumbList")
    putJsonArray("itemListElement") {
        breadcrumbs.forEachIndexed { index, breadcrumb ->
            add(
                buildJsonObject {
                    put("@type", "ListItem")
                    put("position", index + 1)
                    put("name", breadcrumb.name)
                    put("item", absoluteUrl(siteOrigin, breadcrumb.path))
                }
            )
        }
    }
}

private fun siteOrganization(siteOrigin: String): JsonObject = buildJsonObject {
    put("@type", "Organization")
    put("name", Res.String.SiteName)
    put("url", absoluteUrl(siteOrigin, "/"))
}
