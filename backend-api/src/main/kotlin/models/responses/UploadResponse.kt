package com.example.models.responses

import kotlinx.serialization.Serializable
// Atbilde pēc veiksmīgas attēla augšupielādes
@Serializable
data class UploadResponse(
    val imageUrl: String
)