package com.example.ui.screens.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.Haptics

data class NoteTemplateSpec(
    val id: String,
    val titleRes: Int,
    val icon: ImageVector,
    val markdownBody: String
)

internal object NoteChecklistHelper {
    private val UNCHECKED_REGEX = Regex("""^\s*[-*]\s*\[\s]\s*""")
    private val CHECKED_REGEX = Regex("""^\s*[-*]\s*\[[xX]]\s*""")

    /** Returns Pair(completedCount, totalChecklistCount). */
    fun countProgress(markdown: String): Pair<Int, Int> {
        var done = 0
        var total = 0
        markdown.lineSequence().forEach { line ->
            when {
                CHECKED_REGEX.containsMatchIn(line) -> { done++; total++ }
                UNCHECKED_REGEX.containsMatchIn(line) -> total++
            }
        }
        return done to total
    }

    val TEMPLATES: List<NoteTemplateSpec> = listOf(
        NoteTemplateSpec(
            id = "checklist",
            titleRes = R.string.w4_note_tpl_checklist,
            icon = Icons.Default.CheckBox,
            markdownBody = "## Checklist\n- [ ] Priority task 1\n- [ ] Priority task 2\n- [ ] Follow up\n"
        ),
        NoteTemplateSpec(
            id = "meeting",
            titleRes = R.string.w4_note_tpl_meeting,
            icon = Icons.Default.Groups,
            markdownBody = "## Meeting Notes\n**Topic:** \n**Attendees:** \n\n### Key Points\n- \n\n### Action Items\n- [ ] \n"
        ),
        NoteTemplateSpec(
            id = "daily",
            titleRes = R.string.w4_note_tpl_daily,
            icon = Icons.Default.EditCalendar,
            markdownBody = "## Daily Log\n### Top 3 Priorities\n- [ ] \n- [ ] \n- [ ] \n\n### Notes\n- \n"
        ),
        NoteTemplateSpec(
            id = "packing",
            titleRes = R.string.w4_note_tpl_packing,
            icon = Icons.Default.Luggage,
            markdownBody = "## Trip Packing\n- [ ] Passport / ID\n- [ ] Phone charger & power bank\n- [ ] Toiletries\n- [ ] Clothes & shoes\n"
        ),
        NoteTemplateSpec(
            id = "shopping",
            titleRes = R.string.w4_note_tpl_shopping,
            icon = Icons.Default.ShoppingCart,
            markdownBody = "## Shopping List\n- [ ] Milk & eggs\n- [ ] Bread\n- [ ] Fruit & vegetables\n- [ ] Household essentials\n"
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteTemplatesSheet(
    onSelectTemplate: (NoteTemplateSpec) -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.w4_note_templates_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            NoteChecklistHelper.TEMPLATES.forEach { tpl ->
                Surface(
                    color = VColor.Surface2,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            Haptics.tick()
                            onSelectTemplate(tpl)
                        }
                        .testTag("w4_note_tpl_${tpl.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = tpl.icon,
                            contentDescription = null,
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(tpl.titleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = VColor.TextPrimary
                        )
                    }
                }
            }
        }
    }
}
