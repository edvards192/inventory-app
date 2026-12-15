package com.example.models.requests

import kotlinx.serialization.Serializable
// Jauna papildināšanas pasūtījuma dati: kurai precei un cik vienības pasūtīt.
@Serializable
data class CreateReorderRequest(
    val itemId: Int,
    val quantity: Int
)
