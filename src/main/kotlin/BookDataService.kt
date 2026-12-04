package eu.sheepearrr

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.datetime.CurrentDateTime
import org.jetbrains.exposed.v1.datetime.datetime
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.slf4j.LoggerFactory
import java.util.UUID
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.uuid.Uuid
import kotlin.uuid.toKotlinUuid

@Serializable
enum class BookVisibility {
    PUBLIC,
    PRIVATE
}

@Serializable
enum class BookType {
    NOVEL,
    MANGA
}

@Serializable
data class BookData(val id: Uuid, val visibility: BookVisibility, val type: BookType, val title: String,
                    val summary: String, val owner: Uuid, val authors: List<String>, val publisher: String, val volumes: List<Uuid>)

object BookDataTable : UuidTable("book_data") {
    val visibility = enumeration<BookVisibility>("visibility")
    val type = enumeration<BookType>("type")
    val title = varchar("title", 255).uniqueIndex()
    val summary = varchar("summary", 255)
    val owner = uuid("owner")
    val authors = text("authors")
    val publisher = varchar("publisher", 255)
    val volumes = text("volumes")
}

object BookDataService {
    val LOGGER = LoggerFactory.getLogger(BookDataService::class.java)

    suspend fun getBookData(id: Uuid): BookData? = withTransaction {
        BookDataTable
            .selectAll()
            .where { BookDataTable.id eq id }
            .map { BookData(it[BookDataTable.id].value, it[BookDataTable.visibility], it[BookDataTable.type],
                it[BookDataTable.title], it[BookDataTable.summary], it[BookDataTable.owner],
                it[BookDataTable.authors].parseAsJsonListOfStrings(), it[BookDataTable.publisher], it[BookDataTable.volumes].parseAsJsonListOfUuids()) }
            .singleOrNull()
    }

    suspend fun deleteBook(id: Uuid) = withTransaction {
        // TODO: Delete book once done with the book content stuff
        BookDataTable.deleteWhere { BookDataTable.id eq id }
    }

    suspend fun modifyVisibility(id: Uuid, visibility: BookVisibility) = withTransaction {
        BookDataTable
            .selectAll()
            .where { BookDataTable.id eq id }
            .singleOrNull()?.set(BookDataTable.visibility, visibility)
    }

    suspend fun modifyTitle(id: Uuid, title: String) = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.set(BookDataTable.title, title)
    }

    suspend fun modifyPublisher(id: Uuid, publisher: String?) = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.set(BookDataTable.publisher, publisher)
    }

    suspend fun addAuthor(id: Uuid, author: String) = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.let { row ->
            row[BookDataTable.authors] = Json.encodeToString(row[BookDataTable.authors].parseAsJsonListOfStrings().toMutableList().apply { add(author) })
        }
    }

    suspend fun removeAuthor(id: Uuid, author: String) = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.let { row ->
            row[BookDataTable.authors] = Json.encodeToString(row[BookDataTable.authors].parseAsJsonListOfStrings().toMutableList().apply { remove(author) })
        }
    }

    suspend fun addVolume(id: Uuid, volume: Uuid) = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.let { row ->
            row[BookDataTable.authors] = Json.encodeToString(row[BookDataTable.authors].parseAsJsonListOfUuids().toMutableList().apply {
                // TODO: Create volume content metadata and shit when book content stuff is done
                this.add(volume)
            })
        }
    }

    suspend fun removeVolume(id: Uuid, volume: Uuid) = withTransaction {
        BookDataTable.selectAll().where { BookDataTable.id eq id }.singleOrNull()?.let { row ->
            row[BookDataTable.authors] = Json.encodeToString(row[BookDataTable.authors].parseAsJsonListOfUuids().toMutableList().apply {
                // TODO: Remove volume content metadata and shit when book content stuff is done
                this.remove(volume)
            })
        }
    }

    fun String.parseAsJsonListOfStrings(): List<String> = try {
        Json.parseToJsonElement(this).jsonArray.map { it.jsonPrimitive.content }
    } catch (e: SerializationException) {
        LOGGER.error("Failed to parse string to string list (authors list?)! This is not supposed to happen! Please investigate! (Malformed text container?)", e)
        emptyList()
    }

    fun String.parseAsJsonListOfUuids(): List<Uuid> = try {
        Json.parseToJsonElement(this).jsonArray.map { UUID.fromString(it.jsonPrimitive.content).toKotlinUuid() }
    } catch (e: SerializationException) {
        LOGGER.error("Failed to parse string to uuid list (volumes list?)! This is not supposed to happen! Please investigate! (Malformed text container?)", e)
        emptyList()
    }
}

fun <T> Comparable<T>?.isBiggerNull(other: T?): Boolean = this != null && other != null && this < other
fun <T> Comparable<T>?.isSmallerNull(other: T?) = this != null && other != null && this > other