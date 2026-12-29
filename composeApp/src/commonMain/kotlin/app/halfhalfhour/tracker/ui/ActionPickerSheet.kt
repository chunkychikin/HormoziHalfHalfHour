package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.calc.ActionPicker
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category

/**
 * Bottom sheet for choosing what a slot (or a range of slots) was spent on.
 * Order: same as previous, favourites, recent, then every category (LOG-05, LOG-06, LOG-07).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPickerSheet(
    data: TrackerData,
    title: String,
    previous: Action?,
    canClear: Boolean,
    onPick: (Action) -> Unit,
    onClear: () -> Unit,
    onToggleFavourite: (Action) -> Unit,
    onEditOptions: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val content = remember(data, query) { ActionPicker.content(data.actions, data.categories, data.blocks, query) }
    val categoryById = remember(data.categories) { data.categories.associateBy { it.id } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            item {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.size(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search actions") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (previous != null) {
                            OutlinedButton(onClick = { onPick(previous) }) { Text("Same as previous: ${previous.name}") }
                        }
                    }
                    if (canClear) {
                        TextButton(onClick = onClear) { Text("Clear") }
                    }
                    TextButton(onClick = onEditOptions) { Text("Edit options") }
                }
            }
            if (query.isNotBlank()) {
                if (content.results.isEmpty()) item { Text("No matching actions", Modifier.padding(vertical = 16.dp)) }
                items(content.results, key = { "r${it.id.value}" }) { a ->
                    ActionRow(a, categoryById[a.categoryId], onPick, onToggleFavourite)
                }
            } else {
                if (content.favourites.isNotEmpty()) item { ChipRow("Favourites", content.favourites, onPick) }
                if (content.recent.isNotEmpty()) item { ChipRow("Recent", content.recent, onPick) }
                content.groups.forEach { group ->
                    item(key = "c${group.category.id.value}") {
                        Text(
                            group.category.name,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                        )
                        HorizontalDivider()
                    }
                    items(group.actions, key = { "a${it.id.value}" }) { a ->
                        ActionRow(a, group.category, onPick, onToggleFavourite)
                    }
                }
            }
            item { Spacer(Modifier.size(24.dp)) }
        }
    }
}

@Composable
private fun ChipRow(label: String, actions: List<Action>, onPick: (Action) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            actions.forEach { a -> AssistChip(onClick = { onPick(a) }, label = { Text(a.name) }) }
        }
    }
}

@Composable
private fun ActionRow(action: Action, category: Category?, onPick: (Action) -> Unit, onToggleFavourite: (Action) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(action) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (category != null) {
            Box(Modifier.size(14.dp).background(categoryColors(category).fill, CircleShape))
            Spacer(Modifier.width(12.dp))
        }
        Text(action.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        val label = if (action.isFavourite) "Remove ${action.name} from favourites" else "Add ${action.name} to favourites"
        TextButton(
            onClick = { onToggleFavourite(action) },
            modifier = Modifier.semantics { contentDescription = label },
        ) { Text(if (action.isFavourite) "★" else "☆", style = MaterialTheme.typography.titleLarge) }
    }
}
