package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdaptiveBannerAd
import com.example.data.db.CustomItemEntity
import com.example.data.model.CustomItemType
import com.example.data.model.GameType
import com.example.ui.PassPlayViewModel
import com.example.ui.components.PassPlayBackground
import com.example.ui.components.PipMascot
import com.example.ui.components.PipMood
import com.example.ui.theme.PassPlayColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CustomQuestionsScreen(
    viewModel: PassPlayViewModel,
    onBack: () -> Unit
) {
    val allItems by viewModel.customItems.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val adsInitialized by viewModel.adsInitialized.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<CustomItemEntity?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    // SAF Export JSON
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = viewModel.exportCustomJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                snackbarHostState.showSnackbar(
                    if (ok) "Exported custom pack JSON!" else "Could not export file."
                )
            }
        }
    }

    // SAF Import JSON / Plain text
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                        viewModel.importCustomJson(raw)
                    }.getOrDefault(0)
                }
                snackbarHostState.showSnackbar(
                    if (count > 0) "Imported $count custom cards!" else "No valid cards found in file."
                )
            }
        }
    }

    val filteredItems = remember(allItems, searchQuery, selectedTypeFilter) {
        allItems.filter { item ->
            val matchesType = selectedTypeFilter == null || item.type == selectedTypeFilter
            val matchesSearch = searchQuery.isBlank() ||
                item.text.contains(searchQuery, ignoreCase = true) ||
                item.packName.contains(searchQuery, ignoreCase = true)
            matchesType && matchesSearch
        }
    }

    val gradient = PassPlayColors.gameGradientColors(GameType.CUSTOM_QUESTIONS)

    PassPlayBackground(accentColors = gradient) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        viewModel.feedbackTap()
                        editingItem = null
                        showEditorDialog = true
                    },
                    containerColor = PassPlayColors.NeonPink,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("custom_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.custom_add))
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.btn_back),
                                tint = PassPlayColors.TextPrimary
                            )
                        }
                        Text(
                            text = stringResource(R.string.custom_my_questions),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PassPlayColors.TextPrimary
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier.size(48.dp).testTag("custom_import_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = stringResource(R.string.custom_import), tint = PassPlayColors.NeonCyan)
                        }
                        IconButton(
                            onClick = { exportLauncher.launch("passplay_custom_pack.json") },
                            modifier = Modifier.size(48.dp).testTag("custom_export_button")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = stringResource(R.string.custom_export), tint = PassPlayColors.NeonAmber)
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.custom_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PassPlayColors.TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PassPlayColors.NeonCyan,
                        unfocusedBorderColor = PassPlayColors.OutlineGlow,
                        focusedTextColor = PassPlayColors.TextPrimary,
                        unfocusedTextColor = PassPlayColors.TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("custom_search_input")
                )

                Spacer(Modifier.height(10.dp))

                // Filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTypeFilter == null,
                        onClick = { selectedTypeFilter = null },
                        label = { Text("All (${allItems.size})") }
                    )
                    CustomItemType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedTypeFilter == t.id,
                            onClick = { selectedTypeFilter = if (selectedTypeFilter == t.id) null else t.id },
                            label = { Text(t.label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (filteredItems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PipMascot(size = 110.dp, mood = PipMood.POINTING)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.custom_empty),
                            style = MaterialTheme.typography.titleMedium,
                            color = PassPlayColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val typeObj = CustomItemType.fromId(item.type)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(PassPlayColors.SurfaceCard)
                                    .border(1.dp, PassPlayColors.OutlineGlow, RoundedCornerShape(20.dp))
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PassPlayColors.NeonViolet.copy(alpha = 0.28f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${typeObj.label} · ${item.packName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PassPlayColors.NeonCyan
                                        )
                                    }
                                    Switch(
                                        checked = item.enabled,
                                        onCheckedChange = { viewModel.toggleCustomItem(item.id, it) }
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PassPlayColors.TextPrimary
                                )
                                if (item.secondaryText.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (typeObj == CustomItemType.WYR) "OR: ${item.secondaryText}" else item.secondaryText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PassPlayColors.NeonAmber
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            editingItem = item
                                            showEditorDialog = true
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = PassPlayColors.TextMuted)
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { viewModel.deleteCustomItem(item.id) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.btn_delete), tint = PassPlayColors.Danger)
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }

                // Bottom adaptive banner ad for free users
                AdaptiveBannerAd(
                    adsRemoved = entitlements.adsRemoved,
                    adsInitialized = adsInitialized
                )
            }
        }
    }

    if (showEditorDialog) {
        CustomItemEditorDialog(
            initial = editingItem,
            profanityFilterEnabled = settings.profanityFilterEnabled,
            containsProfanity = { viewModel.container.content.containsProfanity(it) },
            onDismiss = { showEditorDialog = false },
            onSave = { entity ->
                viewModel.feedbackSuccess()
                viewModel.saveCustomItem(entity)
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun CustomItemEditorDialog(
    initial: CustomItemEntity?,
    profanityFilterEnabled: Boolean,
    containsProfanity: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (CustomItemEntity) -> Unit
) {
    var selectedType by remember { mutableStateOf(CustomItemType.fromId(initial?.type ?: CustomItemType.TRUTH.id)) }
    var packName by remember { mutableStateOf(initial?.packName ?: "My Party") }
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var secondary by remember { mutableStateOf(initial?.secondaryText ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PassPlayColors.SurfaceCard,
        titleContentColor = PassPlayColors.TextPrimary,
        title = { Text(if (initial == null) stringResource(R.string.custom_add) else "Edit Card") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomItemType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = packName,
                    onValueChange = { if (it.length <= 28) packName = it },
                    label = { Text("Pack Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        if (it.length <= 140) {
                            text = it
                            errorMsg = null
                        }
                    },
                    label = {
                        Text(
                            when (selectedType) {
                                CustomItemType.WORD -> "Word to Guess (${text.length}/140)"
                                CustomItemType.WYR -> "Option A (${text.length}/140)"
                                else -> "Prompt Text (${text.length}/140)"
                            }
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("custom_editor_text")
                )
                if (selectedType == CustomItemType.WYR || selectedType == CustomItemType.WKWB) {
                    OutlinedTextField(
                        value = secondary,
                        onValueChange = { if (it.length <= 140) secondary = it },
                        label = {
                            Text(
                                if (selectedType == CustomItemType.WYR) "Option B"
                                else "Choices separated by | (optional)"
                            )
                        },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = PassPlayColors.Danger, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isEmpty()) {
                        errorMsg = "Please enter some text first."
                        return@Button
                    }
                    if (profanityFilterEnabled && (containsProfanity(trimmed) || containsProfanity(secondary))) {
                        errorMsg = "Soft profanity filter is on — please keep it party-friendly or adjust Settings."
                        return@Button
                    }
                    onSave(
                        CustomItemEntity(
                            id = initial?.id ?: 0L,
                            type = selectedType.id,
                            packName = packName.trim().ifEmpty { "My Party" },
                            text = trimmed,
                            secondaryText = secondary.trim(),
                            enabled = initial?.enabled ?: true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PassPlayColors.NeonPink),
                modifier = Modifier.testTag("custom_editor_save")
            ) {
                Text(stringResource(R.string.btn_save), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = PassPlayColors.TextMuted)
            }
        }
    )
}
