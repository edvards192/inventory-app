package com.example.models.responses

import kotlinx.serialization.Serializable
// Preces atlikums vienā noliktavā kopā ar noliktavas kodu un nosaukumu

@Serializable
data class StorageResponse(
    val warehouseId: Int,
    val warehouseCode: String,
    val warehouseName: String,
    val count: Int
)