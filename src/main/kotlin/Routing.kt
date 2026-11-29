package eu.sheepearrr

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.auth.*
import io.ktor.server.sessions.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.gzip
import io.ktor.server.plugins.compression.minimumSize
import io.ktor.server.request.receive
import io.ktor.server.request.receiveParameters
import io.ktor.server.request.userAgent
import io.ktor.util.reflect.TypeInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

fun Application.configureRouting() {
    install(Compression) {
        gzip {
            priority = 1.0
            minimumSize(1024)
        }
    }
    routing {
        post("/register") { // TODO: Email verification
            val request = call.receive<RegisterRequest>()
            if (UserRepository.emailExists(request.email))
                call.respond(HttpStatusCode.Conflict, "This email is already registered.")
            val id = UserRepository.createWithPassword(request.email, request.password)
            val token = TokenRepository.createToken(id, call.request.userAgent())
            call.response.cookies.append("Authorization", token, domain = "/", secure = true, httpOnly = true)
            call.respond(HttpStatusCode.Created, id.toString())
        }
    }
}

@Serializable
data class RegisterRequest(val email: String, val password: String)