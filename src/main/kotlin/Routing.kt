package eu.sheepearrr

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.auth.*
import io.ktor.server.sessions.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.gzip
import io.ktor.server.plugins.compression.minimumSize

fun Application.configureRouting() {
    install(Compression) {
        gzip {
            priority = 1.0
            minimumSize(1024)
        }
    }
    routing {

    }
}