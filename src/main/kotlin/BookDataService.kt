package eu.sheepearrr

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.datetime.CurrentDateTime
import org.jetbrains.exposed.v1.datetime.datetime
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.uuid.Uuid

enum class BookVisibility {
    PUBLIC,
    PRIVATE,
    UNDER_REVIEW
}

enum class BookType {
    NOVEL,
    MANGA,
    WEBNOVEL
}

data class BookData(val id: Uuid, val visibility: BookVisibility, val type: BookType, val title: String, val titleLastModified: LocalDateTime?, val summary: String?, val author: Uuid, val createdAt: LocalDateTime)

object BookDataTable : UuidTable("book_data") {
    val visibility = enumeration<BookVisibility>("visibility")
    val type = enumeration<BookType>("type")
    val title = varchar("title", 64)
    val titleLastModified = datetime("title_last_modified").nullable()
    val summary = varchar("summary", 256).nullable()
    val author = uuid("author")
    val createdAt = datetime("created_at").defaultExpression(CurrentDateTime)
}

object BookDataService {
    suspend fun getBookData(id: Uuid): BookData? = withTransaction {
        BookDataTable
            .selectAll()
            .where { BookDataTable.id eq id }
            .map { BookData(it[BookDataTable.id].value, it[BookDataTable.visibility], it[BookDataTable.type], it[BookDataTable.title], it[BookDataTable.titleLastModified], it[BookDataTable.summary], it[BookDataTable.author], it[BookDataTable.createdAt]) }
            .singleOrNull()
    }

    suspend fun deleteBook(id: Uuid) = withTransaction {
        // TODO: Handle the deletion of metadata and pages
        BookDataTable.deleteWhere { BookDataTable.id eq id }
    }

    suspend fun modifyVisibility(id: Uuid, visibility: BookVisibility) = withTransaction {
        BookDataTable
            .selectAll()
            .where { BookDataTable.id eq id }
            .singleOrNull()?.set(BookDataTable.visibility, visibility)
    }

    suspend fun modifyTitle(id: Uuid, title: String): Boolean = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.let {
            val now = Clock.System.now()
            if (it[BookDataTable.titleLastModified]?.second?.toLong().isSmallerNull(now.epochSeconds + 3.days.inWholeSeconds))
                return@withTransaction false
            it[BookDataTable.title] = title
            it[BookDataTable.titleLastModified] = now.toLocalDateTime(TimeZone.currentSystemDefault())
            return@withTransaction true
        }
        return@withTransaction false
    }

    suspend fun modifySummary(id: Uuid, summary: String?) = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.set(BookDataTable.summary, summary)
    }
}

fun <T> Comparable<T>?.isBiggerNull(other: T?): Boolean = this != null && other != null && this < other
fun <T> Comparable<T>?.isSmallerNull(other: T?) = this != null && other != null && this > other