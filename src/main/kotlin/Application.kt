package eu.sheepearrr

import eu.sheepearrr.BookContentRepository.ensureBookContentRepository
import io.ktor.server.application.Application

suspend fun Application.rootModule() {
    ensureBookContentRepository()
    configureExposed()
    configureSerialization()
    configureSecurity()
    configureRouting()
}
