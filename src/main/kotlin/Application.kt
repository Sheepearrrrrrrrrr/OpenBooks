package eu.sheepearrr

import eu.sheepearrr.WebNovelContentRepository.ensureWebNovelContentRepository
import io.ktor.server.application.Application

suspend fun Application.rootModule() {
    ensureWebNovelContentRepository()
    configureExposed()
    configureSerialization()
    configureSecurity()
    configureRouting()
}
