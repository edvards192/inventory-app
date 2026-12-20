package com.example.models.responses

import kotlinx.serialization.Serializable
// Pilni preces dati, ko sūta lietotnei: pamatinformācija, atlikumi noliktavās un attēli
@Serializable
data class ItemResponse(
    val id: Int,
    val title: String,
    val ean: String,
    val description: String?,
    val price: Double?,
    val reorderPoint: Int,
    val createdAt: String,
    val updatedAt: String,
    // Atlikums katrā noliktavā
    val storageLocations: List<StorageResponse>,
    // Visi preces attēli
    val images: List<ItemImageResponse>
)