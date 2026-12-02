package com.kasirwarung.pos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kasirwarung.pos.service.AppThemeStyle
import com.kasirwarung.pos.ui.theme.LocalAppThemeStyle

/**
 * Kartu bergaya iOS terbaru — otomatis beradaptasi ke iOS Light, Frosted Blur,
 * Liquid Glass (specular rim & translucent sheen), atau iOS Dark.
 */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalAppThemeStyle.current
    val shape = RoundedCornerShape(20.dp)

    if (containerColor == null && style == AppThemeStyle.LIQUID_GLASS) {
        val glassBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.86f),
                Color.White.copy(alpha = 0.62f)
            )
        )
        val specularBorder = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.98f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.78f)
            )
        )
        val baseMod = modifier
            .clip(shape)
            .background(glassBrush)
            .border(width = 1.25.dp, brush = specularBorder, shape = shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }

        Column(modifier = baseMod, content = content)
        return
    }

    if (containerColor == null && style == AppThemeStyle.FROSTED_BLUR) {
        val frostedBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.88f))
        val frostedColor = Color.White.copy(alpha = 0.72f)
        if (onClick != null) {
            Surface(
                modifier = modifier,
                shape = shape,
                color = frostedColor,
                border = frostedBorder,
                onClick = onClick
            ) {
                Column(content = content)
            }
        } else {
            Surface(
                modifier = modifier,
                shape = shape,
                color = frostedColor,
                border = frostedBorder
            ) {
                Column(content = content)
            }
        }
        return
    }

    val resolvedColor = containerColor ?: MaterialTheme.colorScheme.surface
    val border = BorderStroke(
        width = 1.dp,
        color = if (containerColor != null && containerColor == MaterialTheme.colorScheme.primary) {
            Color.White.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    )

    if (onClick != null) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = resolvedColor,
            border = border,
            onClick = onClick
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = resolvedColor,
            border = border
        ) {
            Column(content = content)
        }
    }
}

/**
 * Kolom pencarian bersih dengan tombol hapus cepat.
 */
@Composable
fun CleanSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val style = LocalAppThemeStyle.current
    val fieldBg = when (style) {
        AppThemeStyle.FROSTED_BLUR -> Color.White.copy(alpha = 0.78f)
        AppThemeStyle.LIQUID_GLASS -> Color.White.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.surface
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus pencarian",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldBg,
            unfocusedContainerColor = fieldBg,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
    )
}

/**
 * Segmented control ala iOS terbaru untuk pilihan 2 opsi.
 */
@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalAppThemeStyle.current
    val trackColor = when (style) {
        AppThemeStyle.FROSTED_BLUR -> Color.White.copy(alpha = 0.48f)
        AppThemeStyle.LIQUID_GLASS -> Color.White.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val thumbColor = when (style) {
        AppThemeStyle.FROSTED_BLUR, AppThemeStyle.LIQUID_GLASS -> Color.White.copy(alpha = 0.94f)
        else -> MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = trackColor,
        border = if (style == AppThemeStyle.LIQUID_GLASS) {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.75f))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) thumbColor else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

/**
 * Empty state bersih untuk daftar kosong.
 */
@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
