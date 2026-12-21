package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_sites")
data class StudySiteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val url: String,
    val logoBase64: String? = null,
    val isPinned: Boolean = false,
    // Metadata flags ONLY — actual credentials live strictly in Android Keystore encrypted storage.
    val autoFillEnabled: Boolean = false,
    val autoFillAutoSubmit: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L
)
