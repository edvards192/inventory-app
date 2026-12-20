package com.example.models.responses

import kotlinx.serialization.Serializable
// Noliktavas dati noliktavu saraksta izvēlnēm
@Serializable
data class WarehouseResponse(
    val id: Int,
    val code: String,
    val name: String
)