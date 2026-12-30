package com.oneauth.app.domain.usecase.totp

import com.oneauth.app.data.repository.TotpRepository
import javax.inject.Inject

class AddTotpAccountUseCase @Inject constructor(
    private val repository: TotpRepository
) {
    suspend operator fun invoke(
        providerName: String,
        accountName: String,
        secret: String,
        algorithm: String = "SHA1",
        digits: Int = 6,
        period: Long = 30L,
        providerIconResId: Int? = null,
        isShared: Boolean = false
    ) = repository.addAccount(
        providerName = providerName,
        accountName = accountName,
        secret = secret,
        algorithm = algorithm,
        digits = digits,
        period = period,
        providerIconResId = providerIconResId,
        isShared = isShared
    )
}
