package com.example.techspecvoice.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "specs")
data class SpecEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val categoryId: String,
    val categoryName: String,
    val recognizedInput: String,
    val specText: String,
    val createdAt: Long
)
