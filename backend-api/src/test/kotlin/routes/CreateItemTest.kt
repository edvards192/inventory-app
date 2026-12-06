package com.example.routes

import com.example.database.ItemsTable
import com.example.support.TestContext
import com.example.support.inventoryTest
import com.example.support.json
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.Test
import kotlin.test.assertEquals

class CreateItemTest {

    private fun itemJson(
        title: String = "Sešstūra uzgrieznis M6",
        ean: String = "4750000000001",
        price: Double? = 1.25,
        reorderPoint: Int = 5
    ): String {
        return buildJsonObject {
            put("title", title)
            put("ean", ean)
            put("description", "Uzgrieznis metriskajām skrūvēm.")
            if (price != null) put("price", price)
            put("reorderPoint", reorderPoint)
        }.toString()
    }

    private fun itemCount(): Long {
        return transaction { ItemsTable.selectAll().count() }
    }

    private suspend fun assertRejected(response: HttpResponse, status: HttpStatusCode, message: String) {
        assertEquals(status, response.status)
        assertEquals(message, response.json()["error"]?.jsonPrimitive?.content)
    }

    private suspend fun TestContext.createItem(body: String): HttpResponse {
        return postJson("/items", body)
    }

    @Test
    fun UT_6_createsItemWhenDataIsValid() = inventoryTest {
        val response = createItem(itemJson())

        assertEquals(HttpStatusCode.Created, response.status)
        val id = response.json()["data"]!!.jsonObject["id"]!!.jsonPrimitive.int
        val saved = transaction { ItemsTable.selectAll().single() }
        assertEquals(id, saved[ItemsTable.id])
        assertEquals("Sešstūra uzgrieznis M6", saved[ItemsTable.title])
        assertEquals("4750000000001", saved[ItemsTable.ean])
        assertEquals(userId, saved[ItemsTable.createdBy])
    }

    @Test
    fun UT_7_rejectsEmptyTitle() = inventoryTest {
        val response = createItem(itemJson(title = "  "))

        assertRejected(response, HttpStatusCode.BadRequest, "Title cannot be empty.")
        assertEquals(0, itemCount())
    }

    @Test
    fun UT_8_rejectsTitleLongerThan255Characters() = inventoryTest {
        val response = createItem(itemJson(title = "a".repeat(256)))

        assertRejected(response, HttpStatusCode.BadRequest, "Title cannot be longer than 255 characters.")
        assertEquals(0, itemCount())
    }

    @Test
    fun UT_9_rejectsEanWithWrongLength() = inventoryTest {
        for (ean in listOf("475000000000", "47500000000012")) {
            val response = createItem(itemJson(ean = ean))
            assertRejected(response, HttpStatusCode.BadRequest, "EAN must be exactly 13 characters.")
        }
        assertEquals(0, itemCount())
    }

    @Test
    fun UT_10_rejectsEanContainingLetters() = inventoryTest {
        val response = createItem(itemJson(ean = "47500000000AB"))

        assertRejected(response, HttpStatusCode.BadRequest, "EAN must contain only digits.")
        assertEquals(0, itemCount())
    }

    @Test
    fun UT_11_rejectsNegativePriceAndReorderPoint() = inventoryTest {
        val priceResponse = createItem(itemJson(price = -1.0))
        assertRejected(priceResponse, HttpStatusCode.BadRequest, "Price cannot be negative.")

        val reorderPointResponse = createItem(itemJson(reorderPoint = -1))
        assertRejected(reorderPointResponse, HttpStatusCode.BadRequest, "Reorder point cannot be negative.")

        assertEquals(0, itemCount())
    }

    @Test
    fun UT_12_rejectsDuplicateEan() = inventoryTest {
        assertEquals(HttpStatusCode.Created, createItem(itemJson()).status)

        val response = createItem(itemJson(title = "Cits nosaukums"))

        assertRejected(response, HttpStatusCode.Conflict, "An item with this EAN already exists.")
        assertEquals(1, itemCount())
    }
}
