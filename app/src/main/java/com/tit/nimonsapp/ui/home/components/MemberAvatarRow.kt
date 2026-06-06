package com.tit.nimonsapp.ui.home.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tit.nimonsapp.ui.common.smallAvatar

@Composable
fun memberAvatarRow(
    familyName: String,
    labels: List<String>,
    maxVisible: Int = 4,
    isPinnedSection: Boolean = false,
    order: Int = -1,
) {
    val overflowBg = MaterialTheme.colorScheme.primaryContainer
    val overflowText = MaterialTheme.colorScheme.onPrimaryContainer

    Row(verticalAlignment = Alignment.CenterVertically) {
        val visible = labels.take(maxVisible)
        visible.forEachIndexed { index, label ->
            androidx.compose.foundation.layout.Box(
                modifier =
                    Modifier.semantics(mergeDescendants = true) {
                    },
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier =
                        Modifier.clearAndSetSemantics {
                            contentDescription =
                                "Member $label at position ${index + 1} in family ${
                                    if (order >= 0) order else ""
                                } $familyName${
                                    if (isPinnedSection) " in pinned section" else ""
                                }"
                        },
                ) {
                    smallAvatar(
                        label = label,
                        color = avatarColors[index % avatarColors.size],
                        overlapIndex = index,
                    )
                }
            }
        }

        val remaining = labels.size - visible.size
        if (remaining > 0) {
            smallAvatar(
                label = "+${minOf(remaining, 99)}",
                color = overflowBg,
                overlapIndex = visible.size,
                textColor = overflowText,
                modifier =
                    Modifier.clearAndSetSemantics {
                        contentDescription = "Plus ${minOf(remaining, 99)} more members in family ${
                            if (order >= 0) order else ""
                        } $familyName${
                            if (isPinnedSection) " in pinned section" else ""
                        }"
                    },
            )
        }

        Spacer(modifier = Modifier.width((visible.size * 22).dp))
    }
}

internal val avatarColors =
    listOf(
        Color(0xFF006064),
        Color(0xFFB71C1C),
        Color(0xFF1B5E20),
        Color(0xFFA63A13),
        Color(0xFFBF360C),
        Color(0xFF880E4F),
    )

internal fun initialsFromName(name: String): String =
    name
        .trim()
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .take(1)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }
