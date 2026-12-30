package com.oneauth.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oneauth.app.data.model.TotpAccountUi
import com.oneauth.app.data.security.TotpEngine
import com.oneauth.app.domain.usecase.totp.AddTotpAccountUseCase
import com.oneauth.app.domain.usecase.totp.DeleteTotpAccountUseCase
import com.oneauth.app.domain.usecase.totp.GenerateTotpCodeUseCase
import com.oneauth.app.domain.usecase.totp.GetTotpAccountsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TotpCardState(
    val account: TotpAccountUi,
    val code: String,
    val secondsRemaining: Int
)

data class AuthUiState(
    val cards: List<TotpCardState> = emptyList(),
    val isLoading: Boolean = true,
    val snackbarMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val getAccounts: GetTotpAccountsUseCase,
    private val addAccount: AddTotpAccountUseCase,
    private val deleteAccount: DeleteTotpAccountUseCase,
    private val generateCode: GenerateTotpCodeUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        observeAccounts()
        startCodeRefreshTicker()
    }

    private fun observeAccounts() {
        viewModelScope.launch {
            getAccounts().collect { accounts ->
                updateCards(accounts)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun startCodeRefreshTicker() {
        viewModelScope.launch {
            while (true) {
                val accounts = _uiState.value.cards.map { it.account }
                if (accounts.isNotEmpty()) {
                    updateCards(accounts)
                }
                delay(1000L)
            }
        }
    }

    private fun updateCards(accounts: List<TotpAccountUi>) {
        val cards = accounts.map { account ->
            TotpCardState(
                account = account,
                code = generateCode(
                    secret = account.secret,
                    algorithm = account.algorithm,
                    digits = account.digits,
                    period = account.period
                ),
                secondsRemaining = generateCode.getSecondsRemaining(account.period)
            )
        }
        _uiState.update { it.copy(cards = cards) }
    }

    fun addTotpAccount(
        providerName: String,
        accountName: String,
        secret: String,
        algorithm: String = "SHA1",
        digits: Int = 6,
        period: Long = 30L
    ) {
        viewModelScope.launch {
            try {
                addAccount(
                    providerName = providerName,
                    accountName = accountName,
                    secret = secret,
                    algorithm = algorithm,
                    digits = digits,
                    period = period
                )
                showSnackbar("Account added successfully")
            } catch (e: Exception) {
                showSnackbar("Failed to add account: ${e.message}")
            }
        }
    }

    fun deleteAccount(id: String) {
        viewModelScope.launch {
            try {
                deleteAccount.invoke(id)
                showSnackbar("Account deleted")
            } catch (e: Exception) {
                showSnackbar("Failed to delete account")
            }
        }
    }

    fun parseQrUri(uri: String): Boolean {
        val params = TotpEngine.parseOtpAuthUri(uri) ?: return false
        var provider = params.providerName

        // Auto-detect provider if missing or generic
        val match = com.oneauth.app.data.model.ProviderData.all.find { 
            provider.contains(it.displayName, ignoreCase = true) || params.accountName.contains(it.displayName, ignoreCase = true) 
        }
        if (match != null) {
            provider = match.displayName
        }

        addTotpAccount(
            providerName = provider,
            accountName = params.accountName,
            secret = params.secret,
            algorithm = params.algorithm,
            digits = params.digits,
            period = params.period
        )
        return true
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
