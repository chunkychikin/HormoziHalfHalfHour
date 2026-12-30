package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import app.halfhalfhour.tracker.calc.CategoryColors
import app.halfhalfhour.tracker.calc.EditOptions
import app.halfhalfhour.tracker.calc.Format
import app.halfhalfhour.tracker.calc.Removal
import app.halfhalfhour.tracker.model.Action
import app.halfhalfhour.tracker.model.Category
import app.halfhalfhour.tracker.model.CategoryId
import kotlinx.coroutines.launch

/** Above this luminance a black tick has more contrast than a white one. */
private const val TICK_FLIP_LUMINANCE = 0.18f

/** An item swiped away, waiting for the confirmation. */
private data class Removing(val name: String, val removal: Removal, val delete: () -> String?, val archive: () -> String?, val restore: () -> String?)

/** Which form is open on top of the list. */
private sealed interface Editing {
    data class NewAction(val categoryId: CategoryId) : Editing
    data class OneAction(val action: Action) : Editing
    data object NewCategory : Editing
    data class OneCategory(val category: Category) : Editing
}

/**
 * Add, rename, reorder, recolour, archive and restore the actions and categories offered when
 * logging (CAT-11..21). A full-screen dialog, so it can open over the logging sheet and closing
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
    val archived: (String, () -> String?) -> Unit = { name, restore ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar("$name archived", actionLabel = "Undo", duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) show(restore())
        }
    }
    var removing by remember { mutableStateOf<Removing?>(null) }
    val removeAction: (Action) -> Unit = { a ->
        removing = Removing(
            a.name, EditOptions.removal(a, data.blocks),
            { controller.deleteAction(a) }, { controller.archiveAction(a) }, { controller.restoreAction(a) },
        )
    }
    val removeCategory: (Category) -> Unit = { c ->
        removing = Removing(
            c.name, EditOptions.removal(c, data.actions, data.blocks),
            { controller.deleteCategory(c) }, { controller.archiveCategory(c) }, { controller.restoreCategory(c) },
        )
    }
    val listState = rememberLazyListState()
    val reorder = remember { ReorderState(listState) }
    val edgeStep = with(LocalDensity.current) { 8.dp.toPx() }
    LaunchedEffect(Unit) { reorder.scrollAtEdges(edgeStep) }
    // The saved order has arrived, so the order held during the drag is no longer needed.
    LaunchedEffect(data) { if (reorder.drag?.dropped == true) reorder.finish() }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false)) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { TopAppBar(title = { Text(EDIT_ACTIONS) }, actions = { TextButton(onClick = onClose) { Text("Done") } }) },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 4.dp, bottom = 24.dp),
            ) {
                item(key = "hint") {
                    Text(
                        "Swipe a row left to delete it.",
                        Modifier.padding(bottom = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content.groups.forEachIndexed { ci, group ->
                    val category = group.category
                    item(key = "c${category.id.value}") {
                        Column(Modifier.animateItem().padding(top = if (ci == 0) 0.dp else 16.dp)) {
                            OptionRow(
                                name = category.name,
                                category = category,
                                index = ci,
                                count = content.groups.size,
                                onEdit = { editing = Editing.OneCategory(category) },
                                onMove = { show(controller.moveCategory(category, it)) },
                                onRemove = { removeCategory(category) },
                            )
                            HorizontalDivider(Modifier.padding(end = 12.dp))
                        }
                    }
                    val byKey = group.actions.associateBy { "a${it.id.value}" }
                    val saved = byKey.keys.toList()
                    val shown = reorder.drag?.order?.takeIf { it.toSet() == byKey.keys } ?: saved
                    shown.forEachIndexed { ai, key ->
                        val action = byKey.getValue(key)
                        item(key = key) {
                            val isDragged = reorder.drag?.let { it.key == key && !it.dropped } == true
                            OptionRow(
                                name = action.name,
                                category = null,
                                index = ai,
                                count = shown.size,
                                onEdit = { editing = Editing.OneAction(action) },
                                onMove = { show(controller.moveAction(action, it)) },
                                onRemove = { removeAction(action) },
                                drag = DragCallbacks(
                                    onStart = { reorder.start(key, saved) },
                                    onDrag = reorder::dragBy,
                                    onDrop = {
                                        reorder.drop(saved)?.let { to ->
                                            controller.moveAction(action, to)?.let { reorder.finish(); show(it) }
                                        }
                                    },
                                ),
                                isLifted = isDragged,
                                modifier = if (isDragged) {
                                    Modifier.zIndex(1f).graphicsLayer { translationY = reorder.offsetY }
                                } else {
                                    Modifier.animateItem()
                                },
                            )
                        }
                    }
                    item(key = "n${category.id.value}") {
                        TextButton(
                            onClick = { editing = Editing.NewAction(category.id) },
                            modifier = Modifier.animateItem().padding(start = 14.dp).semantics { contentDescription = "Add action to ${category.name}" },
                        ) { IconLabel(Icons.Plus, "Add action") }
                    }
                }
                item(key = "new-category") {
                    OutlinedButton(onClick = { editing = Editing.NewCategory }, modifier = Modifier.padding(vertical = 16.dp)) { IconLabel(Icons.Plus, "Add category") }
                }
                if (content.archivedCategories.isNotEmpty() || content.archivedActions.isNotEmpty()) {
                    item(key = "archived") {
                        Column {
                            Text("Archived", Modifier.semantics { heading() }, style = sectionStyle())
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

        removing?.let { r ->
            RemoveDialog(r, onClose = { removing = null }) { undoable ->
                val error = if (undoable) r.archive() else r.delete()
                removing = null
                when {
                    error != null -> show(error)
                    undoable -> archived(r.name, r.restore)
                    else -> show("${r.name} deleted")
                }
            }
        }
        val categories = content.groups.map { it.category }
        val close = { editing = null }
        when (val e = editing) {
            null -> Unit
            is Editing.NewAction -> ActionForm(null, e.categoryId, categories, controller, archived, close)
            is Editing.OneAction -> ActionForm(e.action, e.action.categoryId, categories, controller, archived, close)
            Editing.NewCategory -> CategoryForm(null, controller, archived, close)
            is Editing.OneCategory -> CategoryForm(e.category, controller, archived, close)
        }
    }
}

/** Confirms a swipe (CAT-21). Items with logged time are archived, so the history behind the charts stays. */
@Composable
private fun RemoveDialog(r: Removing, onClose: () -> Unit, onConfirm: (undoable: Boolean) -> Unit) {
    val archive = r.removal as? Removal.Archive
    val text = when {
        archive == null -> "It has never been used, so nothing else changes. This can't be undone."
        archive.hours > 0.0 -> "It has ${Format.hours(archive.hours)} logged. It will go from your list, but the logged time stays in your dashboard. You can bring it back from Archived."
        else -> "It will go from your list with its actions. You can bring it back from Archived."
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (archive == null) "Delete ${r.name}?" else "Remove ${r.name}?") },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = { onConfirm(archive != null) },
                colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError),
            ) { Text(if (archive == null) "Delete" else "Remove") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

private class DragCallbacks(val onStart: () -> Unit, val onDrag: (Float) -> Unit, val onDrop: () -> Unit)

@Composable
private fun IconLabel(icon: ImageVector, text: String) {
    Icon(icon, contentDescription = null, Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(text)
}

/** One category (with [category] set) or action. Tap to edit, swipe left to delete; the button at the end reorders. */
@Composable
private fun OptionRow(
    name: String,
    category: Category?,
    index: Int,
    count: Int,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    drag: DragCallbacks? = null,
    isLifted: Boolean = false,
) {
    val swipe = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    val rowColor = if (isLifted) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.background
    SwipeToDismissBox(
        state = swipe,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        // The row slides back at once; the confirmation decides what happens to it.
        onDismiss = { onRemove(); scope.launch { swipe.reset() } },
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) { Icon(Icons.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer) }
        },
    ) {
        Row(Modifier.fillMaxWidth().background(rowColor), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClickLabel = "Edit $name", role = Role.Button, onClick = onEdit)
                    .semantics {
                        if (category != null) heading()
                        customActions = listOf(CustomAccessibilityAction("Delete $name") { onRemove(); true })
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (category != null) CategoryDot(category)
                Spacer(Modifier.width(if (category != null) 12.dp else 26.dp))
                Text(name, Modifier.weight(1f), style = if (category != null) sectionStyle() else MaterialTheme.typography.bodyLarge)
                Icon(Icons.Edit, contentDescription = null, Modifier.padding(horizontal = 12.dp).size(20.dp), tint = MaterialTheme.colorScheme.primary)
            }
            ReorderButton(name, index, count, onMove, drag)
        }
    }
}

/** Tap for a menu of moves, or drag when [drag] is given. The menu means dragging is never required (SC 2.5.7). */
@Composable
private fun ReorderButton(name: String, index: Int, count: Int, onMove: (Int) -> Unit, drag: DragCallbacks?) {
    var menuOpen by remember { mutableStateOf(false) }
    val callbacks by rememberUpdatedState(drag)
    val dragModifier = if (drag == null) Modifier else Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { callbacks?.onStart?.invoke() },
            onDragEnd = { callbacks?.onDrop?.invoke() },
            onDragCancel = { callbacks?.onDrop?.invoke() },
        ) { change, amount ->
            change.consume()
            callbacks?.onDrag?.invoke(amount.y)
        }
    }
    Box(dragModifier) {
        IconButton(onClick = { menuOpen = true }, enabled = count > 1) {
            Icon(if (drag == null) Icons.Swap else Icons.DragHandle, contentDescription = "Reorder $name")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            listOf("Move to top" to 0, "Move up" to index - 1, "Move down" to index + 1, "Move to bottom" to count - 1).forEach { (label, to) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    enabled = to != index && to in 0 until count,
                    onClick = { menuOpen = false; onMove(to) },
                )
            }
        }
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
    onArchived: (String, () -> String?) -> Unit,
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
        onArchive = action?.let { a ->
            { controller.archiveAction(a) ?: null.also { onArchived(a.name) { controller.restoreAction(a) } } }
        },
        onClose = onClose,
    ) {
        Box {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Category: ${categories.firstOrNull { it.id == categoryId }?.name.orEmpty()}", Modifier.weight(1f))
                Icon(Icons.Down, contentDescription = null, Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                categories.forEach { c ->
                    DropdownMenuItem(text = { Text(c.name) }, onClick = { categoryId = c.id; menuOpen = false })
                }
            }
        }
        SwitchRow("Counts as sleep", "Used for the sleep figures on the Dashboard.", isSleep) { isSleep = it }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryForm(
    category: Category?,
    controller: OptionsController,
    onArchived: (String, () -> String?) -> Unit,
    onClose: () -> Unit,
) {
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
        onArchive = category?.let { c ->
            { controller.archiveCategory(c) ?: null.also { onArchived(c.name) { controller.restoreCategory(c) } } }
        },
        onClose = onClose,
    ) {
        Text("Colour", style = MaterialTheme.typography.labelLarge)
        FlowRow {
            CategoryColors.CHOICES.forEach { choice ->
                val selected = choice.hex.equals(colorHex, ignoreCase = true)
                val fill = chartColor(choice.chart)
                Box(
                    Modifier.size(48.dp)
                        .clip(CircleShape)
                        .selectable(selected = selected, role = Role.RadioButton) { colorHex = choice.hex }
                        .semantics { contentDescription = choice.name }
                        .padding(6.dp)
                        .border(if (selected) 2.dp else 0.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .background(fill, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(Icons.Check, contentDescription = null, Modifier.size(18.dp), tint = if (fill.luminance() > TICK_FLIP_LUMINANCE) Color.Black else Color.White)
                    }
                }
            }
        }
        SwitchRow("Counts as a leak", "Leaks are time you want to cut down. The Dashboard totals them.", isLeak) { isLeak = it }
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
                    HorizontalDivider()
                    Column {
                        TextButton(
                            onClick = { finish(onArchive()) },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            contentPadding = PaddingValues(0.dp),
                        ) { Text("Archive") }
                        Text(
                            "Hides it when logging and keeps past blocks. You can restore it from Archived, at the end of the list.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { finish(onSave()) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
private fun SwitchRow(label: String, help: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(help, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
