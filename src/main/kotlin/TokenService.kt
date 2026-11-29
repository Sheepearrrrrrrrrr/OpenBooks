package eu.sheepearrr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.datetime.CurrentTimestamp
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.security.SecureRandom
import java.util.Base64
import kotlin.uuid.Uuid

object TokenTable : LongIdTable("tokens") {
    val userId = reference("user_id", UserTable.id, onDelete = ReferenceOption.CASCADE)
    val token = varchar("token", 64).uniqueIndex()
    val deviceName = varchar("device_name", 100).nullable()
    val createdAt = timestamp("created_at").defaultExpression(CurrentTimestamp)
}

object TokenRepository {
    private val tokenSecureRandom = SecureRandom()
    private val tokenBase64Encoder = Base64.getUrlEncoder().withoutPadding()

    fun generateToken(byteLength: Int = 32): String {
        val bytes = ByteArray(byteLength)
        tokenSecureRandom.nextBytes(bytes)
        return tokenBase64Encoder.encodeToString(bytes)
    }

    suspend fun createToken(userId: Uuid, token: String, deviceName: String?) = withTransaction {
        TokenTable.insert {
            it[TokenTable.userId] = userId
            it[TokenTable.token] = token
            it[TokenTable.deviceName] = deviceName
        }
        token
    }

    suspend fun createToken(userId: Uuid, deviceName: String?) = createToken(userId, generateToken(), deviceName)

    suspend fun findUser(token: String): Uuid? = withTransaction {
        TokenTable
            .selectAll()
            .where { TokenTable.token eq token }
            .singleOrNull()
            ?.get(TokenTable.userId)
    }

    suspend fun revokeToken(token: String) = withTransaction {
        TokenTable.deleteWhere { TokenTable.token eq token }
    }

    suspend fun revokeAllTokens(userId: Uuid) = withTransaction {
        TokenTable.deleteWhere { TokenTable.userId eq userId }
    }
}