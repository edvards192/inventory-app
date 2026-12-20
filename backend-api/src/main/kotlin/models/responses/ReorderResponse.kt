package com.example.models.responses

import com.example.models.ReorderStatus
import kotlinx.serialization.Serializable
// Viena papildpasūtījuma dati, kas apvienoti ar preces nosaukumu un pasūtītāja vārdu.
@Serializable
data class ReorderResponse(
    val id: Int,
    val itemId: Int,
    val itemTitle: String,
    val quantity: Int,
    val status: ReorderStatus, // WAITING, PROCESSING vai COMPLETED
    val createdAt: String,
    val completedAt: String?, // NULL, kamēr pasūtījums nav pabeigts
    val createdBy: String 
)
