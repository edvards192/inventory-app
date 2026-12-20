package com.example.models.responses

import kotlinx.serialization.Serializable

// Viena preces attēla dati, kas tiek nosūtīti kā daļa no ItemResponse attēlu saraksta.
// Preču sarakstā tiek nosūtīts tikai pirmais attēls, bet preces detaļās visi attēli.
@Serializable
data class ItemImageResponse(
    val id: Int,
    // Attēla adrese servera krātuvē
    val url: String, 
    // Attēla kārtas numurs
    val sortOrder: Int  
)