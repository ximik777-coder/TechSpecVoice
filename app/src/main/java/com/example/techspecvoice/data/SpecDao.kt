package com.example.techspecvoice.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpecDao {

    @Query("SELECT * FROM specs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SpecEntity>>

    @Query("SELECT * FROM specs WHERE id = :id")
    suspend fun getById(id: Long): SpecEntity?

    @Insert
    suspend fun insert(entity: SpecEntity): Long

    @Delete
    suspend fun delete(entity: SpecEntity)
}
