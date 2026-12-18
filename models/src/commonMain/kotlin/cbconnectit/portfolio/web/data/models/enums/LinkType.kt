package cbconnectit.portfolio.web.data.models.enums

import kotlinx.serialization.Serializable

@Serializable
enum class LinkType {
    Github,
    LinkedIn,
    PlayStore,
    Unknown;
}
