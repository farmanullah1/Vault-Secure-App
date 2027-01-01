package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.findFragmentActivity
import com.example.data.prefs.SavedDecoyNote
import com.example.security.BiometricHelper
import com.example.ui.screens.cover.DecoyNoteCard
import com.example.ui.screens.cover.DecoyNoteEditorDialog
import com.example.ui.screens.cover.NotesCoverEmptyState
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotesCoverScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val securityManager = viewModel.securityManager
    val miniAppStore = viewModel.miniAppStateStore

    var notes by remember { mutableStateOf(miniAppStore.getDecoyNotes()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var activeNote by remember { mutableStateOf<SavedDecoyNote?>(null) }
    var isEditingNewNote by remember { mutableStateOf(false) }
    var searchClickCount by remember { mutableIntStateOf(0) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (viewModel.consumePendingCoverAction() == "notes_new") {
            isEditingNewNote = true
            activeNote = SavedDecoyNote(
                id = System.currentTimeMillis(),
                title = "",
                snippet = "",
                date = "Just now",
                category = "Personal",
                isPinned = false
            )
        }
    }

    BackHandler(enabled = activeNote != null || searchQuery.isNotEmpty() || selectedCategory != "All") {
        when {
            activeNote != null -> {
                activeNote = null
                isEditingNewNote = false
            }
            searchQuery.isNotEmpty() -> searchQuery = ""
            else -> selectedCategory = "All"
        }
    }

    fun vibrate() {
        if (securityManager.isHapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun persistNotes(updated: List<SavedDecoyNote>) {
        notes = updated
        miniAppStore.saveDecoyNotes(updated)
    }

    fun triggerVaultUnlock() {
        vibrate()
        if (!securityManager.isPinSetup) {
            viewModel.navigateTo(Screen.PinEntry)
            return
        }

        val activity = context.findFragmentActivity()
        if (activity != null && securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = "Unlock Private Vault",
                subtitle = "Verify biometric identity to open vault",
                onSuccess = { viewModel.unlockVault() },
                onError = { viewModel.navigateTo(Screen.PinEntry) },
                onFallbackToPin = { viewModel.navigateTo(Screen.PinEntry) }
            )
        } else {
            viewModel.navigateTo(Screen.PinEntry)
        }
    }

    val filteredNotes = remember(notes, selectedCategory, searchQuery) {
        notes.filter { note ->
            (selectedCategory == "All" || note.category.equals(selectedCategory, ignoreCase = true)) &&
                (searchQuery.isBlank() || note.title.contains(searchQuery, ignoreCase = true) || note.snippet.contains(searchQuery, ignoreCase = true))
        }.sortedWith(compareByDescending<SavedDecoyNote> { it.isPinned }.thenByDescending { it.updatedAt })
    }

    val notesSkin = com.example.security.LocalVaultCustomization.current.wave2.disguise.notesCoverSkin
    val notesBg = when (notesSkin) {
        com.example.security.NotesCoverSkin.PAPER -> VColor.Bg
        com.example.security.NotesCoverSkin.DARK -> Color(0xFF090B10)
        com.example.security.NotesCoverSkin.CHECKLIST -> VColor.Surface1
    }
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("notes_cover_screen"),
        containerColor = notesBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        val customization = com.example.security.LocalVaultCustomization.current
                        val notesTitle = customization.coverTitleOverrides[com.example.security.DisguiseMode.NOTES.name]?.ifBlank { null } ?: "My Notes"
                        // Secret Trigger 1: Long press on title unlocks vault
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { triggerVaultUnlock() }
                                )
                                .padding(vertical = 4.dp, horizontal = 6.dp)
                                .testTag("notes_title_secret_trigger")
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = VColor.AccentSolid,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = notesTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = VColor.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        if (securityManager.isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                            IconButton(
                                onClick = { triggerVaultUnlock() },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("action_notes_biometric_shortcut")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Quick Biometric Unlock",
                                    tint = VColor.TextSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Secret Trigger 2: rapid taps on search icon triggers unlock
                        val searchTapTarget = com.example.security.LocalVaultCustomization.current.clockUnlockTapCount.coerceIn(3, 6)
                        IconButton(
                            onClick = {
                                searchClickCount++
                                if (searchClickCount >= searchTapTarget) {
                                    searchClickCount = 0
                                    triggerVaultUnlock()
                                }
                            },
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = VColor.TextSecondary
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.size(Dimens.Touch)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Options",
                                    tint = VColor.TextSecondary
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New Note") },
                                    onClick = {
                                        showOverflowMenu = false
                                        isEditingNewNote = true
                                        activeNote = SavedDecoyNote(
                                            id = System.currentTimeMillis(),
                                            title = "",
                                            snippet = "",
                                            date = "Just now",
                                            category = "Personal"
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Clear Filters") },
                                    onClick = {
                                        showOverflowMenu = false
                                        searchQuery = ""
                                        selectedCategory = "All"
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = VColor.Bg)
                )
                HorizontalDivider(color = VColor.Outline.copy(alpha = 0.6f), thickness = 0.5.dp)
            }
        },
        floatingActionButton = {
            // Secret Trigger 3: Long press FAB unlocks vault
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VColor.AccentSolid,
                contentColor = onAccentSolid(),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .sizeIn(minWidth = 56.dp, minHeight = 56.dp)
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(
                        onClick = {
                            isEditingNewNote = true
                            activeNote = SavedDecoyNote(
                                id = System.currentTimeMillis(),
                                title = "",
                                snippet = "",
                                date = "Just now",
                                category = if (selectedCategory == "All") "Personal" else selectedCategory
                            )
                        },
                        onLongClick = { triggerVaultUnlock() }
                    )
                    .testTag("notes_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "New Note", tint = onAccentSolid())
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search personal notes...",
                            color = VColor.TextTertiary,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(Dimens.Touch)
                            ) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = VColor.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
                )

                // Category Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val categories = listOf("All", "Personal", "Work", "Ideas")
                    items(categories, key = { it }) { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            label = { Text(category, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
                            colors = VaultThemeDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentSolid,
                                containerColor = VColor.Surface1,
                                labelColor = VColor.TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) VColor.AccentSolid else VColor.Outline
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }

                // Notes List or Empty State
                if (filteredNotes.isEmpty()) {
                    NotesCoverEmptyState(
                        isFiltered = searchQuery.isNotBlank() || selectedCategory != "All",
                        onClearFilters = {
                            searchQuery = ""
                            selectedCategory = "All"
                        },
                        onCreateNote = {
                            isEditingNewNote = true
                            activeNote = SavedDecoyNote(
                                id = System.currentTimeMillis(),
                                title = "",
                                snippet = "",
                                date = "Just now",
                                category = "Personal"
                            )
                        }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 4.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
                            DecoyNoteCard(
                                note = note,
                                onOpen = {
                                    isEditingNewNote = false
                                    activeNote = note
                                },
                                onTogglePin = {
                                    vibrate()
                                    persistNotes(notes.map {
                                        if (it.id == note.id) it.copy(isPinned = !it.isPinned) else it
                                    })
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Persistent Decoy Note Editor Dialog
    activeNote?.let { note ->
        DecoyNoteEditorDialog(
            note = note,
            isEditingNewNote = isEditingNewNote,
            onDelete = {
                persistNotes(notes.filterNot { it.id == note.id })
                activeNote = null
            },
            onSave = { title, body, category, isPinned ->
                val trimmedTitle = title.trim()
                val trimmedBody = body.trim()
                if (trimmedTitle.isNotEmpty() || trimmedBody.isNotEmpty()) {
                    val updatedNote = note.copy(
                        title = trimmedTitle.ifBlank { "Untitled" },
                        snippet = trimmedBody,
                        category = category,
                        isPinned = isPinned,
                        date = "Today",
                        updatedAt = System.currentTimeMillis()
                    )
                    val updatedList = if (notes.any { it.id == note.id }) {
                        notes.map { if (it.id == note.id) updatedNote else it }
                    } else {
                        listOf(updatedNote) + notes
                    }
                    persistNotes(updatedList)
                }
                activeNote = null
                isEditingNewNote = false
            },
            onDismiss = {
                activeNote = null
                isEditingNewNote = false
            }
        )
    }
}
