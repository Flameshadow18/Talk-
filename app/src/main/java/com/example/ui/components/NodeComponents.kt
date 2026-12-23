package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SubNodeType
import com.example.ui.theme.BranchPalette
import com.example.ui.theme.BranchPaletteDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NodeIdeaColor
import com.example.ui.theme.NodeIdeaColorLight
import com.example.ui.theme.NodeMediaColor
import com.example.ui.theme.NodeMediaColorLight
import com.example.ui.theme.NodeVerseReadColor
import com.example.ui.theme.NodeVerseReadColorLight
import com.example.ui.theme.NodeVerseRefColor
import com.example.ui.theme.NodeVerseRefColorLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun branchColorForIndex(index: Int, isDark: Boolean = false): Color {
    val palette = if (isDark) BranchPaletteDark else BranchPalette
    return palette[((index % palette.size) + palette.size) % palette.size]
}

@Composable
fun themedBranchColorForIndex(index: Int): Color =
    branchColorForIndex(index = index, isDark = LocalIsDarkTheme.current)

fun SubNodeType.icon(): ImageVector = when (this) {
    SubNodeType.IDEA -> Icons.Rounded.Lightbulb
    SubNodeType.VERSE_READ -> Icons.Rounded.AutoStories
    SubNodeType.VERSE_REF -> Icons.Rounded.Bookmark
    SubNodeType.MEDIA -> Icons.Rounded.Image
}

fun SubNodeType.accentColor(isDark: Boolean = false): Color = when (this) {
    SubNodeType.IDEA -> if (isDark) NodeIdeaColor else NodeIdeaColorLight
    SubNodeType.VERSE_READ -> if (isDark) NodeVerseReadColor else NodeVerseReadColorLight
    SubNodeType.VERSE_REF -> if (isDark) NodeVerseRefColor else NodeVerseRefColorLight
    SubNodeType.MEDIA -> if (isDark) NodeMediaColor else NodeMediaColorLight
}

fun SubNodeType.labelFr(): String = when (this) {
    SubNodeType.IDEA -> "Idée clé"
    SubNodeType.VERSE_READ -> "Verset à LIRE"
    SubNodeType.VERSE_REF -> "Verset réf."
    SubNodeType.MEDIA -> "Illustration / Média"
}

@Composable
fun SubNodeTypeChip(
    type: SubNodeType,
    reference: String = "",
    fontSize: TextUnit = 11.sp,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val accent = type.accentColor(isDark)
    val badgeText = when (type) {
        SubNodeType.VERSE_READ -> if (reference.isNotBlank()) "LIRE • $reference" else "LIRE"
        SubNodeType.VERSE_REF -> reference.ifBlank { "Référence" }
        SubNodeType.MEDIA -> reference.ifBlank { "Média" }
        SubNodeType.IDEA -> "Idée clé"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = type.icon(),
                contentDescription = type.labelFr(),
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = fontSize,
                    fontWeight = if (type == SubNodeType.VERSE_READ) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = accent
            )
        }
    }
}

fun formatDurationTimer(totalSeconds: Long): String {
    val negative = totalSeconds < 0
    val absSec = abs(totalSeconds)
    val mins = absSec / 60
    val secs = absSec % 60
    val formatted = "%02d:%02d".format(mins, secs)
    return if (negative) "-$formatted" else formatted
}

fun formatRelativeDateFr(timestamp: Long): String {
    val formatter = SimpleDateFormat("d MMM yyyy • HH:mm", Locale.FRENCH)
    return formatter.format(Date(timestamp))
}
