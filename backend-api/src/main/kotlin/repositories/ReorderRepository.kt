package com.example.repositories

import com.example.database.ItemsTable
import com.example.database.ReordersTable
import com.example.database.UsersTable
import com.example.models.ReorderStatus
import com.example.models.requests.CreateReorderRequest
import com.example.models.responses.ReorderListResponse
import com.example.models.responses.ReorderResponse
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDateTime

// Datubāzes darbības ar papildināšanas pasūtījumiem: izveide, nolasīšana un statusa maiņa.
// To izmanto gan API maršruti, gan ReorderProcessor, kas apstrādā rindu.
class ReorderRepository {

    // Pārbauda, vai prece ar šādu ID eksistē
    fun itemExists(itemId: Int): Boolean {
        return transaction {
            ItemsTable
                .selectAll()
                .where { ItemsTable.id eq itemId }
                .limit(1)
                .any()
        }
    }
    // Pārbauda, vai precei jau ir nepabeigts pasūtījums
    fun hasActiveReorderForItem(itemId: Int): Boolean {
        return transaction {
            ReordersTable
                .selectAll()
                // Nepabeigts ir pasūtījums, kas gaida rindā vai tiek apstrādāts
                .where {
                    (ReordersTable.itemId eq itemId) and
                        (ReordersTable.status inList listOf(ReorderStatus.WAITING, ReorderStatus.PROCESSING))
                }
                .limit(1)
                .any()
        }
    }
    // Izveido jaunu pasūtījumu un atgriež tā ID
    fun createReorder(request: CreateReorderRequest, userId: Int): Int {
        return transaction {
            ReordersTable.insert {
                it[ReordersTable.itemId] = request.itemId
                it[ReordersTable.quantity] = request.quantity
                it[ReordersTable.status] = ReorderStatus.WAITING // Jauns pasūtījums vienmēr sāk ar WAITING statusu
                it[ReordersTable.createdBy] = userId
            }[ReordersTable.id]
        }
    }
    // Atgriež vienu pasūtījumu pēc ID vai null, ja tāda nav
    fun getReorderById(reorderId: Int): ReorderResponse? {
        return transaction {
            joinedReorders()
                .where { ReordersTable.id eq reorderId }
                .singleOrNull()
                ?.toReorderResponse()
        }
    }
    // Atgriež aktīvo pasūtījumu rindu un pabeigto pasūtījumu vēsturi
    fun getReorders(): ReorderListResponse {
        return transaction {
            val processing = activeReorders(ReorderStatus.PROCESSING)
            val waiting = activeReorders(ReorderStatus.WAITING)
            // Vēsturē jaunākie pabeigtie pasūtījumi ir pirmie
            val history = joinedReorders()
                .where { ReordersTable.status eq ReorderStatus.COMPLETED }
                .orderBy(
                    ReordersTable.completedAt to SortOrder.DESC,
                    ReordersTable.id to SortOrder.DESC
                )
                .map { it.toReorderResponse() }
            // Rindas sākumā ir pasūtījums, kas jau tiek apstrādāts
            ReorderListResponse(
                queue = processing + waiting,
                history = history
            )
        }
    }
    // Atgriež nepabeigto pasūtījumu ID, lai pēc servera restarta atjaunotu rindu
    fun getActiveReorderIds(): List<Int> {
        return transaction {
            // Vispirms pasūtījumi, kuru apstrāde tika pārtraukta
            val processing = ReordersTable
                .selectAll()
                .where { ReordersTable.status eq ReorderStatus.PROCESSING }
                .orderBy(
                    ReordersTable.createdAt to SortOrder.ASC,
                    ReordersTable.id to SortOrder.ASC
                )
                .map { it[ReordersTable.id] }
            // Pēc tam gaidošie pasūtījumi, vecākie pirmie (FIFO)
            val waiting = ReordersTable
                .selectAll()
                .where { ReordersTable.status eq ReorderStatus.WAITING }
                .orderBy(
                    ReordersTable.createdAt to SortOrder.ASC,
                    ReordersTable.id to SortOrder.ASC
                )
                .map { it[ReordersTable.id] }

            processing + waiting
        }
    }
    // Maina statusu no WAITING uz PROCESSING
    fun markProcessing(reorderId: Int): Boolean {
        return transaction {
            ReordersTable.update(
                // Maina tikai tad, ja pasūtījums vēl gaida rindā
                {
                    (ReordersTable.id eq reorderId) and
                        (ReordersTable.status eq ReorderStatus.WAITING)
                }
            ) {
                it[ReordersTable.status] = ReorderStatus.PROCESSING
            } > 0 // true, ja statuss tika nomainīts
        }
    }
    // Maina statusu no PROCESSING uz COMPLETED un saglabā pabeigšanas laiku
    fun markCompleted(reorderId: Int): Boolean {
        return transaction {
            ReordersTable.update(
                {
                    (ReordersTable.id eq reorderId) and
                        (ReordersTable.status eq ReorderStatus.PROCESSING)
                }
            ) {
                it[ReordersTable.status] = ReorderStatus.COMPLETED
                it[ReordersTable.completedAt] = LocalDateTime.now()
            } > 0
        }
    }
    // Atgriež pasūtījumus ar norādīto statusu, vecākie pirmie
    private fun activeReorders(status: ReorderStatus): List<ReorderResponse> {
        return joinedReorders()
            .where { ReordersTable.status eq status }
            .orderBy(
                ReordersTable.createdAt to SortOrder.ASC,
                ReordersTable.id to SortOrder.ASC
            )
            .map { it.toReorderResponse() }
    }
     // Kopīgs vaicājums: pasūtījumi kopā ar preces un lietotāja datiem
    private fun joinedReorders() = ReordersTable
        .join(
            ItemsTable,
            joinType = JoinType.INNER,
            onColumn = ReordersTable.itemId,
            otherColumn = ItemsTable.id
        )
        .join(
            UsersTable,
            joinType = JoinType.INNER,
            onColumn = ReordersTable.createdBy,
            otherColumn = UsersTable.id
        )
        .selectAll()

    // Pārveido datubāzes rindu par atbildes objektu
    private fun ResultRow.toReorderResponse(): ReorderResponse {
        return ReorderResponse(
            id = this[ReordersTable.id],
            itemId = this[ReordersTable.itemId],
            itemTitle = this[ItemsTable.title],
            quantity = this[ReordersTable.quantity],
            status = this[ReordersTable.status],
            createdAt = this[ReordersTable.createdAt].toString(),
            completedAt = this[ReordersTable.completedAt]?.toString(),
            createdBy = "${this[UsersTable.name]} ${this[UsersTable.surname]}"
        )
    }
}
