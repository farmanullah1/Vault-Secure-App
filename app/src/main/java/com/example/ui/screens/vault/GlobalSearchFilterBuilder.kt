package com.example.ui.screens.vault

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ParsedGlobalSearchQuery(
    val types: Set<String> = emptySet(),
    val tags: List<String> = emptyList(),
    val favOnly: Boolean = false,
    val largeOnly: Boolean = false,
    val afterDate: String? = null,
    val beforeDate: String? = null,
    val afterMillis: Long? = null,
    val beforeMillis: Long? = null,
    val freeText: String = ""
) {
    val hasStructuredOperators: Boolean
        get() = types.isNotEmpty() ||
            tags.isNotEmpty() ||
            favOnly ||
            largeOnly ||
            afterMillis != null ||
            beforeMillis != null
}

object GlobalSearchFilterBuilder {
    const val TYPE_PHOTO = "photo"
    const val TYPE_VIDEO = "video"
    const val TYPE_AUDIO = "audio"
    const val TYPE_DOC = "doc"
    const val TYPE_NOTE = "note"

    private val OPERATOR_REGEX = Regex("""([a-zA-Z]+):(?:"([^"]+)"|([^\s]+))""")

    fun parse(rawQuery: String): ParsedGlobalSearchQuery {
        if (rawQuery.isBlank()) return ParsedGlobalSearchQuery()

        val types = linkedSetOf<String>()
        val tags = mutableListOf<String>()
        var favOnly = false
        var largeOnly = false
        var afterDate: String? = null
        var beforeDate: String? = null
        var afterMillis: Long? = null
        var beforeMillis: Long? = null

        val remaining = StringBuilder()
        var cursor = 0

        OPERATOR_REGEX.findAll(rawQuery).forEach { match ->
            val key = match.groupValues[1].lowercase(Locale.US)
            val rawValue = (match.groupValues[2].ifEmpty { match.groupValues[3] }).trim()
            val consumed = when (key) {
                "type" -> {
                    normalizeTypeToken(rawValue)?.let { types.add(it) } != null
                }
                "tag" -> {
                    if (rawValue.isNotEmpty() && tags.none { it.equals(rawValue, ignoreCase = true) }) {
                        tags.add(rawValue)
                    }
                    rawValue.isNotEmpty()
                }
                "fav" -> {
                    if (isTruthyToken(rawValue)) {
                        favOnly = true
                        true
                    } else false
                }
                "large" -> {
                    if (isTruthyToken(rawValue)) {
                        largeOnly = true
                        true
                    } else false
                }
                "after" -> {
                    val ms = parseDateMillis(rawValue, endOfDay = false)
                    if (ms != null) {
                        afterDate = rawValue
                        afterMillis = ms
                        true
                    } else false
                }
                "before" -> {
                    val ms = parseDateMillis(rawValue, endOfDay = true)
                    if (ms != null) {
                        beforeDate = rawValue
                        beforeMillis = ms
                        true
                    } else false
                }
                else -> false
            }

            if (consumed) {
                remaining.append(rawQuery, cursor, match.range.first)
                remaining.append(' ')
                cursor = match.range.last + 1
            }
        }
        remaining.append(rawQuery, cursor, rawQuery.length)

        val freeText = remaining.toString().replace(Regex("\\s+"), " ").trim()
        return ParsedGlobalSearchQuery(
            types = types,
            tags = tags,
            favOnly = favOnly,
            largeOnly = largeOnly,
            afterDate = afterDate,
            beforeDate = beforeDate,
            afterMillis = afterMillis,
            beforeMillis = beforeMillis,
            freeText = freeText
        )
    }

    fun format(parsed: ParsedGlobalSearchQuery): String {
        val parts = mutableListOf<String>()
        parsed.types.forEach { parts.add("type:$it") }
        parsed.tags.forEach { tag ->
            if (tag.any { it.isWhitespace() }) {
                parts.add("tag:\"$tag\"")
            } else {
                parts.add("tag:$tag")
            }
        }
        if (parsed.favOnly) parts.add("fav:true")
        if (parsed.largeOnly) parts.add("large:true")
        parsed.afterDate?.let { parts.add("after:$it") }
        parsed.beforeDate?.let { parts.add("before:$it") }
        if (parsed.freeText.isNotBlank()) parts.add(parsed.freeText)
        return parts.joinToString(" ")
    }

    fun toggleType(rawQuery: String, typeKey: String): String {
        val normalized = normalizeTypeToken(typeKey) ?: return rawQuery
        val current = parse(rawQuery)
        val nextTypes = current.types.toMutableSet()
        if (!nextTypes.add(normalized)) {
            nextTypes.remove(normalized)
        }
        return format(current.copy(types = nextTypes))
    }

    fun toggleFav(rawQuery: String): String {
        val current = parse(rawQuery)
        return format(current.copy(favOnly = !current.favOnly))
    }

    fun toggleLarge(rawQuery: String): String {
        val current = parse(rawQuery)
        return format(current.copy(largeOnly = !current.largeOnly))
    }

    fun toggleTag(rawQuery: String, tagName: String): String {
        val clean = tagName.trim()
        if (clean.isEmpty()) return rawQuery
        val current = parse(rawQuery)
        val nextTags = current.tags.toMutableList()
        val existingIdx = nextTags.indexOfFirst { it.equals(clean, ignoreCase = true) }
        if (existingIdx >= 0) {
            nextTags.removeAt(existingIdx)
        } else {
            nextTags.add(clean)
        }
        return format(current.copy(tags = nextTags))
    }

    fun toggleAfterDays(
        rawQuery: String,
        daysAgo: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val targetDate = dateDaysAgo(daysAgo, nowMillis)
        val current = parse(rawQuery)
        return if (current.afterDate == targetDate) {
            format(current.copy(afterDate = null, afterMillis = null))
        } else {
            format(
                current.copy(
                    afterDate = targetDate,
                    afterMillis = parseDateMillis(targetDate, endOfDay = false)
                )
            )
        }
    }

    fun clearStructuredFilters(rawQuery: String): String {
        return parse(rawQuery).freeText
    }

    fun dateDaysAgo(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(Locale.US).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun matchesItemType(item: VaultMediaItem, targetType: String): Boolean {
        return when (targetType) {
            TYPE_PHOTO -> item.mediaType == MediaType.PHOTO.name
            TYPE_VIDEO -> item.mediaType == MediaType.VIDEO.name
            TYPE_AUDIO -> item.mediaType == MediaType.AUDIO.name
            TYPE_DOC -> item.mediaType == MediaType.DOCUMENT.name ||
                item.mediaType == MediaType.OTHER.name ||
                item.fileName.endsWith(".pdf", ignoreCase = true)
            TYPE_NOTE -> item.mediaType == MediaType.NOTE.name
            else -> false
        }
    }

    private fun normalizeTypeToken(raw: String): String? {
        return when (raw.lowercase(Locale.US)) {
            "photo", "photos", "image", "images" -> TYPE_PHOTO
            "video", "videos" -> TYPE_VIDEO
            "audio", "music" -> TYPE_AUDIO
            "doc", "docs", "document", "documents", "pdf" -> TYPE_DOC
            "note", "notes" -> TYPE_NOTE
            else -> null
        }
    }

    private fun isTruthyToken(raw: String): Boolean {
        return raw.equals("true", ignoreCase = true) ||
            raw.equals("yes", ignoreCase = true) ||
            raw == "1"
    }

    private fun parseDateMillis(raw: String, endOfDay: Boolean): Long? {
        if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(raw)) return null
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = runCatching { fmt.parse(raw) }.getOrNull() ?: return null
        val cal = Calendar.getInstance(Locale.US).apply {
            time = parsed
            if (endOfDay) {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            } else {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
        return cal.timeInMillis
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlobalSearchFilterChipBar(
    query: String,
    parsed: ParsedGlobalSearchQuery,
    availableTags: List<String>,
    onQueryChange: (String) -> Unit
) {
    var showTagDrawer by remember { mutableStateOf(false) }
    val date7d = remember { GlobalSearchFilterBuilder.dateDaysAgo(7) }
    val date30d = remember { GlobalSearchFilterBuilder.dateDaysAgo(30) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuilderChip(
                selected = GlobalSearchFilterBuilder.TYPE_PHOTO in parsed.types,
                label = stringResource(R.string.search_chip_photos),
                icon = Icons.Default.Image,
                testTag = "search_chip_photo",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleType(query, GlobalSearchFilterBuilder.TYPE_PHOTO)) }
            )
            BuilderChip(
                selected = GlobalSearchFilterBuilder.TYPE_VIDEO in parsed.types,
                label = stringResource(R.string.search_chip_videos),
                icon = Icons.Default.Movie,
                testTag = "search_chip_video",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleType(query, GlobalSearchFilterBuilder.TYPE_VIDEO)) }
            )
            BuilderChip(
                selected = GlobalSearchFilterBuilder.TYPE_AUDIO in parsed.types,
                label = stringResource(R.string.search_chip_audio),
                icon = Icons.Default.Audiotrack,
                testTag = "search_chip_audio",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleType(query, GlobalSearchFilterBuilder.TYPE_AUDIO)) }
            )
            BuilderChip(
                selected = GlobalSearchFilterBuilder.TYPE_DOC in parsed.types,
                label = stringResource(R.string.search_chip_docs),
                icon = Icons.Default.Description,
                testTag = "search_chip_doc",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleType(query, GlobalSearchFilterBuilder.TYPE_DOC)) }
            )
            BuilderChip(
                selected = GlobalSearchFilterBuilder.TYPE_NOTE in parsed.types,
                label = stringResource(R.string.search_chip_notes),
                icon = Icons.Default.EditNote,
                testTag = "search_chip_note",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleType(query, GlobalSearchFilterBuilder.TYPE_NOTE)) }
            )
            BuilderChip(
                selected = parsed.favOnly,
                label = stringResource(R.string.search_chip_favorites),
                icon = Icons.Default.Favorite,
                testTag = "search_chip_fav",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleFav(query)) }
            )
            BuilderChip(
                selected = parsed.largeOnly,
                label = stringResource(R.string.search_chip_large),
                icon = Icons.Default.Storage,
                testTag = "search_chip_large",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleLarge(query)) }
            )
            BuilderChip(
                selected = parsed.afterDate == date7d,
                label = stringResource(R.string.search_chip_last_7d),
                icon = Icons.Default.CalendarMonth,
                testTag = "search_chip_7d",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleAfterDays(query, 7)) }
            )
            BuilderChip(
                selected = parsed.afterDate == date30d,
                label = stringResource(R.string.search_chip_last_30d),
                icon = Icons.Default.CalendarMonth,
                testTag = "search_chip_30d",
                onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleAfterDays(query, 30)) }
            )
            if (availableTags.isNotEmpty()) {
                BuilderChip(
                    selected = showTagDrawer || parsed.tags.isNotEmpty(),
                    label = if (parsed.tags.isEmpty()) {
                        stringResource(R.string.search_chip_tags)
                    } else {
                        stringResource(R.string.search_chip_tags_count, parsed.tags.size)
                    },
                    icon = Icons.AutoMirrored.Filled.Label,
                    testTag = "search_chip_tags_toggle",
                    onClick = { showTagDrawer = !showTagDrawer }
                )
            }
            if (parsed.hasStructuredOperators) {
                BuilderChip(
                    selected = false,
                    label = stringResource(R.string.search_chip_clear_filters),
                    icon = Icons.Default.ClearAll,
                    testTag = "search_chip_clear_filters",
                    onClick = { onQueryChange(GlobalSearchFilterBuilder.clearStructuredFilters(query)) }
                )
            }
        }

        AnimatedVisibility(visible = showTagDrawer && availableTags.isNotEmpty()) {
            Column {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableTags.take(12).forEach { tag ->
                        val active = parsed.tags.any { it.equals(tag, ignoreCase = true) }
                        BuilderChip(
                            selected = active,
                            label = tag,
                            icon = Icons.AutoMirrored.Filled.Label,
                            testTag = "search_chip_tag_${tag.lowercase(Locale.US).replace(' ', '_')}",
                            onClick = { onQueryChange(GlobalSearchFilterBuilder.toggleTag(query, tag)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuilderChip(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = {
            Haptics.tick()
            onClick()
        },
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        },
        label = { Text(label, fontSize = 12.sp) },
        colors = VaultThemeDefaults.filterChipColors(
            containerColor = VColor.Surface2,
            selectedContainerColor = VColor.AccentSolid,
            labelColor = VColor.TextSecondary,
            selectedLabelColor = onAccentSolid(),
            iconColor = VColor.AccentSolid,
            selectedIconColor = onAccentSolid()
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = VColor.Outline,
            selectedBorderColor = VColor.AccentSolid
        ),
        modifier = Modifier
            .heightIn(min = Dimens.Touch)
            .testTag(testTag)
    )
}
