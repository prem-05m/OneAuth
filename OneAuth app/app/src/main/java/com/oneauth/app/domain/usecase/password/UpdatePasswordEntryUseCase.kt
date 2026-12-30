package com.oneauth.app.domain.usecase.password

import com.oneauth.app.data.model.PasswordEntryUi
import com.oneauth.app.data.repository.PasswordRepository
import javax.inject.Inject

class UpdatePasswordEntryUseCase @Inject constructor(
    private val repository: PasswordRepository
) {
    suspend operator fun invoke(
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
        val entry = PasswordEntryUi(
            id = id,
            title = title,
            providerId = providerId,
            username = username,
            password = password,
            notes = notes,
            websiteUrl = websiteUrl,
            tags = tags,
            createdAt = createdAt,
            updatedAt = System.currentTimeMillis()
        )
        repository.updateEntry(entry)
    }
}
