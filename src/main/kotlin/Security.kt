package eu.sheepearrr

import io.ktor.server.application.*
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import io.ktor.client.*
import io.ktor.client.engine.apache.*
import io.ktor.http.*

fun Application.configureSecurity() {

}