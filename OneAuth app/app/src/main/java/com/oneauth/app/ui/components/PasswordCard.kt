package com.oneauth.app.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneauth.app.data.model.PasswordEntryUi
import com.oneauth.app.data.model.ProviderData

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PasswordCard(
    entry: PasswordEntryUi,
    onCopyPassword: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    isTop: Boolean = false,
    isBottom: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    var isPasswordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isPasswordVisible) {
        if (isPasswordVisible) {
            kotlinx.coroutines.delay(10000)
            isPasswordVisible = false
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    if (!isPasswordVisible) {
                        isPasswordVisible = true
                    } else {
                        onCopyPassword()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            ),
        shape = when {
            isTop && isBottom -> RoundedCornerShape(24.dp)
            isTop -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
            isBottom -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
            else -> RoundedCornerShape(4.dp)
        },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Provider avatar
            ProviderAvatar(
                providerName = entry.title,
                size = 40.dp
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
                    maxLines = 1
                )
                if (entry.username.isNotEmpty()) {
                    Text(
                        text = entry.username,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                
                Text(
                    text = if (isPasswordVisible) entry.password else "••••••••",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isPasswordVisible) FontWeight.Normal else FontWeight.Bold,
                        letterSpacing = if (isPasswordVisible) 0.sp else 4.sp,
                        fontSize = 32.sp
                    ),
                    color = Color(0xFF10B981),
                    maxLines = 1
                )

            }
        }
    }
}
