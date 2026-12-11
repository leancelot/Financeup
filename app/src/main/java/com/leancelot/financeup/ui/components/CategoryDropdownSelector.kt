package com.leancelot.financeup.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere

/**
 * Seletor suspenso de categorias com busca rápida e estética minimalista em vidro fosco.
 */
@Composable
fun CategoryDropdownSelector(
  categories: List<Category>,
  selectedCategoryId: Long?,
  onSelectCategory: (Long?) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
  includeAllOption: Boolean = false,
  allOptionLabel: String = "Todas as categorias",
  onCreateCategory: ((String) -> Unit)? = null,
  testTagPrefix: String = "category_dropdown",
) {
  val atmosphere = LocalSunsetAtmosphere.current
  var isOpen by remember { mutableStateOf(false) }
  var query by remember { mutableStateOf("") }

  val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
  val displayText = when {
    selectedCategory != null -> selectedCategory.name
    includeAllOption -> allOptionLabel
    else -> "Selecionar categoria"
  }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (!label.isNullOrBlank()) {
      Text(label, style = MaterialTheme.typography.titleSmall)
    }

    Surface(
      shape = RoundedCornerShape(8.dp),
      color = atmosphere.glassSurface,
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = BorderStroke(
        1.dp,
        Brush.verticalGradient(listOf(atmosphere.glassBorderTop, atmosphere.glassBorderBottom)),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .clip(RoundedCornerShape(8.dp))
        .clickable {
          query = ""
          isOpen = true
        }
        .testTag("${testTagPrefix}_trigger"),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
              if (selectedCategory != null) {
                Color(selectedCategory.colorHex).copy(alpha = if (atmosphere.isDark) 0.30f else 0.45f)
              } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
              },
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (selectedCategory != null) {
              categoryIconFor(selectedCategory.iconKey)
            } else {
              Icons.Rounded.Category
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp),
          )
        }

        Text(
          text = displayText,
          style = MaterialTheme.typography.bodyLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = "Abrir seletor de categorias",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  if (isOpen) {
    val normalizedQuery = query.trim().lowercase()
    val filteredCategories = remember(categories, normalizedQuery) {
      if (normalizedQuery.isEmpty()) categories
      else categories.filter { it.name.lowercase().contains(normalizedQuery) }
    }
    val hasExactMatch = categories.any { it.name.equals(query.trim(), ignoreCase = true) }

    Dialog(onDismissRequest = { isOpen = false }) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, atmosphere.glassBorderBottom),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Escolher categoria", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { isOpen = false }) {
              Icon(Icons.Rounded.Close, contentDescription = "Fechar seletor")
            }
          }

          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Buscar categoria...") },
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = atmosphere.glassElevated.copy(alpha = 0.65f),
              unfocusedContainerColor = atmosphere.glassSurface.copy(alpha = 0.55f),
              unfocusedBorderColor = atmosphere.glassBorderBottom,
              focusedTextColor = MaterialTheme.colorScheme.onSurface,
              unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
              focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("${testTagPrefix}_search"),
          )

          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (includeAllOption && (normalizedQuery.isEmpty() || allOptionLabel.lowercase().contains(normalizedQuery))) {
              item(key = "all_categories") {
                val isSelected = selectedCategoryId == null
                CategoryOptionRow(
                  name = allOptionLabel,
                  iconKey = "category",
                  badgeColor = MaterialTheme.colorScheme.primaryContainer,
                  selected = isSelected,
                  onClick = {
                    onSelectCategory(null)
                    isOpen = false
                  },
                )
              }
            }

            items(filteredCategories, key = { it.id }) { cat ->
              CategoryOptionRow(
                name = cat.name,
                iconKey = cat.iconKey,
                badgeColor = Color(cat.colorHex).copy(alpha = if (atmosphere.isDark) 0.30f else 0.52f),
                selected = selectedCategoryId == cat.id,
                onClick = {
                  onSelectCategory(cat.id)
                  isOpen = false
                },
                modifier = Modifier.testTag("${testTagPrefix}_item_${cat.id}"),
              )
            }

            if (onCreateCategory != null && query.trim().length >= 2 && !hasExactMatch) {
              item(key = "create_new") {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                  modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                      onCreateCategory(query.trim())
                      isOpen = false
                    },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      Icons.Rounded.Add,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                      text = "Criar \"${query.trim()}\"",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }
              }
            }

            if (filteredCategories.isEmpty() && (!includeAllOption || normalizedQuery.isNotEmpty()) && onCreateCategory == null) {
              item {
                Text(
                  text = "Nenhuma categoria encontrada.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CategoryOptionRow(
  name: String,
  iconKey: String,
  badgeColor: Color,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent,
    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
    modifier = modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 48.dp)
      .clip(RoundedCornerShape(8.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(badgeColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          categoryIconFor(iconKey),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(17.dp),
        )
      }
      Text(
        text = name,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (selected) {
        Icon(
          Icons.Rounded.Check,
          contentDescription = "Selecionada",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}
