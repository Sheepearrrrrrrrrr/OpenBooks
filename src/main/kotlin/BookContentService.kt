package eu.sheepearrr

import io.ktor.server.application.Application
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.createDirectory
import kotlin.io.path.createFile
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.uuid.Uuid

@Serializable
data class BookMetadata(val id: Uuid, val parts: List<String>, val images: Int)

object BookContentRepository {
    const val MAX_DENOTE_NAME_LENGTH = 20
    val bookDirectory: Path = Paths.get(".").toAbsolutePath().resolve("books")

    suspend fun Application.ensureBookContentRepository() {
        if (!bookDirectory.isDirectory())
            bookDirectory.createDirectory()
    }

    suspend fun readBookMetadata(id: Uuid): String? {
        val metadataFile = bookDirectory.resolve("${id}_data.json")
        if (!metadataFile.exists())
            return null
        return metadataFile.readText()
    }

    suspend fun parseBookMetadata(id: Uuid): BookMetadata? = readBookMetadata(id)?.let { Json.decodeFromString(BookMetadata.serializer(), it) }

    suspend fun writeBookMetadata(metadata: BookMetadata) =
        bookDirectory.resolve("${metadata.id}_data.json").writeText(Json.encodeToString(BookMetadata.serializer(), metadata))

    suspend fun savePage(id: Uuid, page: Int, denoteName: String, content: String): Boolean {
        val metadata = parseBookMetadata(id) ?: return false
        if (metadata.parts.size < page || denoteName.length > MAX_DENOTE_NAME_LENGTH)
            return false
        writeBookMetadata(BookMetadata(id, metadata.parts.toMutableList().apply { this[page] = denoteName }, metadata.images))
        val pageFile = bookDirectory.resolve("${metadata.id}_${page}.json")
        if (!pageFile.exists())
            pageFile.createFile()
        pageFile.writeText(content)
        return true
    }

    suspend fun readPage(id: Uuid, page: Int): String? {
        val pageFile = bookDirectory.resolve("${id}_page_${page}.json")
        if (!pageFile.exists())
            return null
        return pageFile.readText()
    }

    suspend fun deleteBook(id: Uuid) {
        bookDirectory.toFile().listFiles { file, name -> name.startsWith(id.toString()) }?.forEach { file -> file.delete() }
    }

    suspend fun isPageValid(strContent: String): Boolean {
        val content: JsonElement
        try {
            content = Json.parseToJsonElement(strContent)
        } catch (e: SerializationException) {
            return false
        }
        if (content !is JsonObject || !content.containsKey("title") || content["title"] !is JsonArray || !content.containsKey("content") || content["content"] !is JsonArray)
            return false
        for (line in content["title"]!!.jsonArray)
            if (line !is JsonPrimitive || !line.isString)
                return false
        for (segment in content["content"]!!.jsonArray) {
            if (segment !is JsonObject || !segment.containsKey("type") || segment["type"] !is JsonPrimitive || !segment["type"]!!.jsonPrimitive.isString)
                return false
            when (segment["type"]!!.jsonPrimitive.content) {
                "text" -> {
                    if (!segment.containsKey("value") || segment["value"] !is JsonPrimitive || !segment["value"]!!.jsonPrimitive.isString)
                        return false
                }
                "separator" -> {}
                "lil-separator" -> {}
                "image" -> {
                    if (!segment.containsKey("index") || segment["index"] !is JsonPrimitive || segment["index"]!!.jsonPrimitive.intOrNull == null)
                        return false
                }
                else -> return false
            }
        }
        return true
    }
}