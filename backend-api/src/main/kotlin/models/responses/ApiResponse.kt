package com.example.models.responses

import kotlinx.serialization.Serializable

// Vienots atbildes formāts visiem API pieprasījumiem: dati vai kļūdas paziņojums.
// T ir jebkurš atbildes tips, piemēram, ItemResponse vai preču saraksts.
@Serializable
data class ApiResponse<T>(
    val data: T? = null, // Atbildes dati, ja radusies kļūda, ir null
    val error: String? = null // Kļūdas teksts, ja viss izdevies, ir null
)