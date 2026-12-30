package com.oneauth.app.data.model

import androidx.compose.ui.graphics.Color

enum class ProviderCategory {
    DEV_TOOLS, SOCIAL, PRODUCTIVITY, FINANCE, CLOUD,
    ENTERTAINMENT, GAMING, ECOMMERCE, TRAVEL, OTHER
}

data class Provider(
    val id: String,
    val displayName: String,
    val websiteUrl: String,
    val iconResId: Int? = null,
    val brandColor: Color = Color(0xFF6750A4),
    val category: ProviderCategory = ProviderCategory.OTHER
)
