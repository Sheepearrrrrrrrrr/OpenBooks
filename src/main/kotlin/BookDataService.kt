package eu.sheepearrr

import kotlinx.datetime.LocalDateTime
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.datetime.CurrentDateTime
import org.jetbrains.exposed.v1.datetime.datetime
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.uuid.Uuid

enum class BookVisibility {
    PUBLIC,
    PRIVATE,
    UNDER_REVIEW
}

data class BookData(val id: Uuid, val visibility: BookVisibility, val title: String, val titleLastModified: LocalDateTime?, val summary: String?, val author: Uuid, val metadata: String, val createdAt: LocalDateTime)

object BookDataTable : UuidTable("book_data") {
    val visibility = enumeration<BookVisibility>("visibility")
    val title = varchar("title", 64)
    val titleLastModified = datetime("title_last_modified").nullable()
    val summary = varchar("summary", 256).nullable()
    val author = uuid("author")
    val metadata = text("metadata").uniqueIndex()
    val createdAt = datetime("created_at").defaultExpression(CurrentDateTime)
}

object BookDataService {
    suspend fun getBookData(id: Uuid): BookData? = withTransaction {
        BookDataTable
            .selectAll()
            .where { BookDataTable.id eq id }
            .map { BookData(it[BookDataTable.id].value, it[BookDataTable.visibility], it[BookDataTable.title], it[BookDataTable.titleLastModified], it[BookDataTable.summary], it[BookDataTable.author], it[BookDataTable.metadata], it[BookDataTable.createdAt]) }
            .singleOrNull()
    }


}