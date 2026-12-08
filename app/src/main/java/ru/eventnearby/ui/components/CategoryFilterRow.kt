package ru.eventnearby.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.eventnearby.data.dto.CategoryDto
import ru.eventnearby.ui.theme.CategoryColors
import ru.eventnearby.ui.theme.CategoryIcons

@Composable
fun CategoryFilterRow(
    categories: List<CategoryDto>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    elevation: Dp = 0.dp
) {
    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Pill(
                label = "Все",
                color = MaterialTheme.colorScheme.primary,
                selected = selected.isEmpty(),
                icon = null,
                elevation = elevation,
                onClick = onClear
            )
        }
        items(categories, key = { it.id }) { category ->
            val color = CategoryColors.byHex(category.colorHex)
            Pill(
                label = category.name,
                color = color,
                selected = category.id in selected,
                icon = CategoryIcons.byIconName(category.iconName),
                elevation = elevation,
                onClick = { onToggle(category.id) }
            )
        }
    }
}

@Composable
private fun Pill(
    label: String,
    color: Color,
    selected: Boolean,
    icon: ImageVector?,
    elevation: Dp,
    onClick: () -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val shape = RoundedCornerShape(50)

    // Непрозрачный оттенок вместо color.copy(alpha = ...):
    // над картой полупрозрачный фон просвечивает и «тонет»
    val container = if (selected) lerp(surface, color, 0.20f) else surface

    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) lerp(surface, color, 0.85f)
            else lerp(surface, color, 0.35f)
        ),
        shadowElevation = elevation,
        tonalElevation = 0.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}