package com.oneauth.app.ui.sync

import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oneauth.app.data.db.OneAuthDatabase
import com.oneauth.app.data.model.BackupPayload
import com.oneauth.app.data.model.toBackup
import com.oneauth.app.data.model.toEntity
import com.oneauth.app.data.security.CryptoManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import androidx.room.withTransaction

data class SyncState(
    val isScanning: Boolean = true,
    val isConnected: Boolean = false,
    val isProcessing: Boolean = false,
    val targetIp: String = "",
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    private val database: OneAuthDatabase,
    private val cryptoManager: CryptoManager
) : ViewModel() {

    private val _state = MutableStateFlow(SyncState())
    val state = _state.asStateFlow()

    private var targetPort = 0
    private var sharedSecret: ByteArray = ByteArray(0)

    fun onQrCodeScanned(qrContent: String) {
        android.util.Log.d("SyncPC", "QR Code Scanned: $qrContent")
        try {
            val jsonString = if (qrContent.startsWith("oneauth://sync/")) {
                qrContent.removePrefix("oneauth://sync/")
            } else {
                qrContent
            }
            
            val json = org.json.JSONObject(jsonString)
            val ip = json.getString("ip")
            val port = json.getInt("port")
            val secretBase64 = json.getString("secret")

            targetPort = port
            sharedSecret = Base64.decode(secretBase64, Base64.DEFAULT)
            android.util.Log.d("SyncPC", "Parsed QR: IP=$ip, Port=$port, Secret Length=${sharedSecret.size}")

            _state.update {
                it.copy(
                    isScanning = false,
                    isConnected = true,
                    targetIp = ip
                )
            }
            
            // Automatically initiate the sync flow upon successful scan
            sendToPc("all")
        } catch (e: Exception) {
            android.util.Log.e("SyncPC", "Failed to parse QR code", e)
            _state.update { it.copy(error = "Invalid QR code format") }
        }
    }

    fun resetScanner() {
        _state.update { SyncState() }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    fun dismissSuccess() {
        _state.update { it.copy(successMessage = null) }
    }

    fun sendToPc(type: String) { // "all", "pass", "auth"
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                withContext(Dispatchers.IO) {
                    val totpDao = database.totpAccountDao()
                    val passDao = database.passwordEntryDao()

                    val totpList = if (type == "all" || type == "auth") totpDao.getAllAccounts().first().map { it.toBackup(cryptoManager) } else emptyList()
                    val passList = if (type == "all" || type == "pass") passDao.getAllEntries().first().map { it.toBackup(cryptoManager) } else emptyList()

                    android.util.Log.d("SyncPC", "Sending to PC (type=$type). TOTP count=${totpList.size}, Pass count=${passList.size}")

                    val payload = BackupPayload(
                        version = 1,
                        totpAccounts = totpList,
                        passwordEntries = passList
                    )

                    val jsonString = Json.encodeToString(BackupPayload.serializer(), payload)
                    val jsonBytes = jsonString.toByteArray(Charsets.UTF_8)
                    
                    val encryptedBytes = cryptoManager.encryptWithSharedKey(jsonBytes, sharedSecret)
                    val encryptedBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
                    
                    android.util.Log.d("SyncPC", "Encrypted payload size: ${encryptedBytes.size} bytes")

                    val url = URL("http://${_state.value.targetIp}:$targetPort/sync/")
                    android.util.Log.d("SyncPC", "Connecting to $url")
                    
                    val connection = url.openConnection() as HttpURLConnection
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.connectTimeout = 5000
                    connection.readTimeout = 120000 // 2 minutes to allow PC user to Accept/Decline
                    connection.setRequestProperty("Content-Type", "text/plain")

                    connection.outputStream.use { os ->
                        os.write(encryptedBase64.toByteArray(Charsets.UTF_8))
                    }

                    val responseCode = connection.responseCode
                    android.util.Log.d("SyncPC", "Response code: $responseCode")
                    
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        _state.update { it.copy(isProcessing = false, successMessage = "Data successfully sent to PC") }
                    } else if (responseCode == HttpURLConnection.HTTP_FORBIDDEN || responseCode == HttpURLConnection.HTTP_BAD_REQUEST) {
                        _state.update { it.copy(isProcessing = false, error = "Transfer declined by PC.") }
                    } else {
                        _state.update { it.copy(isProcessing = false, error = "Failed to sync. Server returned $responseCode") }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("SyncPC", "Error during sendToPc", e)
                _state.update { it.copy(isProcessing = false, error = "Connection error: ${e.message}") }
            }
        }
    }

    fun receiveFromPc(type: String) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, error = null) }
            try {
                withContext(Dispatchers.IO) {
                    val url = URL("http://${_state.value.targetIp}:$targetPort/sync/?type=$type")
                    val connection = url.openConnection() as HttpURLConnection
                    connection.requestMethod = "GET"
                    connection.setRequestProperty("Authorization", "Bearer ${Base64.encodeToString(sharedSecret, Base64.NO_WRAP)}")
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000

                    if (connection.responseCode == 200) {
                        val responseText = connection.inputStream.bufferedReader().readText()
                        val encryptedBytes = Base64.decode(responseText, Base64.DEFAULT)
                        
                        val decryptedBytes = cryptoManager.decryptWithSharedKey(encryptedBytes, sharedSecret)
                        val jsonString = String(decryptedBytes, Charsets.UTF_8)

                        val payload = Json.decodeFromString<BackupPayload>(jsonString)

                        val totpDao = database.totpAccountDao()
                        val passDao = database.passwordEntryDao()

                        database.withTransaction {
                            totpDao.insertAccounts(payload.totpAccounts.map { it.toEntity(cryptoManager) })
                            passDao.insertEntries(payload.passwordEntries.map { it.toEntity(cryptoManager) })
                        }

                        _state.update { it.copy(isProcessing = false, successMessage = "Data successfully received from PC!") }
                    } else {
                        _state.update { it.copy(isProcessing = false, error = "PC returned error code: ${connection.responseCode}") }
                    }
                    connection.disconnect()
                }
            } catch (e: Exception) {
                _state.update { it.copy(isProcessing = false, error = "Connection failed: ${e.message}") }
            }
        }
    }
}

