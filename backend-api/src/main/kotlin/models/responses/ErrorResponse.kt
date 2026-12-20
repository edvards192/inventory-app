package com.example.models.responses

import kotlinx.serialization.Serializable

// Kļūdas atbilde neparedzētām servera kļūdām (HTTP 500)
// Pārējās kļūdas tiek sūtītas caur ApiResponse error lauku
@Serializable
data class ErrorResponse(
    val error: String
)