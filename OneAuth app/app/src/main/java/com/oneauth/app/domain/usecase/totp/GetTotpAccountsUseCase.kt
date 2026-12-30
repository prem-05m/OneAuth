package com.oneauth.app.domain.usecase.totp

import com.oneauth.app.data.model.TotpAccountUi
import com.oneauth.app.data.repository.TotpRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetTotpAccountsUseCase @Inject constructor(
    private val repository: TotpRepository
) {
    operator fun invoke(): Flow<List<TotpAccountUi>> = repository.accounts
}
