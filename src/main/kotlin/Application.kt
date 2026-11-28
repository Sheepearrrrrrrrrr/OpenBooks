package eu.sheepearrr

import io.ktor.server.application.Application

suspend fun Application.rootModule() {
    configureExposed()
    configureSerialization()
    configureSecurity()
    configureRouting()
}
