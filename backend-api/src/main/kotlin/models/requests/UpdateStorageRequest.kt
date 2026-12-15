package com.example.models.requests

import kotlinx.serialization.Serializable
// Preces krājuma atjaunināšanas dati - kurā noliktavā un cik vienības.
@Serializable
data class UpdateStorageRequest(
    val warehouseId: Int,
    val count: Int
)