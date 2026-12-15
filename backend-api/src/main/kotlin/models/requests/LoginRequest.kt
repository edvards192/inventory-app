package com.example.models.requests

import kotlinx.serialization.Serializable
// Pieteikšanās dati, kurus ievada pieteikšanās skatā
@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)
