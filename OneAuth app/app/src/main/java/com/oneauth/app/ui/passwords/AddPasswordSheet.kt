package com.oneauth.app.ui.passwords

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.oneauth.app.data.model.PasswordEntryUi
import com.oneauth.app.data.model.Provider
import com.oneauth.app.data.model.ProviderData
import com.oneauth.app.ui.components.PasswordStrengthBar
import com.oneauth.app.ui.components.ProviderPicker
import com.oneauth.app.ui.components.PremiumTextField
import com.oneauth.app.ui.components.ProviderAvatar
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.Search

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPasswordSheet(
    initialEntry: PasswordEntryUi? = null,
    onSave: (String, String, String, String, String?, String?, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedProvider by remember { mutableStateOf<Provider?>(ProviderData.all.find { it.id == initialEntry?.providerId }) }
    var title by remember { mutableStateOf(initialEntry?.title ?: "") }
    var username by remember { mutableStateOf(initialEntry?.username ?: "") }
    var password by remember { mutableStateOf(initialEntry?.password ?: "") }
    var passwordVisible by remember { mutableStateOf(false) }

    var titleError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(if (initialEntry == null) "Add Password" else "Edit Password", style = MaterialTheme.typography.titleLarge)

            // Horizontal Provider list
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(ProviderData.all) { provider ->
                    val isSelected = selectedProvider?.id == provider.id
                    Card(
                        onClick = { 
                            selectedProvider = provider 
                            if (title.isBlank() || ProviderData.all.any { it.displayName == title }) {
                                title = provider.displayName
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProviderAvatar(providerName = provider.displayName, size = 32.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            PremiumTextField(
                value = title,
                onValueChange = { title = it; titleError = false },
                label = { Text("Title *") },
                isError = titleError,
                supportingText = if (titleError) {{ Text("Title is required") }} else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Next)
            )

            PremiumTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Email / Username") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = androidx.compose.ui.text.input.ImeAction.Next),
                singleLine = true
            )

            Column {
                PremiumTextField(
                    value = password,
                    onValueChange = { password = it; passwordError = false },
                    label = { Text("Password *") },
                    isError = passwordError,
                    supportingText = if (passwordError) {{ Text("Password is required") }} else null,
                    visualTransformation = if (passwordVisible) VisualTransformation.None
                                          else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = androidx.compose.ui.text.input.ImeAction.Next),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    singleLine = true
                )
                if (password.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    PasswordStrengthBar(password = password, modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onDismiss, 
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = CircleShape
                ) {
                    Text("Cancel", style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                }
                Button(
                    onClick = {
                        titleError = title.isBlank()
                        passwordError = password.isBlank()
                        if (!titleError && !passwordError) {
                            onSave(
                                title,
                                selectedProvider?.id ?: "other",
                                username,
                                password,
                                null,
                                null,
                                emptyList()
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = CircleShape
                ) {
                    Text("Save Password", style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
