package com.oneauth.app.domain.usecase.password

import com.oneauth.app.data.repository.PasswordRepository
import javax.inject.Inject

class AddPasswordEntryUseCase @Inject constructor(
    private val repository: PasswordRepository
) {
    suspend operator fun invoke(
        title: String,
        providerId: String,
        username: String,
        password: String,
        notes: String? = null,
        websiteUrl: String? = null,
        tags: List<String> = emptyList()
    ) = repository.addEntry(
        title = title,
        providerId = providerId,
        username = username,
        password = password,
        notes = notes,
        websiteUrl = websiteUrl,
        tags = tags
    )
}
