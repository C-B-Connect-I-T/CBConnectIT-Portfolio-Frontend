package cbconnectit.portfolio.web.utils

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

    private fun JsonObject.string(key: String) = getValue(key).jsonPrimitive.content
}
