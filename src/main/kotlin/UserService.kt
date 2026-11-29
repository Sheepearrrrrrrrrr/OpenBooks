package eu.sheepearrr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertIgnoreAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.inTopLevelSuspendTransaction
import java.security.SecureRandom
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class User(val id: Uuid, val email: String, val username: String, val displayName: String?)

object UserTable : Table("users") {
    val id = uuid("id").uniqueIndex()
    val email = varchar("email", 128).uniqueIndex()
    val password = binary("password", 32).nullable()
    val salt = binary("salt", 16).nullable()
    val username = varchar("username", 36).uniqueIndex()
    val displayName = varchar("display_name", 32).nullable()
}

object UserRepository {
    private val saltSecureRandom = SecureRandom()

    private fun generateSalt(): ByteArray {
        val salt = ByteArray(16)
        saltSecureRandom.nextBytes(salt)
        return salt
    }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val builder = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .withIterations(2)
            .withMemoryAsKB(65536)
            .withParallelism(1)
            .withSalt(salt)
        val generator = Argon2BytesGenerator()
        generator.init(builder.build())
        val result = ByteArray(32)
        generator.generateBytes(password.toByteArray(Charsets.UTF_8), result, 0, 32)
        return result
    }

    suspend fun findUser(userId: Uuid): User? = withTransaction {
        UserTable.selectAll()
            .where { UserTable.id eq userId }
            .map { User(it[UserTable.id], it[UserTable.email], it[UserTable.username], it[UserTable.displayName]) }
            .singleOrNull()
    }

    suspend fun emailExists(email: String): Boolean = withTransaction {
        !UserTable.selectAll()
            .where { UserTable.email eq email }
            .empty()
    }

    suspend fun findUserIdWithEmail(email: String): Uuid? = withTransaction {
        UserTable.selectAll()
            .where { UserTable.email eq email }
            .map { it[UserTable.id] }
            .singleOrNull()
    }

    suspend fun findUserWithEmail(email: String): User? = withTransaction {
        UserTable.selectAll()
            .where { UserTable.email eq email }
            .map { User(it[UserTable.id], it[UserTable.email], it[UserTable.username], it[UserTable.displayName]) }
            .singleOrNull()
    }

    suspend fun isPasswordCorrect(email: String, password: String): Boolean = withTransaction {
        UserTable.selectAll().where { UserTable.email eq email }.singleOrNull()?.let { row ->
            if (row[UserTable.password] == null)
                return@withTransaction false
            row[UserTable.password].contentEquals(hashPassword(password, row[UserTable.salt]!!))
        }
        false
    }

    @OptIn(ExperimentalUuidApi::class)
    suspend fun createWithPassword(email: String, password: String) = withTransaction {
        val id = Uuid.generateV4()
        UserTable.insert {
            it[UserTable.id] = id
            it[UserTable.email] = email
            val salt = generateSalt()
            it[UserTable.password] = hashPassword(password, salt)
            it[UserTable.salt] = salt
            it[UserTable.username] = id.toString()
        }
        id
    }

    @OptIn(ExperimentalUuidApi::class)
    suspend fun createWithoutPassword(email: String) = withTransaction {
        UserTable.insert {
            it[UserTable.id] = Uuid.generateV4()
            it[UserTable.email] = email
            it[UserTable.username] = it[UserTable.id].toString()
        }[UserTable.id]
    }

    suspend fun setPassword(userId: Uuid, password: String) = withTransaction {
        UserTable.selectAll().where { UserTable.id eq userId }.singleOrNull()?.let { row ->
            val salt = generateSalt()
            row[UserTable.password] = hashPassword(password, salt)
            row[UserTable.salt] = salt
        }
    }

    suspend fun setUsername(userId: Uuid, username: String) = withTransaction {
        UserTable.selectAll().where { UserTable.id eq userId }.singleOrNull()?.set(UserTable.username, username)
    }

    suspend fun setDisplayName(userId: Uuid, displayName: String?) = withTransaction {
        UserTable.selectAll().where { UserTable.id eq userId }.singleOrNull()?.set(UserTable.displayName, displayName)
    }
}

suspend fun <T> withTransaction(block: suspend JdbcTransaction.() -> T): T = withContext(Dispatchers.IO) {
    inTopLevelSuspendTransaction { block() }
}