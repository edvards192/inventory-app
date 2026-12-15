package com.example.models

import kotlinx.serialization.Serializable
// Papildināšanas pasūtījumu statusi
@Serializable
enum class ReorderStatus {
    WAITING, // Gaida rindā uz apstrādi
    PROCESSING, // Pašlaik tiek apstrādāts
    COMPLETED // Apstrāde pabeigta
}
