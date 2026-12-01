package com.example.lumina.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lumina.R
import com.example.lumina.core.AutoCloseTimeout

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val selectedDns by viewModel.dnsProvider.collectAsStateWithLifecycle()
    val savedCustomDnsUri by viewModel.customDnsUri.collectAsStateWithLifecycle()
    val selectedSearchEngine by viewModel.searchEngine.collectAsStateWithLifecycle()
    val selectedAutoCloseTimeoutMinutes by viewModel.autoCloseTimeout.collectAsStateWithLifecycle()
    val safeBrowsingEnabled by viewModel.safeBrowsingEnabled.collectAsStateWithLifecycle()
    val localPhishingModelEnabled by viewModel.localPhishingModelEnabled.collectAsStateWithLifecycle()
    
    val selectedAutoCloseName = remember(selectedAutoCloseTimeoutMinutes) {
        AutoCloseTimeout.fromMinutes(selectedAutoCloseTimeoutMinutes).name
    }

    // Use local state for the text field to prevent cursor jumping
    var localCustomDnsUri by remember { mutableStateOf("") }
    
    // Update local state when the saved state changes (e.g. on initial load)
    LaunchedEffect(savedCustomDnsUri) {
        if (localCustomDnsUri != savedCustomDnsUri) {
            localCustomDnsUri = savedCustomDnsUri
        }
    }

    val focusManager = LocalFocusManager.current
    val dnsOptionPairs = viewModel.dnsOptions.map { it to dnsProviderLabel(it) }
    val searchEngineOptionPairs = viewModel.searchEngineOptions.map { it to searchEngineLabel(it) }
    val autoCloseOptionPairs = viewModel.autoCloseOptions.map { it to autoCloseLabel(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            item {
                Text(
                    stringResource(R.string.settings_title),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_network)) {
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_dns_provider),
                        currentValue = selectedDns,
                        options = dnsOptionPairs,
                        onOptionSelected = viewModel::setDnsProvider
                    )
                    
                    if (selectedDns == "Custom") {
                        HorizontalDivider(color = Color(0xFF3A3A3C), thickness = 0.5.dp)
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.settings_custom_dns_endpoint), color = Color.Gray, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            BasicTextField(
                                value = localCustomDnsUri,
                                onValueChange = { 
                                    localCustomDnsUri = it
                                    viewModel.setCustomDnsUri(it) // Save to disk
                                },
                                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                                cursorBrush = SolidColor(Color(0xFFBB86FC)),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { innerTextField ->
                                    Box {
                                        if (localCustomDnsUri.isEmpty()) {
                                            Text("https://example.com/dns-query", color = Color.DarkGray)
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_search)) {
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_search_engine),
                        currentValue = selectedSearchEngine,
                        options = searchEngineOptionPairs,
                        onOptionSelected = viewModel::setSearchEngine
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_security)) {
                    SettingsToggleItem(
                        label = stringResource(R.string.settings_safe_browsing),
                        checked = safeBrowsingEnabled,
                        onCheckedChange = viewModel::setSafeBrowsingEnabled
                    )
                    HorizontalDivider(color = Color(0xFF3A3A3C), thickness = 0.5.dp)
                    SettingsToggleItem(
                        label = stringResource(R.string.settings_offline_phishing),
                        checked = localPhishingModelEnabled,
                        onCheckedChange = viewModel::setLocalPhishingModelEnabled
                    )
                }
                Text(
                    stringResource(R.string.settings_security_description),
                    color = Color.Gray,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_privacy)) {
                    SettingsDropdownItem(
                        label = stringResource(R.string.settings_auto_close_tabs),
                        currentValue = selectedAutoCloseName,
                        options = autoCloseOptionPairs,
                        onOptionSelected = viewModel::setAutoCloseTimeout
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun dnsProviderLabel(key: String): String = when (key) {
    "System" -> stringResource(R.string.dns_system)
    "Custom" -> stringResource(R.string.dns_custom)
    else -> key
}

@Composable
private fun searchEngineLabel(key: String): String = when (key) {
    "Brave Search" -> stringResource(R.string.search_engine_brave)
    else -> key
}

@Composable
private fun autoCloseLabel(key: String): String = when (key) {
    AutoCloseTimeout.Never.name -> stringResource(R.string.auto_close_never)
    AutoCloseTimeout.OneMinute.name -> stringResource(R.string.auto_close_1_min)
    AutoCloseTimeout.FiveMinutes.name -> stringResource(R.string.auto_close_5_min)
    AutoCloseTimeout.ThirtyMinutes.name -> stringResource(R.string.auto_close_30_min)
    AutoCloseTimeout.OneHour.name -> stringResource(R.string.auto_close_1_hour)
    else -> key
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            color = Color.Gray,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1C1C1E))
        ) {
            content()
        }
    }
}

@Composable
fun SettingsToggleItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, fontSize = 16.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = Color(0xFFE5E5E5),
                uncheckedTrackColor = Color(0xFF3E3E3E)
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDropdownItem(
    label: String,
    currentValue: String,
    options: List<Pair<String, String>>,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val currentDisplayLabel = options.find { it.first == currentValue }?.second ?: currentValue

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        Row(
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, color = Color.White, fontSize = 16.sp)
                Text(currentDisplayLabel, color = Color.Gray, fontSize = 14.sp)
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForwardIos,
                null,
                tint = Color.Gray,
                modifier = Modifier.size(16.dp)
            )
        }

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF2C2C2E))
        ) {
            options.forEach { (optionKey, optionLabel) ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(optionLabel, color = Color.White)
                            if (optionKey == currentValue) {
                                Icon(
                                    Icons.Default.Check,
                                    null,
                                    tint = Color(0xFFBB86FC),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        onOptionSelected(optionKey)
                        expanded = false
                    }
                )
                if (optionKey != options.last().first) {
                    HorizontalDivider(color = Color(0xFF3A3A3C), thickness = 0.5.dp)
                }
            }
        }
    }
}
