package com.example.models.requests

import kotlinx.serialization.Serializable
// Pilns preces atlikumu saraksts visās noliktavās, kas aizstāj iepriekšējos datus.
// Vecie ieraksti tiek dzēsti, un saglabā tikai noliktavas, kurās atlikums ir lielāks par 0.

@Serializable
data class ReplaceStorageRequest(
    val storageLocations: List<UpdateStorageRequest>
)