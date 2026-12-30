package com.oneauth.app.data.db

import androidx.room.*
import com.oneauth.app.data.model.PasswordEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface PasswordEntryDao {

    @Query("SELECT * FROM password_entries ORDER BY title ASC")
    fun getAllEntries(): Flow<List<PasswordEntry>>

    @Query("SELECT * FROM password_entries WHERE id = :id")
    suspend fun getEntryById(id: String): PasswordEntry?

    @Query("""
        SELECT * FROM password_entries 
        WHERE title LIKE '%' || :query || '%' 
           OR providerId LIKE '%' || :query || '%'
        ORDER BY title ASC
    """)
    fun searchEntries(query: String): Flow<List<PasswordEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: PasswordEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<PasswordEntry>)

    @Update
    suspend fun updateEntry(entry: PasswordEntry)

    @Delete
    suspend fun deleteEntry(entry: PasswordEntry)

    @Query("DELETE FROM password_entries WHERE id = :id")
    suspend fun deleteEntryById(id: String)

    @Query("SELECT COUNT(*) FROM password_entries")
    suspend fun getCount(): Int

    @Query("DELETE FROM password_entries")
    suspend fun deleteAll()
}
