package com.example.routes

import com.example.database.ReordersTable
import com.example.support.TestContext
import com.example.support.inventoryTest
import com.example.support.json
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.Test
import kotlin.test.assertEquals

class CreateReorderTest {

    private suspend fun TestContext.createItem(): Int {
        val response = postJson(
            "/items",
            """{"title":"Kabeļu savilcējs C62","ean":"4750000000002","price":0.15,"reorderPoint":10}"""
        )
        assertEquals(HttpStatusCode.Created, response.status)
        return response.json()["data"]!!.jsonObject["id"]!!.jsonPrimitive.int
    }

    private suspend fun TestContext.createReorder(itemId: Int, quantity: Int) =
        postJson("/reorders", """{"itemId":$itemId,"quantity":$quantity}""")

    private fun reorderCount(): Long {
        return transaction { ReordersTable.selectAll().count() }
    }

    @Test
    fun UT_13_createsReorderWithWaitingStatus() = inventoryTest {
        val itemId = createItem()

        val response = createReorder(itemId, 200)

        assertEquals(HttpStatusCode.Created, response.status)
        val data = response.json()["data"]!!.jsonObject
        assertEquals(itemId, data["itemId"]!!.jsonPrimitive.int)
        assertEquals(200, data["quantity"]!!.jsonPrimitive.int)
        assertEquals("WAITING", data["status"]!!.jsonPrimitive.content)
        assertEquals("Test User", data["createdBy"]!!.jsonPrimitive.content)
        assertEquals(1, reorderCount())
    }

    @Test
    fun UT_14_rejectsQuantityNotGreaterThanZero() = inventoryTest {
        val itemId = createItem()

        for (quantity in listOf(0, -5)) {
            val response = createReorder(itemId, quantity)
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertEquals("Quantity must be greater than 0.", response.json()["error"]!!.jsonPrimitive.content)
        }
        assertEquals(0, reorderCount())
    }

    @Test
    fun UT_15_rejectsReorderForMissingItem() = inventoryTest {
        val response = createReorder(999, 50)

        assertEquals(HttpStatusCode.NotFound, response.status)
        assertEquals("Item not found.", response.json()["error"]!!.jsonPrimitive.content)
        assertEquals(0, reorderCount())
    }

    @Test
    fun UT_16_rejectsSecondActiveReorderForSameItem() = inventoryTest {
        val itemId = createItem()
        assertEquals(HttpStatusCode.Created, createReorder(itemId, 100).status)

        val response = createReorder(itemId, 50)

        assertEquals(HttpStatusCode.Conflict, response.status)
        assertEquals("Item already has an active reorder.", response.json()["error"]!!.jsonPrimitive.content)
        assertEquals(1, reorderCount())
    }
}
