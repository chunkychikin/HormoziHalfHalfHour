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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.halfhalfhour.tracker.calc.ActionPicker
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category

/** From this text size the repeat and edit buttons no longer fit side by side. */
private const val STACK_FONT_SCALE = 1.5f

/**
 * Bottom sheet for choosing what a slot (or a range of slots) was spent on. Favourites and every
 * category scroll; recent actions and the repeat button stay at the bottom, within thumb reach
 * (LOG-05, LOG-06, LOG-07, LOG-11). [time] says which time is being logged.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPickerSheet(
    data: TrackerData,
    time: String,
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
    val content = remember(data, query, previous) {
        ActionPicker.content(data.actions, data.categories, data.blocks, query, repeat = previous?.id)
    }
    val categoryById = remember(data.categories) { data.categories.associateBy { it.id } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                    Text("What were you doing?", style = MaterialTheme.typography.titleLarge)
                    Text(time, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (canClear) TextButton(onClick = onClear) { Text("Clear") }
                IconButton(onClick = onDismiss) { Icon(Icons.Close, contentDescription = "Close") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search actions") },
                leadingIcon = { Icon(Icons.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(start = 16.dp, end = 4.dp)) {
                if (query.isNotBlank()) {
                    if (content.results.isEmpty()) item { Text("No matching actions", Modifier.padding(vertical = 16.dp)) }
                    items(content.results, key = { "r${it.id.value}" }) { a ->
                        ActionRow(a, categoryById[a.categoryId], onPick, onToggleFavourite)
                    }
                } else {
                    item(key = "favourites") {
                        if (content.favourites.isNotEmpty()) {
                            ChipRow("Favourites", content.favourites, onPick)
                        } else {
                            Text(
                                "Tap a star to keep an action at the top.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    content.groups.forEach { group ->
                        item(key = "c${group.category.id.value}") {
                            Column(Modifier.padding(top = 16.dp, end = 12.dp)) {
                                Text(
                                    group.category.name,
                                    style = sectionStyle(),
                                    modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
                                )
                                HorizontalDivider()
                            }
                        }
                        items(group.actions, key = { "a${it.id.value}" }) { a ->
                            ActionRow(a, group.category, onPick, onToggleFavourite)
                        }
                    }
                }
                item { Spacer(Modifier.size(16.dp)) }
            }
            if (query.isBlank()) {
                HorizontalDivider()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    if (content.recent.isNotEmpty()) ChipRow("Recent", content.recent, onPick)
                    val repeatButton: @Composable (Modifier) -> Unit = { modifier ->
                        if (previous != null) {
                            FilledTonalButton(
                                onClick = { onPick(previous) },
                                modifier = modifier,
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            ) {
                                Icon(Icons.Repeat, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                Text("Repeat: ${previous.name}")
                            }
                        }
                    }
                    val editButton: @Composable () -> Unit = { TextButton(onClick = onEditOptions) { Text(EDIT_ACTIONS) } }
                    if (LocalDensity.current.fontScale < STACK_FONT_SCALE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { repeatButton(Modifier) }
                            editButton()
                        }
                    } else {
                        repeatButton(Modifier.fillMaxWidth())
                        editButton()
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipRow(label: String, actions: List<Action>, onPick: (Action) -> Unit) {
    Column {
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
            CategoryDot(category)
            Spacer(Modifier.width(12.dp))
        }
        Text(action.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = { onToggleFavourite(action) }) {
            Icon(
                if (action.isFavourite) Icons.StarFilled else Icons.Star,
                contentDescription = if (action.isFavourite) "Remove ${action.name} from favourites" else "Add ${action.name} to favourites",
                tint = if (action.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
