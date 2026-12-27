package com.example.ui.screens.personal

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordType
import com.example.data.personal.PersonalJournalGrouper
import com.example.data.personal.PersonalVCardCodec
import com.example.ui.screens.vault.openVaultMediaItem
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PersonalHubScreen(
    viewModel: VaultViewModel,
    initialSection: String? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val delegate = viewModel.personalRecords
    val allRecords by delegate.allRecords.collectAsState()
    val filteredRecords by delegate.filteredRecords.collectAsState()
    val selectedFilter by delegate.selectedFilter.collectAsState()
    val searchQuery by delegate.searchQuery.collectAsState()
    val expirySummary by delegate.expirySummary.collectAsState()
    val warningWindowDays by delegate.warningWindowDays.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()
    val availableMedia = remember(allMedia) { allMedia.filterNot { it.isTrash } }
    val mediaById = remember(availableMedia) { availableMedia.associateBy { it.id } }

    var showSearch by remember { mutableStateOf(false) }
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var editorType by remember { mutableStateOf<PersonalRecordType?>(null) }
    var editingRecord by remember { mutableStateOf<PersonalRecordEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<PersonalRecordEntity?>(null) }
    var pendingDialPhone by remember { mutableStateOf<String?>(null) }
    var idCardsUnlocked by remember {
        mutableStateOf(!viewModel.securityManager.isSensitiveActionReauthRequired)
    }
    var showReauthDialog by remember { mutableStateOf(false) }
    var pendingAfterUnlock by remember { mutableStateOf<(() -> Unit)?>(null) }
    val distinctMoods = remember(allRecords) { PersonalJournalGrouper.extractDistinctMoods(allRecords) }
    val displayedRecords = remember(filteredRecords, selectedFilter, selectedMood) {
        if (selectedFilter == PersonalRecordType.JOURNAL && !selectedMood.isNullOrBlank()) {
            filteredRecords.filter { rec ->
                rec.subtitleOrHint.equals(selectedMood, ignoreCase = true) ||
                    runCatching { rec.unsealPayload().mood }.getOrDefault("").equals(selectedMood, ignoreCase = true)
            }
        } else filteredRecords
    }
    val journalMonthGroups = remember(displayedRecords, selectedFilter) {
        if (selectedFilter == PersonalRecordType.JOURNAL) {
            PersonalJournalGrouper.groupByMonth(displayedRecords)
        } else emptyList()
    }

    val vcardImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull().orEmpty()
                if (raw.isNotBlank()) {
                    delegate.importVCards(raw) { imported ->
                        scope.launch(Dispatchers.Main) {
                            viewModel.messenger.show(
                                context.getString(R.string.personal_hub_vcard_imported_fmt, imported)
                            )
                        }
                    }
                }
            }
        }
    }

    val vcardExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/vcard")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val contactCount = allRecords.count { it.recordType == PersonalRecordType.CONTACT.id }
                val vcf = PersonalVCardCodec.exportVCards(allRecords)
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(vcf)
                    }
                    true
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    if (ok) {
                        viewModel.messenger.show(
                            context.getString(R.string.personal_hub_vcard_exported_fmt, contactCount)
                        )
                    }
                }
            }
        }
    }

    fun requireIdUnlock(action: () -> Unit = {}) {
        if (idCardsUnlocked) {
            action()
        } else {
            pendingAfterUnlock = action
            showReauthDialog = true
        }
    }

    LaunchedEffect(initialSection) {
        if (!initialSection.isNullOrBlank()) {
            delegate.selectFilter(PersonalRecordType.fromId(initialSection))
        }
    }

    VaultAmbientBackground(tintColor = VColor.AccentSolid, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                Box(modifier = Modifier.navigationBarsPadding()) {
                    FloatingActionButton(
                        onClick = { Haptics.tick(); showCreateMenu = true },
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid(),
                        modifier = Modifier.testTag("personal_hub_add_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.personal_hub_add_record))
                    }
                    DropdownMenu(
                        expanded = showCreateMenu,
                        onDismissRequest = { showCreateMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.personal_hub_new_journal)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                            onClick = {
                                showCreateMenu = false
                                editingRecord = null
                                editorType = PersonalRecordType.JOURNAL
                            },
                            modifier = Modifier.testTag("personal_create_journal")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.personal_hub_new_id_card)) },
                            leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                            onClick = {
                                showCreateMenu = false
                                editingRecord = null
                                editorType = PersonalRecordType.ID_CARD
                            },
                            modifier = Modifier.testTag("personal_create_id_card")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.personal_hub_new_contact)) },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            onClick = {
                                showCreateMenu = false
                                editingRecord = null
                                editorType = PersonalRecordType.CONTACT
                            },
                            modifier = Modifier.testTag("personal_create_contact")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("personal_hub_screen"),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    PersonalHubTopBar(
                        showSearch = showSearch,
                        onBack = onBack,
                        onToggleSearch = {
                            showSearch = !showSearch
                            if (!showSearch) delegate.setSearchQuery("")
                        },
                        onOpenSecurityAudit = { viewModel.navigateTo(Screen.SecurityAudit) },
                        onImportVCard = {
                            vcardImportLauncher.launch(arrayOf("text/vcard", "text/x-vcard", "text/*"))
                        },
                        onExportVCard = {
                            val hasContacts = allRecords.any { it.recordType == PersonalRecordType.CONTACT.id }
                            if (!hasContacts) {
                                viewModel.messenger.show(context.getString(R.string.personal_hub_vcard_empty))
                            } else {
                                vcardExportLauncher.launch("vault_contacts.vcf")
                            }
                        },
                        onExportJournalPdf = {
                            exportPersonalHubPdfToVault(context, scope, viewModel, allRecords, isJournal = true)
                        },
                        onExportContactsPdf = {
                            exportPersonalHubPdfToVault(context, scope, viewModel, allRecords, isJournal = false)
                        }
                    )

                    if (showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = delegate::setSearchQuery,
                            placeholder = { Text(stringResource(R.string.personal_hub_search_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("personal_hub_search_input")
                        )
                    }

                    PersonalHubFilterStrip(
                        selectedFilter = selectedFilter,
                        onSelectFilter = delegate::selectFilter
                    )

                    if (selectedFilter == PersonalRecordType.JOURNAL) {
                        JournalMoodFilterRow(
                            moods = distinctMoods,
                            selectedMood = selectedMood,
                            onSelectMood = { selectedMood = it }
                        )
                    }

                    if (expirySummary.attentionCount > 0) {
                        PersonalHubExpiryBanner(expirySummary = expirySummary)
                    }

                    if (displayedRecords.isEmpty()) {
                        PersonalHubEmptyState(modifier = Modifier.weight(1f))
                    } else {
                        val renderCard: @Composable (PersonalRecordEntity) -> Unit = { record ->
                            val isIdCard = record.recordType == PersonalRecordType.ID_CARD.id
                            val backMedia = if (isIdCard) {
                                runCatching { record.unsealPayload().backMediaId }.getOrNull()?.let { mediaById[it] }
                            } else null
                            PersonalRecordCardItem(
                                record = record,
                                warningWindowDays = warningWindowDays,
                                linkedMedia = record.linkedMediaId?.let { mediaById[it] },
                                backMedia = backMedia,
                                isIdLocked = isIdCard && !idCardsUnlocked,
                                onRequestIdUnlock = { requireIdUnlock() },
                                onOpenAttachment = { item -> openVaultMediaItem(viewModel, item) },
                                onEdit = {
                                    val openEditor = {
                                        editingRecord = record
                                        editorType = PersonalRecordType.fromId(record.recordType)
                                    }
                                    if (isIdCard && !idCardsUnlocked) requireIdUnlock(openEditor) else openEditor()
                                },
                                onDelete = { pendingDelete = record },
                                onTogglePin = { delegate.togglePin(record) },
                                onToggleChecklist = { itemId -> delegate.toggleChecklistItem(record, itemId) },
                                onCopySensitive = { label, secret -> viewModel.copySensitive(label, secret) },
                                onRequestDial = { phone -> pendingDialPhone = phone }
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (selectedFilter == PersonalRecordType.JOURNAL && journalMonthGroups.isNotEmpty()) {
                                journalMonthGroups.forEach { group ->
                                    item(key = "month_${group.monthKey}") {
                                        JournalMonthHeader(group.monthLabel, group.records.size)
                                    }
                                    items(group.records, key = { it.id }) { record -> renderCard(record) }
                                }
                            } else {
                                items(displayedRecords, key = { it.id }) { record -> renderCard(record) }
                            }
                        }
                    }
                }
            }
        }
    }

    PersonalHubDialogsHost(
        viewModel = viewModel,
        delegate = delegate,
        availableMedia = availableMedia,
        editorType = editorType,
        editingRecord = editingRecord,
        showReauthDialog = showReauthDialog,
        pendingDelete = pendingDelete,
        pendingDialPhone = pendingDialPhone,
        onDismissEditor = {
            editorType = null
            editingRecord = null
        },
        onIdUnlocked = {
            idCardsUnlocked = true
            showReauthDialog = false
            pendingAfterUnlock?.invoke()
            pendingAfterUnlock = null
        },
        onDismissReauth = {
            showReauthDialog = false
            pendingAfterUnlock = null
        },
        onDismissDelete = { pendingDelete = null },
        onDismissDial = { pendingDialPhone = null }
    )
}
