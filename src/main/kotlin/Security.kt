package eu.sheepearrr

import io.ktor.server.application.*
import io.ktor.server.auth.*

fun Application.configureSecurity() {

    install(Authentication) {
        bearer("auth-bearer") {
            realm = "User authentication"
            authenticate { credential ->
                TokenRepository.findUser(credential.token)
            }
        }
    }
}