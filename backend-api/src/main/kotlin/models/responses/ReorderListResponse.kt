package com.example.models.responses

import kotlinx.serialization.Serializable
// Papildināšanas pasūtījumu skata dati: aktīvā rinda un vēsture
@Serializable
data class ReorderListResponse(
    val queue: List<ReorderResponse>,
    val history: List<ReorderResponse>
)
