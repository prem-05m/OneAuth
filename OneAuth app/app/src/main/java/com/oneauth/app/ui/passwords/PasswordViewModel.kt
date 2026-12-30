package com.oneauth.app.ui.passwords

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oneauth.app.data.model.PasswordEntryUi
import com.oneauth.app.domain.usecase.password.AddPasswordEntryUseCase
import com.oneauth.app.domain.usecase.password.DeletePasswordEntryUseCase
import com.oneauth.app.domain.usecase.password.GetPasswordEntriesUseCase
import com.oneauth.app.domain.usecase.password.UpdatePasswordEntryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PasswordUiState(
    val entries: List<PasswordEntryUi> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val snackbarMessage: String? = null
)

@HiltViewModel
class PasswordViewModel @Inject constructor(
    private val getEntries: GetPasswordEntriesUseCase,
    private val addEntry: AddPasswordEntryUseCase,
    private val deleteEntry: DeletePasswordEntryUseCase,
    private val updateEntry: UpdatePasswordEntryUseCase
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _uiState = MutableStateFlow(PasswordUiState())
    val uiState: StateFlow<PasswordUiState> = _uiState.asStateFlow()

    init {
        observeEntries()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeEntries() {
        viewModelScope.launch {
            _searchQuery
                .debounce(300)
                .flatMapLatest { query ->
                    if (query.isBlank()) getEntries() else getEntries.search(query)
                }
                .collect { entries ->
                    _uiState.update { it.copy(entries = entries, isLoading = false) }
                }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun addPasswordEntry(
        title: String,
        providerId: String,
        username: String,
        password: String,
        notes: String? = null,
        websiteUrl: String? = null,
        tags: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            try {
                addEntry(
                    title = title,
                    providerId = providerId,
                    username = username,
                    password = password,
                    notes = notes,
                    websiteUrl = websiteUrl,
                    tags = tags
                )
                showSnackbar("Password saved")
            } catch (e: Exception) {
                showSnackbar("Failed to save password: ${e.message}")
            }
        }
    }

    fun updatePasswordEntry(
        id: String,
        title: String,
        providerId: String,
        username: String,
        password: String,
        notes: String? = null,
        websiteUrl: String? = null,
        tags: List<String> = emptyList(),
        createdAt: Long
    ) {
        viewModelScope.launch {
            try {
                updateEntry(
                    id = id,
                    title = title,
                    providerId = providerId,
                    username = username,
                    password = password,
                    notes = notes,
                    websiteUrl = websiteUrl,
                    tags = tags,
                    createdAt = createdAt
                )
                showSnackbar("Password updated")
            } catch (e: Exception) {
                showSnackbar("Failed to update password: ${e.message}")
            }
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            try {
                deleteEntry.invoke(id)
                showSnackbar("Entry deleted")
            } catch (e: Exception) {
                showSnackbar("Failed to delete entry")
            }
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
