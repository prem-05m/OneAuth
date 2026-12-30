package com.oneauth.app.di

import android.content.Context
import androidx.room.Room
import com.oneauth.app.data.db.OneAuthDatabase
import com.oneauth.app.data.db.PasswordEntryDao
import com.oneauth.app.data.db.TotpAccountDao
import com.oneauth.app.data.security.CryptoManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        cryptoManager: CryptoManager
    ): OneAuthDatabase {
        // Generate a deterministic passphrase from KeyStore-backed key
        val passphraseBytes = try {
            val key = cryptoManager.generateOrGetKey()
            val encoded = key.encoded ?: "oneauth_fallback_passphrase".toByteArray()
            encoded
        } catch (e: Exception) {
            "oneauth_fallback_passphrase".toByteArray()
        }

        val passphrase = SQLiteDatabase.getBytes(passphraseBytes.toString(Charsets.UTF_8).toCharArray())
        val factory = SupportFactory(passphrase)

        return Room.databaseBuilder(
            context,
            OneAuthDatabase::class.java,
            "oneauth.db"
        )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideTotpAccountDao(database: OneAuthDatabase): TotpAccountDao =
        database.totpAccountDao()

    @Provides
    fun providePasswordEntryDao(database: OneAuthDatabase): PasswordEntryDao =
        database.passwordEntryDao()
}
