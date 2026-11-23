package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.data.prefs.SavedDecoyNote
import com.example.security.BiometricHelper
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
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

        val activity = context as? FragmentActivity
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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("notes_cover_screen"),
        containerColor = VColor.Bg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        // Secret Trigger 1: Long press on "My Notes" title unlocks vault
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
                                text = "My Notes",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = VColor.TextPrimary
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

                        // Secret Trigger 2: 4 rapid taps on search icon triggers unlock
                        IconButton(
                            onClick = {
                                searchClickCount++
                                if (searchClickCount >= 4) {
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
                contentColor = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier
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
                    Icon(imageVector = Icons.Default.Add, contentDescription = "New Note", tint = Color.White)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search personal notes...", color = VColor.TextTertiary, fontSize = 14.sp) },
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
                items(categories) { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = { Text(category, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VColor.AccentSolid,
                            selectedLabelColor = Color.White,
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

            // Notes List
            LazyColumn(
                contentPadding = PaddingValues(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 4.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredNotes, key = { it.id }) { note ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                isEditingNewNote = false
                                activeNote = note
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = SolidColor(
                                if (note.isPinned) VColor.AccentSolid.copy(alpha = 0.45f) else VColor.Outline
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = note.title.ifBlank { "Untitled" },
                                    color = VColor.TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        vibrate()
                                        persistNotes(notes.map {
                                            if (it.id == note.id) it.copy(isPinned = !it.isPinned) else it
                                        })
                                    },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = if (note.isPinned) "Unpin" else "Pin",
                                        tint = if (note.isPinned) VColor.AccentSolid else VColor.TextTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = note.snippet,
                                color = VColor.TextSecondary,
                                fontSize = 13.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = note.category,
                                    color = VColor.TextTertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = note.date,
                                    color = VColor.TextTertiary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Persistent Decoy Note Editor Dialog
    activeNote?.let { note ->
        var noteTitle by remember(note.id) { mutableStateOf(note.title) }
        var noteBody by remember(note.id) { mutableStateOf(note.snippet) }
        var noteCategory by remember(note.id) { mutableStateOf(note.category) }
        var notePinned by remember(note.id) { mutableStateOf(note.isPinned) }

        AlertDialog(
            onDismissRequest = {
                activeNote = null
                isEditingNewNote = false
            },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        placeholder = { Text("Note title", color = VColor.TextTertiary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = VColor.TextPrimary,
                            unfocusedTextColor = VColor.TextPrimary,
                            cursorColor = VColor.AccentSolid,
                            focusedPlaceholderColor = VColor.TextTertiary,
                            unfocusedPlaceholderColor = VColor.TextTertiary,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { notePinned = !notePinned },
                        modifier = Modifier.size(Dimens.Touch)
                    ) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "Pin note",
                            tint = if (notePinned) VColor.AccentSolid else VColor.TextTertiary
                        )
                    }
                    if (!isEditingNewNote) {
                        IconButton(
                            onClick = {
                                persistNotes(notes.filterNot { it.id == note.id })
                                activeNote = null
                            },
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = VColor.Danger
                            )
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Personal", "Work", "Ideas")) { cat ->
                            FilterChip(
                                selected = noteCategory == cat,
                                onClick = { noteCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) },
                                colors = VaultThemeDefaults.filterChipColors()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        placeholder = { Text("Write note...", color = VColor.TextTertiary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = VColor.TextPrimary,
                            unfocusedTextColor = VColor.TextPrimary,
                            cursorColor = VColor.AccentSolid,
                            focusedPlaceholderColor = VColor.TextTertiary,
                            unfocusedPlaceholderColor = VColor.TextTertiary,
                            focusedBorderColor = VColor.Outline,
                            unfocusedBorderColor = VColor.Outline
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmedTitle = noteTitle.trim()
                        val trimmedBody = noteBody.trim()
                        if (trimmedTitle.isNotEmpty() || trimmedBody.isNotEmpty()) {
                            val updatedNote = note.copy(
                                title = trimmedTitle.ifBlank { "Untitled" },
                                snippet = trimmedBody,
                                category = noteCategory,
                                isPinned = notePinned,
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
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Save", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        activeNote = null
                        isEditingNewNote = false
                    },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Close", color = VColor.TextSecondary)
                }
            },
            containerColor = VColor.Surface1
        )
    }
}
