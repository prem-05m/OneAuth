package com.oneauth.app.data.db

import androidx.room.*
import com.oneauth.app.data.model.TotpAccount
import kotlinx.coroutines.flow.Flow

@Dao
interface TotpAccountDao {

    @Query("SELECT * FROM totp_accounts ORDER BY sortOrder ASC, createdAt ASC")
    fun getAllAccounts(): Flow<List<TotpAccount>>

    @Query("SELECT * FROM totp_accounts WHERE id = :id")
    suspend fun getAccountById(id: String): TotpAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: TotpAccount)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<TotpAccount>)

    @Update
    suspend fun updateAccount(account: TotpAccount)

    @Delete
    suspend fun deleteAccount(account: TotpAccount)

    @Query("DELETE FROM totp_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)

    @Query("UPDATE totp_accounts SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: String, order: Int)

    @Query("SELECT COUNT(*) FROM totp_accounts")
    suspend fun getCount(): Int

    @Query("DELETE FROM totp_accounts")
    suspend fun deleteAll()
}
