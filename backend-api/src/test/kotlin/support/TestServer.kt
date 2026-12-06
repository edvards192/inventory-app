package com.example.support

import com.example.database.ItemImagesTable
import com.example.database.ItemsTable
import com.example.database.ReordersTable
import com.example.database.StorageTable
import com.example.database.UsersTable
import com.example.database.WarehousesTable
import com.example.plugins.configureAuthentication
import com.example.plugins.configureSerialization
import com.example.plugins.configureStatusPages
import com.example.repositories.ReorderRepository
import com.example.routes.itemRoutes
import com.example.routes.reorderRoutes
import com.example.security.JwtConfig
import com.example.services.ReorderProcessor
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.server.auth.authenticate
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object TestDatabase {

    private var connected = false

    fun reset(): Int {
        if (!connected) {
            Database.connect(
                url = "jdbc:h2:mem:inventory_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                driver = "org.h2.Driver"
            )
            connected = true
        }
        return transaction {
            SchemaUtils.drop(ReordersTable, ItemImagesTable, StorageTable, ItemsTable, WarehousesTable, UsersTable)
            SchemaUtils.create(UsersTable, WarehousesTable, ItemsTable, StorageTable, ItemImagesTable, ReordersTable)
            UsersTable.insert {
                it[name] = "Test"
                it[surname] = "User"
                it[email] = "test.user@example.com"
                it[passwordHash] = "not-used"
            }[UsersTable.id]
        }
    }
}

class TestContext(
    val builder: ApplicationTestBuilder,
    val userId: Int,
    private val token: String
) {
    suspend fun postJson(path: String, body: String): HttpResponse {
        return builder.client.post(path) {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }
}

fun inventoryTest(block: suspend TestContext.() -> Unit) = testApplication {
    environment {
        config = MapApplicationConfig()
    }
    application {
        configureSerialization()
        configureStatusPages()
        configureAuthentication()
        routing {
            authenticate("auth-jwt") {
                itemRoutes()
                reorderRoutes(ReorderProcessor(ReorderRepository()))
            }
        }
    }
    val userId = TestDatabase.reset()
    TestContext(this, userId, JwtConfig.generateToken(userId)).block()
}

suspend fun HttpResponse.json(): JsonObject {
    return Json.parseToJsonElement(bodyAsText()).jsonObject
}
