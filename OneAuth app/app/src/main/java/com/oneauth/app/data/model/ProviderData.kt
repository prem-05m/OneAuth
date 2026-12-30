package com.oneauth.app.data.model

import androidx.compose.ui.graphics.Color

/**
 * All 50 bundled providers + "Other".
 * Icons use brand colors as background; actual SVG drawables named ic_provider_<id>.xml
 */
object ProviderData {

    val all: List<Provider> = listOf(
        // DEV_TOOLS
        Provider("github", "GitHub", "https://github.com", brandColor = Color(0xFF24292E), category = ProviderCategory.DEV_TOOLS),
        Provider("gitlab", "GitLab", "https://gitlab.com", brandColor = Color(0xFFFC6D26), category = ProviderCategory.DEV_TOOLS),
        Provider("bitbucket", "Bitbucket", "https://bitbucket.org", brandColor = Color(0xFF0052CC), category = ProviderCategory.DEV_TOOLS),
        Provider("vercel", "Vercel", "https://vercel.com", brandColor = Color(0xFF000000), category = ProviderCategory.DEV_TOOLS),
        Provider("netlify", "Netlify", "https://netlify.com", brandColor = Color(0xFF00C7B7), category = ProviderCategory.DEV_TOOLS),
        Provider("render", "Render", "https://render.com", brandColor = Color(0xFF46E3B7), category = ProviderCategory.DEV_TOOLS),
        Provider("heroku", "Heroku", "https://heroku.com", brandColor = Color(0xFF430098), category = ProviderCategory.DEV_TOOLS),
        Provider("digitalocean", "DigitalOcean", "https://digitalocean.com", brandColor = Color(0xFF0080FF), category = ProviderCategory.CLOUD),
        Provider("cloudflare", "Cloudflare", "https://cloudflare.com", brandColor = Color(0xFFF38020), category = ProviderCategory.CLOUD),
        Provider("firebase", "Firebase", "https://firebase.google.com", brandColor = Color(0xFFFF9800), category = ProviderCategory.CLOUD),
        Provider("mongodbatlas", "MongoDB Atlas", "https://cloud.mongodb.com", brandColor = Color(0xFF4DB33D), category = ProviderCategory.CLOUD),
        Provider("supabase", "Supabase", "https://supabase.com", brandColor = Color(0xFF3ECF8E), category = ProviderCategory.CLOUD),

        // Social
        Provider("google", "Google", "https://accounts.google.com", brandColor = Color(0xFFEEEEEE), category = ProviderCategory.SOCIAL),
        Provider("facebook", "Facebook", "https://facebook.com", brandColor = Color(0xFF1877F2), category = ProviderCategory.SOCIAL),
        Provider("instagram", "Instagram", "https://instagram.com", brandColor = Color(0xFFE1306C), category = ProviderCategory.SOCIAL),
        Provider("twitter", "X (Twitter)", "https://x.com", brandColor = Color(0xFF000000), category = ProviderCategory.SOCIAL),
        Provider("linkedin", "LinkedIn", "https://linkedin.com", brandColor = Color(0xFF0A66C2), category = ProviderCategory.SOCIAL),
        Provider("reddit", "Reddit", "https://reddit.com", brandColor = Color(0xFFFF4500), category = ProviderCategory.SOCIAL),
        Provider("pinterest", "Pinterest", "https://pinterest.com", brandColor = Color(0xFFE60023), category = ProviderCategory.SOCIAL),
        Provider("tiktok", "TikTok", "https://tiktok.com", brandColor = Color(0xFF010101), category = ProviderCategory.SOCIAL),
        Provider("youtube", "YouTube", "https://youtube.com", brandColor = Color(0xFFFF0000), category = ProviderCategory.SOCIAL),
        Provider("twitch", "Twitch", "https://twitch.tv", brandColor = Color(0xFF9146FF), category = ProviderCategory.ENTERTAINMENT),
        Provider("quora", "Quora", "https://quora.com", brandColor = Color(0xFFB92B27), category = ProviderCategory.SOCIAL),
        Provider("medium", "Medium", "https://medium.com", brandColor = Color(0xFF000000), category = ProviderCategory.SOCIAL),

        // Productivity / Work
        Provider("microsoft", "Microsoft", "https://microsoft.com", brandColor = Color(0xFF00A4EF), category = ProviderCategory.PRODUCTIVITY),
        Provider("notion", "Notion", "https://notion.so", brandColor = Color(0xFF000000), category = ProviderCategory.PRODUCTIVITY),
        Provider("slack", "Slack", "https://slack.com", brandColor = Color(0xFF4A154B), category = ProviderCategory.PRODUCTIVITY),
        Provider("discord", "Discord", "https://discord.com", brandColor = Color(0xFF5865F2), category = ProviderCategory.SOCIAL),
        Provider("zoom", "Zoom", "https://zoom.us", brandColor = Color(0xFF2D8CFF), category = ProviderCategory.PRODUCTIVITY),
        Provider("trello", "Trello", "https://trello.com", brandColor = Color(0xFF0052CC), category = ProviderCategory.PRODUCTIVITY),
        Provider("asana", "Asana", "https://asana.com", brandColor = Color(0xFFFC636B), category = ProviderCategory.PRODUCTIVITY),
        Provider("clickup", "ClickUp", "https://clickup.com", brandColor = Color(0xFF7B68EE), category = ProviderCategory.PRODUCTIVITY),
        Provider("figma", "Figma", "https://figma.com", brandColor = Color(0xFFF24E1E), category = ProviderCategory.PRODUCTIVITY),
        Provider("canva", "Canva", "https://canva.com", brandColor = Color(0xFF00C4CC), category = ProviderCategory.PRODUCTIVITY),
        Provider("adobe", "Adobe", "https://adobe.com", brandColor = Color(0xFFFF0000), category = ProviderCategory.PRODUCTIVITY),
        Provider("dropbox", "Dropbox", "https://dropbox.com", brandColor = Color(0xFF0061FF), category = ProviderCategory.PRODUCTIVITY),
        Provider("box", "Box", "https://box.com", brandColor = Color(0xFF0061D5), category = ProviderCategory.PRODUCTIVITY),
        Provider("openai", "OpenAI", "https://openai.com", brandColor = Color(0xFF10A37F), category = ProviderCategory.PRODUCTIVITY),

        // Finance
        Provider("paypal", "PayPal", "https://paypal.com", brandColor = Color(0xFF003087), category = ProviderCategory.FINANCE),
        Provider("stripe", "Stripe", "https://stripe.com", brandColor = Color(0xFF635BFF), category = ProviderCategory.FINANCE),
        Provider("amazon", "Amazon", "https://amazon.com", brandColor = Color(0xFFFF9900), category = ProviderCategory.ECOMMERCE),
        Provider("ebay", "eBay", "https://ebay.com", brandColor = Color(0xFF86B817), category = ProviderCategory.ECOMMERCE),

        // Entertainment / Gaming
        Provider("spotify", "Spotify", "https://spotify.com", brandColor = Color(0xFF1DB954), category = ProviderCategory.ENTERTAINMENT),
        Provider("netflix", "Netflix", "https://netflix.com", brandColor = Color(0xFFE50914), category = ProviderCategory.ENTERTAINMENT),
        Provider("steam", "Steam", "https://store.steampowered.com", brandColor = Color(0xFF1B2838), category = ProviderCategory.GAMING),
        Provider("epicgames", "Epic Games", "https://epicgames.com", brandColor = Color(0xFF313131), category = ProviderCategory.GAMING),
        Provider("roblox", "Roblox", "https://roblox.com", brandColor = Color(0xFFE30B00), category = ProviderCategory.GAMING),

        // Travel
        Provider("airbnb", "Airbnb", "https://airbnb.com", brandColor = Color(0xFFFF5A5F), category = ProviderCategory.TRAVEL),
        Provider("booking", "Booking.com", "https://booking.com", brandColor = Color(0xFF003580), category = ProviderCategory.TRAVEL),
        Provider("uber", "Uber", "https://uber.com", brandColor = Color(0xFF000000), category = ProviderCategory.TRAVEL),

        // Other (always last)
        Provider("other", "Other", "", brandColor = Color(0xFF6750A4), category = ProviderCategory.OTHER),
    )

    fun findById(id: String): Provider? = all.find { it.id == id }

    fun getInitials(name: String): String {
        val words = name.trim().split(" ")
        return when {
            words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
            words.size == 1 && words[0].isNotEmpty() -> words[0].take(2).uppercase()
            else -> "?"
        }
    }

    /**
     * Deterministic color derived from provider name hash — used as initials avatar background.
     */
    fun avatarColor(name: String): Color {
        val hash = name.fold(0) { acc, c -> 31 * acc + c.code }
        val hue = (hash.and(0x7FFFFFFF) % 360).toFloat()
        return Color.hsl(hue, 0.55f, 0.40f)
    }

    /**
     * Gets the brand color if it's not black/white, otherwise fallback to avatarColor.
     */
    fun getBackgroundColor(name: String): Color {
        val provider = all.find { it.displayName.equals(name, ignoreCase = true) }
        if (provider != null) {
            val r = (provider.brandColor.red * 255).toInt()
            val g = (provider.brandColor.green * 255).toInt()
            val b = (provider.brandColor.blue * 255).toInt()
            if (!((r < 50 && g < 50 && b < 50) || (r > 200 && g > 200 && b > 200))) {
                return provider.brandColor
            }
        }
        return avatarColor(name)
    }
}
