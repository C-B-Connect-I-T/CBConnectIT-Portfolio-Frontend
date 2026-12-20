package cbconnectit.portfolio.web.navigation

import cbconnectit.portfolio.web.data.models.domain.Tag
import cbconnectit.portfolio.web.utils.Identifiers

private val legacyTagParam = Regex("^${Identifiers.PathParams.Tag}\\d+$")

/**
 * The tag filter of a projects list URL, as written in the URL: Canonical Slugs from `?tags=android,kotlin`, or,
 * for a Legacy ID URL, the ids from `?tag1=<id>&tag2=<id>`. `?tags=` wins when a URL somehow has both.
 */
data class ProjectTagFilter(
    val identifiers: List<String>,
    val isLegacy: Boolean,
) {
    /**
     * The tags this filter names, in URL order, matching each identifier against a tag's slug and then its id (a
     * slug is what new links carry, an id is what old ones did). Unknown identifiers and repeats are dropped.
     */
    fun resolve(tags: List<Tag>): List<Tag> =
        identifiers
            .mapNotNull { identifier -> tags.firstOrNull { it.slug == identifier } ?: tags.firstOrNull { it.id == identifier } }
            .distinctBy { it.id }

    /** True when the URL should be replaced by its slug form, [Navigation.Screen.Projects.getByTagQuery]. */
    fun needsCanonicalUrl(tags: List<Tag>): Boolean = isLegacy || resolve(tags).map { it.slug } != identifiers

    companion object {
        fun fromParams(params: Map<String, String>): ProjectTagFilter {
            val slugs = params[Identifiers.PathParams.Tags]
            if (slugs != null) {
                return ProjectTagFilter(slugs.split(",").map { it.trim() }.filter { it.isNotEmpty() }, isLegacy = false)
            }

            val legacyIds = params.entries
                .filter { legacyTagParam.matches(it.key) }
                .sortedBy { it.key.removePrefix(Identifiers.PathParams.Tag).toIntOrNull() ?: Int.MAX_VALUE }
                .map { it.value }
                .filter { it.isNotBlank() }
            return ProjectTagFilter(legacyIds, isLegacy = legacyIds.isNotEmpty())
        }
    }
}
