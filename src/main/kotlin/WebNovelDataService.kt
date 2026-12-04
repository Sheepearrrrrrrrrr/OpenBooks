package eu.sheepearrr

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.datetime.CurrentTimestamp
import org.jetbrains.exposed.v1.datetime.timestamp
import kotlin.uuid.Uuid

@Serializable
enum class WebNovelVisibility {
    PUBLIC,
    PRIVATE,
    UNDER_REVIEW
}

data class WebNovelData(val id: Uuid, val visibility: WebNovelVisibility)

object WebNovelDataTable : UuidTable("webnovel_data") {
    val visibility = enumeration<WebNovelVisibility>("visibility")
    val author = uuid("author")
    val title = varchar("title", 60).uniqueIndex()
    val titleLastModified = timestamp("title_last_modified").nullable()
    val summary = varchar("summary", 255).nullable()
    val lastModified = timestamp("last_modified").nullable()
    val createdAt = timestamp("created_at").defaultExpression(CurrentTimestamp)
}

object WebNovelDataRepository {

}