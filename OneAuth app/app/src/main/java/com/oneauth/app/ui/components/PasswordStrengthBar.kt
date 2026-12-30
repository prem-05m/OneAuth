package com.oneauth.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.oneauth.app.ui.theme.DangerRed
import com.oneauth.app.ui.theme.SuccessGreen
import com.oneauth.app.ui.theme.TimerAmber
import com.oneauth.app.ui.theme.WarningAmber

enum class PasswordStrength(val label: String, val score: Int) {
    EMPTY("", 0),
    WEAK("Weak", 1),
    FAIR("Fair", 2),
    STRONG("Strong", 3),
    VERY_STRONG("Very Strong", 4)
}

fun evaluatePasswordStrength(password: String): PasswordStrength {
    if (password.isEmpty()) return PasswordStrength.EMPTY

    var score = 0
    if (password.length >= 8) score++
    if (password.length >= 12) score++
    if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { "!@#\$%^&*()_+-=[]{}|;':\",./<>?".contains(it) }) score++

    // Penalize common patterns
    val commonPatterns = listOf("password", "123456", "qwerty", "abc123", "letmein")
    if (commonPatterns.any { password.lowercase().contains(it) }) score = maxOf(0, score - 2)

    return when (score) {
        0, 1 -> PasswordStrength.WEAK
        2 -> PasswordStrength.FAIR
        3 -> PasswordStrength.STRONG
        else -> PasswordStrength.VERY_STRONG
    }
}

@Composable
fun PasswordStrengthBar(
    password: String,
    modifier: Modifier = Modifier
) {
    val strength = evaluatePasswordStrength(password)
    if (strength == PasswordStrength.EMPTY) return

    val strengthColor by animateColorAsState(
        targetValue = when (strength) {
            PasswordStrength.WEAK -> DangerRed
            PasswordStrength.FAIR -> WarningAmber
            PasswordStrength.STRONG -> TimerAmber
            PasswordStrength.VERY_STRONG -> SuccessGreen
            else -> Color.Transparent
        },
        animationSpec = tween(300),
        label = "strength_color"
    )

    val fillFraction = strength.score / 4f

    Column(modifier = modifier) {
        // Segmented bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            repeat(4) { index ->
                val filled = index < strength.score
                val segmentColor by animateColorAsState(
                    targetValue = if (filled) strengthColor else MaterialTheme.colorScheme.surfaceVariant,
                    animationSpec = tween(300),
                    label = "segment_color_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(segmentColor)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = strength.label,
            style = MaterialTheme.typography.labelSmall,
            color = strengthColor
        )
    }
}
