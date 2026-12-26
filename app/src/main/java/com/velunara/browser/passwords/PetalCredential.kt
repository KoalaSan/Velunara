package com.velunara.browser.passwords

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

// VelunaraCredential Model representing a single saved credential in Velunara Browser's local vault.
@Keep
data class VelunaraCredential(
    @SerializedName("id")
    val id: String,

    @SerializedName("domain")
    val domain: String,

    @SerializedName("originUrl")
    val originUrl: String,

    @SerializedName("username")
    val username: String,

    @SerializedName("password")
    val password: String,

    @SerializedName("createdAt")
    val createdAt: Long = System.currentTimeMillis(),

    @SerializedName("updatedAt")
    val updatedAt: Long = System.currentTimeMillis(),

    @SerializedName("lastUsedAt")
    val lastUsedAt: Long = System.currentTimeMillis(),

    @SerializedName("notes")
    val notes: String = "",

    @SerializedName("isFavorite")
    val isFavorite: Boolean = false,

    @SerializedName("formActionOrigin")
    val formActionOrigin: String? = null,

    @SerializedName("isCompromised")
    val isCompromised: Boolean = false
)
