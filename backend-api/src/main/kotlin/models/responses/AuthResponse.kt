package com.example.models.responses

import kotlinx.serialization.Serializable
// Atbilde pēc veiksmīgas pieteikšanās: lietotāja dati un JWT
// token lietotne izmantos turpmākajiem API pieprasījumiem
@Serializable
data class AuthResponse(
    val id: Int,
    val name: String,
    val surname: String,
    val email: String,
    val token: String 
)
