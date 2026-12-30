package com.oneauth.app.domain.usecase.totp

import com.oneauth.app.data.security.TotpEngine
import javax.inject.Inject

class GenerateTotpCodeUseCase @Inject constructor() {
    operator fun invoke(
        secret: String,
        algorithm: String = "SHA1",
        digits: Int = 6,
        period: Long = 30L
    ): String = TotpEngine.generateTotp(secret, period, digits, algorithm)

    fun getSecondsRemaining(period: Long = 30L): Int =
        TotpEngine.getSecondsRemaining(period)

    fun getTimerProgress(period: Long = 30L): Float =
        TotpEngine.getTimerProgress(period)
}
