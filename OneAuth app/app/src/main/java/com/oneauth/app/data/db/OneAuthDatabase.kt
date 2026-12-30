package com.oneauth.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.oneauth.app.data.model.PasswordEntry
import com.oneauth.app.data.model.TotpAccount

@Database(
    entities = [TotpAccount::class, PasswordEntry::class],
    version = 1,
    exportSchema = false
)
abstract class OneAuthDatabase : RoomDatabase() {
    abstract fun totpAccountDao(): TotpAccountDao
    abstract fun passwordEntryDao(): PasswordEntryDao
}
