package cbconnectit.portfolio.web.utils

import cbconnectit.portfolio.web.data.models.domain.MediaFile
import cbconnectit.portfolio.web.data.models.domain.Project
import cbconnectit.portfolio.web.data.models.domain.Service
import cbconnectit.portfolio.web.data.models.domain.Tag
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeoTest {

    @Test
    fun onlyIndexablePublicPagesInProductionAreIndexed() {
        assertEquals(Seo.INDEX, robotsContent(indexable = true, path = "/services", environment = "production"))
    }

    @Test
    fun developmentAndStagingAreNeverIndexed() {
        assertEquals(Seo.NO_INDEX, robotsContent(indexable = true, path = "/", environment = "development"))
        assertEquals(Seo.NO_INDEX, robotsContent(indexable = true, path = "/", environment = "staging"))
    }

    @Test
    fun aNonIndexablePageIsNoindexInProduction() {
        assertEquals(Seo.NO_INDEX, robotsContent(indexable = false, path = "/projects", environment = "production"))
    }

    @Test
    fun adminPagesAreNoindexEvenWhenTheyAskToBeIndexed() {
        assertEquals(Seo.NO_INDEX, robotsContent(indexable = true, path = "/admin", environment = "production"))
        assertEquals(Seo.NO_INDEX, robotsContent(indexable = true, path = "/admin/login", environment = "production"))
    }

    @Test
    fun adminPathMatchesTheBackOfficeOnly() {
        assertTrue(isAdminPath("/admin"))
        assertTrue(isAdminPath("/admin/projects/manage"))
        assertFalse(isAdminPath("/administration"))
        assertFalse(isAdminPath("/projects"))
    }

    @Test
    fun canonicalPathMapsTheIndexPageToTheRoot() {
        assertEquals("/", canonicalPathFor("/index"))
        assertEquals("/", canonicalPathFor("/"))
        assertEquals("/services", canonicalPathFor("/services/"))
        assertEquals("/services/service", canonicalPathFor("/services/service"))
    }

    @Test
    fun absoluteUrlJoinsWithExactlyOneSlash() {
        assertEquals("https://cb-connect-it.com/", absoluteUrl("https://cb-connect-it.com/", "/"))
        assertEquals("https://cb-connect-it.com/projects", absoluteUrl("https://cb-connect-it.com", "projects"))
        assertEquals("https://cb-connect-it.com/projects", absoluteUrl("https://cb-connect-it.com/", "/projects"))
    }

    @Test
    fun documentTitleAddsTheBrand() {
        assertEquals("Projects | C.B. Connect I.T.", documentTitle("Projects"))
    }

    @Test
    fun jsonLdHoldsAPersonAndAWebsiteOnTheGivenOrigin() {
        // Round-trip through the parser: the script content must be valid JSON
        val jsonLd = Json.parseToJsonElement(personAndWebsiteJsonLd("https://cb-connect-it.com").toString()).jsonObject
        val graph = jsonLd["@graph"]!!.jsonArray.map { it.jsonObject }

        assertEquals("https://schema.org", jsonLd.string("@context"))
        assertEquals(listOf("Person", "WebSite"), graph.map { it.string("@type") })

        val person = graph.first()
        assertEquals("Christiano Bolla", person.string("name"))
        assertEquals("https://cb-connect-it.com/#person", person.string("@id"))
        assertEquals("https://cb-connect-it.com/images/img_person_main.png", person.string("image"))

        val website = graph.last()
        assertEquals("https://cb-connect-it.com/", website.string("url"))
        assertEquals("https://cb-connect-it.com/#person", website["publisher"]!!.jsonObject.string("@id"))
    }

    @Test
    fun projectJsonLdIsACreativeWorkUnderTheSlugUrl() {
        val json = projectJsonLd("https://cb-connect-it.com", project(), "A Pokédex app.")

        assertEquals("CreativeWork", json.string("@type"))
        assertEquals("https://cb-connect-it.com/projects/pokedex", json.string("@id"))
        assertEquals("https://cb-connect-it.com/projects/pokedex", json.string("url"))
        assertEquals("Pokédex", json.string("name"))
        assertEquals("A Pokédex app.", json.string("description"))
        assertEquals("https://cb-connect-it.com/api/uploads/banner.png", json.string("image"))
        assertEquals("Android, Kotlin", json.string("keywords"))
        assertEquals("Organization", json["creator"]!!.jsonObject.string("@type"))
    }

    @Test
    fun projectJsonLdLeavesOutWhatTheProjectLacks() {
        val json = projectJsonLd("https://cb-connect-it.com", project().copy(bannerImage = null, image = null, tags = emptyList()), "x")

        assertFalse("image" in json)
        assertFalse("keywords" in json)
    }

    @Test
    fun serviceJsonLdIsAServiceUnderTheSlugUrl() {
        val service = Service(
            id = "s-1", image = null, bannerImage = null, title = "Android development", slug = "android-development",
            description = "", createdAt = "", updatedAt = ""
        )

        val json = serviceJsonLd("https://cb-connect-it.com/", service, "Apps.")

        assertEquals("Service", json.string("@type"))
        assertEquals("https://cb-connect-it.com/services/android-development", json.string("url"))
        assertEquals("Organization", json["provider"]!!.jsonObject.string("@type"))
    }

    @Test
    fun breadcrumbJsonLdNumbersTheTrailFromOne() {
        val json = breadcrumbJsonLd(
            "https://cb-connect-it.com",
            listOf(Breadcrumb("Home", "/"), Breadcrumb("Projects", "/projects"), Breadcrumb("Pokédex", "/projects/pokedex"))
        )

        val items = json.getValue("itemListElement").jsonArray.map { it.jsonObject }
        assertEquals("BreadcrumbList", json.string("@type"))
        assertEquals(listOf("1", "2", "3"), items.map { it.string("position") })
        assertEquals(
            listOf("https://cb-connect-it.com/", "https://cb-connect-it.com/projects", "https://cb-connect-it.com/projects/pokedex"),
            items.map { it.string("item") }
        )
    }

    private fun project() = Project(
        id = "p-1",
        bannerImage = MediaFile(url = "https://cb-connect-it.com/api/uploads/banner.png", originalFilename = "", altText = "", mimeType = ""),
        image = null,
        title = "Pokédex",
        slug = "pokedex",
        shortDescription = "",
        description = "",
        links = emptyList(),
        tags = listOf(
            Tag(id = "t-1", name = "Android", slug = "android", createdAt = "", updatedAt = ""),
            Tag(id = "t-2", name = "Kotlin", slug = "kotlin", createdAt = "", updatedAt = ""),
        ),
        createdAt = "",
        updatedAt = ""
    )

    private fun JsonObject.string(key: String) = getValue(key).jsonPrimitive.content
}
