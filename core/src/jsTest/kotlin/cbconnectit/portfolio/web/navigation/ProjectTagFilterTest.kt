package cbconnectit.portfolio.web.navigation

import cbconnectit.portfolio.web.data.models.domain.Tag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProjectTagFilterTest {

    private val android = Tag(id = "id-android", name = "Android", slug = "android", createdAt = "", updatedAt = "")
    private val kotlin = Tag(id = "id-kotlin", name = "Kotlin", slug = "kotlin", createdAt = "", updatedAt = "")
    private val tags = listOf(android, kotlin)

    @Test
    fun readsSlugsFromTheTagsParameter() {
        val filter = ProjectTagFilter.fromParams(mapOf("tags" to "android,kotlin"))

        assertEquals(listOf("android", "kotlin"), filter.identifiers)
        assertFalse(filter.isLegacy)
        assertEquals(tags, filter.resolve(tags))
        assertFalse(filter.needsCanonicalUrl(tags))
    }

    @Test
    fun readsLegacyIdsInTheirNumberOrder() {
        val filter = ProjectTagFilter.fromParams(mapOf("tag2" to "id-kotlin", "tag1" to "id-android"))

        assertEquals(listOf("id-android", "id-kotlin"), filter.identifiers)
        assertTrue(filter.isLegacy)
        assertEquals(tags, filter.resolve(tags))
        assertTrue(filter.needsCanonicalUrl(tags))
    }

    @Test
    fun legacyParametersNeedADigitAfterTheTagPrefix() {
        val filter = ProjectTagFilter.fromParams(mapOf("tagline" to "x", "projectId" to "p-1"))

        assertEquals(emptyList(), filter.identifiers)
        assertFalse(filter.isLegacy)
        assertFalse(filter.needsCanonicalUrl(tags))
    }

    @Test
    fun theSlugParameterWinsOverLegacyIds() {
        val filter = ProjectTagFilter.fromParams(mapOf("tags" to "kotlin", "tag1" to "id-android"))

        assertEquals(listOf(kotlin), filter.resolve(tags))
        assertFalse(filter.isLegacy)
    }

    @Test
    fun unknownAndRepeatedIdentifiersAreDroppedAndTheUrlCleanedUp() {
        val filter = ProjectTagFilter.fromParams(mapOf("tags" to "android,unknown,android"))

        assertEquals(listOf(android), filter.resolve(tags))
        assertTrue(filter.needsCanonicalUrl(tags))
    }

    @Test
    fun anIdInTheSlugParameterStillResolves() {
        val filter = ProjectTagFilter.fromParams(mapOf("tags" to "id-kotlin"))

        assertEquals(listOf(kotlin), filter.resolve(tags))
        assertTrue(filter.needsCanonicalUrl(tags))
    }

    @Test
    fun emptyValuesAreIgnored() {
        val filter = ProjectTagFilter.fromParams(mapOf("tags" to " , android,"))

        assertEquals(listOf("android"), filter.identifiers)
    }
}
