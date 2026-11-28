package eu.sheepearrr

import io.ktor.server.application.*
import org.jetbrains.exposed.v1.jdbc.Database

suspend fun Application.configureExposed() {
    val database = Database.connect(
        url = System.getenv("DATABASE_URL"),
        user = System.getenv("DATABASE_USER"),
        password = System.getenv("DATABASE_PASSWORD")
    )
}
