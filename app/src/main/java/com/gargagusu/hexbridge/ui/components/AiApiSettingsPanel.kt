package com.gargagusu.hexbridge.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.ai.AiConnectionTestState
import com.gargagusu.hexbridge.ai.AiProvider
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import com.gargagusu.hexbridge.viewmodel.AiSettingsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiApiSettingsPanel(
    uiState: AiSettingsUiState,
    onProviderSelected: (AiProvider) -> Unit,
    onModelNameChanged: (String) -> Unit,
    onApiKeyChanged: (String) -> Unit,
    onSave: () -> Unit,
    onTestConnection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var providerMenuExpanded by remember { mutableStateOf(false) }
    var showApiKey by rememberSaveable { mutableStateOf(false) }
    val isTesting = uiState.testState is AiConnectionTestState.Testing

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_api_settings_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (uiState.hasSavedKey) HextechTeal.copy(alpha = 0.55f) else HairlineBorder,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HextechTealContainer,
                        border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.7f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = HextechTeal,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.ai_settings_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.ai_settings_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val badgeColor = if (uiState.hasSavedKey) StatWinHigh else HextechGold
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.hasSavedKey) R.string.ai_settings_status_saved else R.string.ai_settings_status_empty
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        softWrap = false,
                    )
                }
            }

            // 1. Sağlayıcı Seçimi (Select)
            ExposedDropdownMenuBox(
                expanded = providerMenuExpanded,
                onExpandedChange = { providerMenuExpanded = !providerMenuExpanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = uiState.provider.displayName,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.ai_settings_provider_label)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerMenuExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("ai_provider_selector"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = InputSurface,
                        unfocusedContainerColor = InputSurface,
                        focusedBorderColor = HextechTeal,
                        unfocusedBorderColor = HairlineBorder,
                        focusedLabelColor = HextechTeal,
                    ),
                )

                ExposedDropdownMenu(
                    expanded = providerMenuExpanded,
                    onDismissRequest = { providerMenuExpanded = false },
                    containerColor = CardSurfaceElevated,
                ) {
                    AiProvider.entries.forEach { provider ->
                        val isSelected = provider == uiState.provider
                        DropdownMenuItem(
                            modifier = Modifier.testTag("ai_provider_option_${provider.id}"),
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = provider.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) HextechTeal else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = provider.defaultModel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            onClick = {
                                onProviderSelected(provider)
                                providerMenuExpanded = false
                            },
                        )
                    }
                }
            }

            // 2. Model Adı (Input — sağlayıcıya göre otomatik dolar, elle düzenlenebilir)
            OutlinedTextField(
                value = uiState.modelName,
                onValueChange = onModelNameChanged,
                singleLine = true,
                label = { Text(stringResource(R.string.ai_settings_model_label)) },
                placeholder = { Text(uiState.provider.defaultModel) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = HextechTeal,
                        modifier = Modifier.size(20.dp),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_model_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                    focusedBorderColor = HextechTeal,
                    unfocusedBorderColor = HairlineBorder,
                    focusedLabelColor = HextechTeal,
                    cursorColor = HextechTeal,
                ),
            )

            // 3. API Anahtarı (Password Input + Göster/Gizle göz ikonu)
            OutlinedTextField(
                value = uiState.apiKey,
                onValueChange = onApiKeyChanged,
                singleLine = true,
                label = { Text(stringResource(R.string.ai_settings_api_key_label)) },
                placeholder = { Text(stringResource(R.string.ai_settings_api_key_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = HextechGold,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { showApiKey = !showApiKey },
                        modifier = Modifier.testTag("ai_api_key_toggle_visibility"),
                    ) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(
                                if (showApiKey) R.string.ai_settings_hide_key_cd else R.string.ai_settings_show_key_cd
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                visualTransformation = if (showApiKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_api_key_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = InputSurface,
                    unfocusedContainerColor = InputSurface,
                    focusedBorderColor = HextechTeal,
                    unfocusedBorderColor = HairlineBorder,
                    focusedLabelColor = HextechTeal,
                    cursorColor = HextechTeal,
                ),
            )

            // 4. Kaydet ve Bağlantıyı Test Et butonları
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_settings_save_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ai_settings_save_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }

                OutlinedButton(
                    onClick = onTestConnection,
                    enabled = !isTesting,
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_settings_test_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HextechGoldContainer.copy(alpha = 0.35f),
                        contentColor = HextechGold,
                    ),
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            color = HextechGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isTesting) R.string.ai_settings_testing_btn else R.string.ai_settings_test_btn
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }
            }

            // Kaydedildi bildirimi
            uiState.saveFeedbackTr?.let { savedMsg ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_settings_saved_banner"),
                    shape = RoundedCornerShape(10.dp),
                    color = HextechTealContainer.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = HextechTeal,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = savedMsg,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Canlı Bağlantı Testi Sonuç Kartı
            when (val testState = uiState.testState) {
                AiConnectionTestState.Idle,
                AiConnectionTestState.Testing -> Unit

                is AiConnectionTestState.Success -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_settings_test_success_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = StatWinHigh.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatWinHigh.copy(alpha = 0.75f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatWinHigh,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.ai_settings_test_success_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatWinHigh,
                                )
                                Text(
                                    text = testState.detailTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                is AiConnectionTestState.Error -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_settings_test_error_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = StatWinLow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.75f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = StatWinLow,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.ai_settings_test_error_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatWinLow,
                                )
                                Text(
                                    text = testState.messageTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
