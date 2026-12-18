package cbconnectit.portfolio.web.data.models.dto.responses

import cbconnectit.portfolio.web.data.models.enums.LinkType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LinkDto(
    val id: String,
    val url: String,
    val type: LinkType,
    @SerialName("created_at")
    val createdAt: String,
    @SerialName("updated_at")
    val updatedAt: String
)
