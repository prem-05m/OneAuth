package com.oneauth.app.domain.usecase.totp

import com.oneauth.app.data.repository.TotpRepository
import javax.inject.Inject

class DeleteTotpAccountUseCase @Inject constructor(
    private val repository: TotpRepository
) {
    suspend operator fun invoke(id: String) = repository.deleteAccount(id)
}
