package com.oneauth.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import com.oneauth.app.ui.components.PremiumTextField
import com.oneauth.app.data.model.ProviderData
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTotpSheet(
    onScanQr: () -> Unit,
    onManualEntry: (String, String, String, String, Int, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var showManual by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = showManual),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        if (showManual) {
            ManualEntryContent(
                onAdd = onManualEntry,
                onBack = { showManual = false },
                onDismiss = onDismiss
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Add Authenticator",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Choose how to add your account",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Scan QR
                    Card(
                        onClick = onScanQr,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text("Scan QR Code", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                Text("Point camera at the QR code", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    // Manual entry
                    Card(
                        onClick = { showManual = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text("Enter Manually", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                Text("Type the secret key manually", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ManualEntryContent(
    onAdd: (String, String, String, String, Int, Long) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    var providerName by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var algorithm by remember { mutableStateOf("SHA1") }
    var digits by remember { mutableStateOf(6) }
    var period by remember { mutableStateOf(30L) }

    var providerError by remember { mutableStateOf(false) }
    var accountError by remember { mutableStateOf(false) }
    var secretError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Enter Account Details", style = MaterialTheme.typography.titleLarge)

        PremiumTextField(
            value = providerName,
            onValueChange = { providerName = it; providerError = false },
            label = { Text("Provider (e.g. GitHub)") },
            isError = providerError,
            supportingText = if (providerError) {{ Text("Provider name is required") }} else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Next)
        )

        PremiumTextField(
            value = accountName,
            onValueChange = { 
                accountName = it
                accountError = false
                if (providerName.isBlank()) {
                    val match = ProviderData.all.find { provider -> 
                        it.contains(provider.displayName, ignoreCase = true)
                    }
                    if (match != null) {
                        providerName = match.displayName
                        providerError = false
                    }
                }
            },
            label = { Text("Account / Email") },
            isError = accountError,
            supportingText = if (accountError) {{ Text("Account name is required") }} else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = androidx.compose.ui.text.input.ImeAction.Next),
            singleLine = true
        )

        PremiumTextField(
            value = secret,
            onValueChange = { secret = it.uppercase().replace(" ", ""); secretError = false },
            label = { Text("Secret Key") },
            isError = secretError,
            supportingText = if (secretError) {{ Text("Secret key is required") }} else null,
            visualTransformation = if (secretVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { secretVisible = !secretVisible }) {
                    Icon(
                        imageVector = if (secretVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (secretVisible) "Hide secret" else "Show secret"
                    )
                }
            },
            singleLine = true
        )

        // Advanced options
        TextButton(onClick = { showAdvanced = !showAdvanced }) {
            Text(if (showAdvanced) "Hide advanced options" else "Advanced options")
        }

        if (showAdvanced) {
            // Algorithm
            Text("Algorithm", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("SHA1", "SHA256", "SHA512").forEach { alg ->
                    FilterChip(
                        selected = algorithm == alg,
                        onClick = { algorithm = alg },
                        label = { Text(alg) }
                    )
                }
            }

            // Digits
            Text("Digits", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(6, 8).forEach { d ->
                    FilterChip(
                        selected = digits == d,
                        onClick = { digits = d },
                        label = { Text("$d digits") }
                    )
                }
            }

            // Period
            Text("Period", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30L, 60L).forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text("${p}s") }
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledTonalButton(
                onClick = onBack, 
                modifier = Modifier.weight(1f).height(56.dp),
                shape = androidx.compose.foundation.shape.CircleShape
            ) {
                Text("Back", style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            }
            Button(
                onClick = {
                    providerError = providerName.isBlank()
                    accountError = accountName.isBlank()
                    secretError = secret.isBlank()
                    if (!providerError && !accountError && !secretError) {
                        onAdd(providerName, accountName, secret, algorithm, digits, period)
                    }
                },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = androidx.compose.foundation.shape.CircleShape
            ) {
                Text("Add Account", style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
