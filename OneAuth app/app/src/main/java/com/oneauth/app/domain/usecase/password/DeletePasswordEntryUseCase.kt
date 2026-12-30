package com.oneauth.app.domain.usecase.password

import com.oneauth.app.data.repository.PasswordRepository
import javax.inject.Inject

class DeletePasswordEntryUseCase @Inject constructor(
    private val repository: PasswordRepository
) {
    suspend operator fun invoke(id: String) = repository.deleteEntry(id)
}
