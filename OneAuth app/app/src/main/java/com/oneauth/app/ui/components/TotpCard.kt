package com.oneauth.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneauth.app.data.model.ProviderData
import com.oneauth.app.data.model.TotpAccountUi

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TotpCard(
    account: TotpAccountUi,
    currentCode: String,
    secondsRemaining: Int,
    onCardClick: () -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
    isTop: Boolean = false,
    isBottom: Boolean = false
) {
    var isCodeVisible by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val codeForAccessibility = currentCode.chunked(1).joinToString(" ")

    LaunchedEffect(isCodeVisible) {
        if (isCodeVisible) {
            kotlinx.coroutines.delay(15000)
            isCodeVisible = false
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    if (!isCodeVisible) {
                        isCodeVisible = true
                    } else {
                        onCopy(currentCode)
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCardClick()
                }
            )
            .semantics {
                contentDescription = "Account ${account.providerName} ${account.accountName}. Code: $codeForAccessibility"
            },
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Provider avatar
            ProviderAvatar(
                providerName = account.providerName,
                size = 40.dp
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.providerName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
                    maxLines = 1
                )
                Text(
                    text = account.accountName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                Spacer(Modifier.height(10.dp))

                // Code display with animated refresh
                Box() {
                    AnimatedContent(
                        targetState = if (isCodeVisible) currentCode.chunked(3).joinToString(" ") else "••• •••",
                        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                        label = "CodeVisibilityAnimation"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 8.sp,
                                fontSize = 32.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Timer arc
            TimerArc(
                secondsRemaining = secondsRemaining,
                period = account.period,
                size = 28.dp,
                strokeWidth = 3.dp,
                showText = false
            )
        }
    }
}

@Composable
fun ProviderAvatar(
    providerName: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val bgColor = ProviderData.getBackgroundColor(providerName)
    val initials = ProviderData.getInitials(providerName)
    val providerId = ProviderData.all.find { it.displayName.equals(providerName, ignoreCase = true) }?.id
    
    val context = androidx.compose.ui.platform.LocalContext.current
    val resourceId = remember(providerId) {
        if (providerId != null) {
            context.resources.getIdentifier("ic_provider_$providerId", "drawable", context.packageName)
        } else 0
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (resourceId != 0) {
            androidx.compose.material3.Icon(
                painter = androidx.compose.ui.res.painterResource(id = resourceId),
                contentDescription = providerName,
                modifier = Modifier.size(size * 0.55f),
                tint = Color.White
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = (size.value * 0.35f).sp
                )
            )
        }
    }
}
