package com.oneauth.app.domain.usecase.password

import com.oneauth.app.data.model.PasswordEntryUi
import com.oneauth.app.data.repository.PasswordRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetPasswordEntriesUseCase @Inject constructor(
    private val repository: PasswordRepository
) {
    operator fun invoke(): Flow<List<PasswordEntryUi>> = repository.entries
    fun search(query: String): Flow<List<PasswordEntryUi>> = repository.searchEntries(query)
}
