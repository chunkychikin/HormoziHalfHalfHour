package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.halfhalfhour.tracker.calc.CategoryColors
import app.halfhalfhour.tracker.calc.EditOptions
import app.halfhalfhour.tracker.data.MoveDirection
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import kotlinx.coroutines.launch

/** Which form is open on top of the list. */
private sealed interface Editing {
    data class NewAction(val categoryId: CategoryId) : Editing
    data class OneAction(val action: Action) : Editing
    data object NewCategory : Editing
    data class OneCategory(val category: Category) : Editing
}

/**
 * Add, rename, reorder, recolour, archive and restore the actions and categories offered when
 * logging (CAT-11..17). A full-screen dialog, so it can open over the logging sheet and closing
 * it returns to the same place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditOptionsScreen(data: TrackerData, controller: OptionsController, onClose: () -> Unit) {
    val content = remember(data) { EditOptions.content(data.categories, data.actions, data.blocks) }
    var editing by remember { mutableStateOf<Editing?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val show: (String?) -> Unit = { error -> if (error != null) scope.launch { snackbar.showSnackbar(error) } }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false)) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { TopAppBar(title = { Text("Edit options") }, actions = { TextButton(onClick = onClose) { Text("Done") } }) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 4.dp, bottom = 24.dp),
            ) {
                item(key = "help") {
                    Text(
                        "Tap a name to edit it. Use the arrows to change the order.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content.groups.forEachIndexed { ci, group ->
                    val category = group.category
                    item(key = "c${category.id.value}") {
                        Column(Modifier.animateItem().padding(top = 16.dp)) {
                            OptionRow(
                                name = category.name,
                                category = category,
                                isHeading = true,
                                canMoveUp = ci > 0,
                                canMoveDown = ci < content.groups.lastIndex,
                                onEdit = { editing = Editing.OneCategory(category) },
                                onMove = { show(controller.moveCategory(category, it)) },
                            )
                            HorizontalDivider()
                        }
                    }
                    group.actions.forEachIndexed { ai, action ->
                        item(key = "a${action.id.value}") {
                            OptionRow(
                                name = action.name,
                                category = null,
                                isHeading = false,
                                canMoveUp = ai > 0,
                                canMoveDown = ai < group.actions.lastIndex,
                                onEdit = { editing = Editing.OneAction(action) },
                                onMove = { show(controller.moveAction(action, it)) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    item(key = "n${category.id.value}") {
                        TextButton(
                            onClick = { editing = Editing.NewAction(category.id) },
                            modifier = Modifier.animateItem().padding(start = 14.dp).semantics { contentDescription = "Add action to ${category.name}" },
                        ) { Text("+ Add action") }
                    }
                }
                item(key = "new-category") {
                    OutlinedButton(onClick = { editing = Editing.NewCategory }, modifier = Modifier.padding(vertical = 16.dp)) { Text("+ Add category") }
                }
                if (content.archivedCategories.isNotEmpty() || content.archivedActions.isNotEmpty()) {
                    item(key = "archived") {
                        Column {
                            Text("Archived", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Not offered when logging. Past blocks still count.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(content.archivedCategories, key = { "xc${it.category.id.value}" }) { item ->
                    ArchivedRow(
                        "${item.category.name} (category)", item.canDelete,
                        onRestore = { show(controller.restoreCategory(item.category)) },
                        onDelete = { show(controller.deleteCategory(item.category)) },
                    )
                }
                items(content.archivedActions, key = { "xa${it.action.id.value}" }) { item ->
                    ArchivedRow(
                        item.action.name, item.canDelete,
                        onRestore = { show(controller.restoreAction(item.action)) },
                        onDelete = { show(controller.deleteAction(item.action)) },
                    )
                }
            }
        }

        val categories = content.groups.map { it.category }
        val close = { editing = null }
        when (val e = editing) {
            null -> Unit
            is Editing.NewAction -> ActionForm(null, e.categoryId, categories, controller, close)
            is Editing.OneAction -> ActionForm(e.action, e.action.categoryId, categories, controller, close)
            Editing.NewCategory -> CategoryForm(null, controller, close)
            is Editing.OneCategory -> CategoryForm(e.category, controller, close)
        }
    }
}

@Composable
private fun OptionRow(
    name: String,
    category: Category?,
    isHeading: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMove: (MoveDirection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClickLabel = "Edit $name", role = Role.Button, onClick = onEdit)
                .semantics { if (isHeading) heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (category != null) Box(Modifier.size(14.dp).background(categoryColors(category).fill, CircleShape))
            Spacer(Modifier.width(if (category != null) 12.dp else 26.dp))
            Text(name, style = if (isHeading) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
        }
        MoveButton("↑", "Move $name up", canMoveUp) { onMove(MoveDirection.UP) }
        MoveButton("↓", "Move $name down", canMoveDown) { onMove(MoveDirection.DOWN) }
    }
}

@Composable
private fun MoveButton(glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp).semantics { contentDescription = description }) {
        Text(glyph, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun ArchivedRow(name: String, canDelete: Boolean, onRestore: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (canDelete) {
            TextButton(onClick = onDelete, modifier = Modifier.semantics { contentDescription = "Delete $name" }) { Text("Delete") }
        }
        TextButton(onClick = onRestore, modifier = Modifier.semantics { contentDescription = "Restore $name" }) { Text("Restore") }
    }
}

@Composable
private fun ActionForm(
    action: Action?,
    initialCategory: CategoryId,
    categories: List<Category>,
    controller: OptionsController,
    onClose: () -> Unit,
) {
    var name by remember { mutableStateOf(action?.name.orEmpty()) }
    var categoryId by remember { mutableStateOf(initialCategory) }
    var isSleep by remember { mutableStateOf(action?.isSleep ?: false) }
    var menuOpen by remember { mutableStateOf(false) }

    OptionForm(
        title = if (action == null) "Add action" else "Edit action",
        name = name,
        onName = { name = it },
        onSave = {
            if (action == null) {
                controller.addAction(name, categoryId, isSleep)
            } else {
                controller.saveAction(action.copy(name = name, categoryId = categoryId, isSleep = isSleep))
            }
        },
        onArchive = action?.let { a -> { controller.archiveAction(a) } },
        onClose = onClose,
    ) {
        Box {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Category: ${categories.firstOrNull { it.id == categoryId }?.name.orEmpty()}  ▾")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                categories.forEach { c ->
                    DropdownMenuItem(text = { Text(c.name) }, onClick = { categoryId = c.id; menuOpen = false })
                }
            }
        }
        SwitchRow("Counts as sleep", isSleep) { isSleep = it }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryForm(category: Category?, controller: OptionsController, onClose: () -> Unit) {
    var name by remember { mutableStateOf(category?.name.orEmpty()) }
    var colorHex by remember { mutableStateOf(category?.colorHex ?: CategoryColors.CHOICES.first().hex) }
    var isLeak by remember { mutableStateOf(category?.isLeak ?: false) }

    OptionForm(
        title = if (category == null) "Add category" else "Edit category",
        name = name,
        onName = { name = it },
        onSave = {
            if (category == null) {
                controller.addCategory(name, colorHex, isLeak)
            } else {
                controller.saveCategory(category.copy(name = name, colorHex = colorHex, isLeak = isLeak))
            }
        },
        onArchive = category?.let { c -> { controller.archiveCategory(c) } },
        onClose = onClose,
    ) {
        Text("Colour", style = MaterialTheme.typography.labelLarge)
        FlowRow {
            CategoryColors.CHOICES.forEach { choice ->
                val selected = choice.hex.equals(colorHex, ignoreCase = true)
                val colors = categoryColors(choice.hex)
                Box(
                    Modifier.size(48.dp)
                        .selectable(selected = selected, role = Role.RadioButton) { colorHex = choice.hex }
                        .semantics { contentDescription = choice.name }
                        .padding(6.dp)
                        .background(colors.fill, CircleShape)
                        .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (selected) Text("✓", color = colors.text) }
            }
        }
        SwitchRow("Counts as a leak", isLeak) { isLeak = it }
    }
}

/** Name field, extra [fields], and Save, Cancel and Archive. Stays open with the reason if a change is refused. */
@Composable
private fun OptionForm(
    title: String,
    name: String,
    onName: (String) -> Unit,
    onSave: () -> String?,
    onArchive: (() -> String?)?,
    onClose: () -> Unit,
    fields: @Composable () -> Unit,
) {
    var error by remember { mutableStateOf<String?>(null) }
    fun finish(result: String?) {
        error = result
        if (result == null) onClose()
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { onName(it); error = null },
                    label = { Text("Name") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { message -> { Text(message) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                fields()
                if (onArchive != null) {
                    TextButton(onClick = { finish(onArchive()) }) { Text("Archive (keeps past blocks)") }
                }
            }
        },
        confirmButton = { TextButton(onClick = { finish(onSave()) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = null)
    }
}
