package pro.adamzielonka.converter.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pro.adamzielonka.converter.AppViewModel
import pro.adamzielonka.converter.core.library.EntryKind
import pro.adamzielonka.converter.core.library.LibraryEntry
import pro.adamzielonka.converter.core.model.ConverterFileException
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.platform.FileResult
import pro.adamzielonka.converter.platform.rememberFileOpener
import pro.adamzielonka.converter.platform.rememberFileSaver
import pro.adamzielonka.converter.ui.components.AppIconButton
import pro.adamzielonka.converter.ui.components.CenteredContent
import pro.adamzielonka.converter.ui.components.ConfirmDialog
import pro.adamzielonka.converter.ui.components.ConverterBadge
import pro.adamzielonka.converter.ui.components.LocalSnackbar
import pro.adamzielonka.converter.ui.components.SectionTitle
import pro.adamzielonka.converter.ui.components.SubScreen
import pro.adamzielonka.converter.ui.icons.AppIcons

/** A question waiting for the user's confirmation. */
private sealed interface Question {
    data class Delete(val entry: LibraryEntry) : Question
    data class RestoreOriginal(val entry: LibraryEntry) : Question
    data object RestoreDefaults : Question
}

@Composable
fun LibraryScreen(viewModel: AppViewModel) {
    val strings = LocalStrings.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val language = viewModel.language
    var question by remember { mutableStateOf<Question?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var exportedName by remember { mutableStateOf("") }

    fun say(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }
    fun nameOf(entry: LibraryEntry) = entry.converter.name.get(language).ifEmpty { strings.unnamed }

    val openFile = rememberFileOpener { result ->
        when (result) {
            is FileResult.Text -> try {
                say(strings.imported(viewModel.importConverter(result.content)))
            } catch (exception: ConverterFileException) {
                say(strings.fileError(exception.error))
            }
            FileResult.Failed -> say(strings.fileUnreadable)
        }
    }
    val saveFile = rememberFileSaver { saved -> say(if (saved) strings.exported(exportedName) else strings.exportFailed) }

    SubScreen(
        title = strings.manageConverters,
        onBack = viewModel::back,
        backDescription = strings.back,
        actions = {
            AppIconButton(AppIcons.UploadFile, strings.importFromFile, openFile, Modifier.testTag("import"))
            Box {
                AppIconButton(AppIcons.MoreVert, strings.moreOptions, { menuOpen = true }, Modifier.testTag("library-menu"))
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    MenuItem(strings.restoreDefaults, AppIcons.RestartAlt, "restore-defaults") {
                        menuOpen = false
                        question = Question.RestoreDefaults
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.editConverter(null) },
                icon = { Icon(AppIcons.Add, contentDescription = null) },
                text = { Text(strings.newConverter) },
                modifier = Modifier.testTag("new-converter"),
            )
        },
    ) { padding ->
        CenteredContent(Modifier.padding(padding)) {
            val entries = viewModel.library.entries
            val list = rememberLazyListState()
            LazyColumn(
                state = list,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    EntryCard(
                        entry = entry,
                        name = nameOf(entry),
                        first = entry === entries.first(),
                        last = entry === entries.last(),
                        onEdit = { viewModel.editConverter(entry.id) },
                        onMove = {
                            // A list follows its first visible item by default; moving that item must not scroll the list away.
                            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
                            viewModel.moveConverter(entry.id, it)
                        },
                        onDuplicate = { viewModel.duplicateConverter(entry.id) },
                        onExport = {
                            viewModel.exportConverter(entry.id)?.let { (fileName, content) ->
                                exportedName = fileName
                                saveFile(fileName, content)
                            }
                        },
                        onRemove = {
                            when (entry.kind) {
                                EntryKind.BuiltIn -> viewModel.removeConverter(entry.id)
                                EntryKind.Modified -> question = Question.RestoreOriginal(entry)
                                EntryKind.Custom -> question = Question.Delete(entry)
                            }
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
                val hidden = viewModel.library.hiddenEntries
                if (hidden.isNotEmpty()) {
                    item(key = "\u0000hidden") { SectionTitle(strings.hiddenConverters, Modifier.animateItem()) }
                    items(hidden, key = { "hidden-${it.id}" }) { entry ->
                        Row(
                            Modifier.fillMaxWidth().padding(start = 12.dp).animateItem(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            ConverterBadge(entry.converter.definition.icon)
                            Text(nameOf(entry), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.restoreConverter(entry.id) }, modifier = Modifier.testTag("restore-${entry.id}")) {
                                Text(strings.restore)
                            }
                        }
                    }
                }
            }
        }
    }

    when (val current = question) {
        is Question.Delete -> ConfirmDialog(
            title = strings.deleteConverterTitle(nameOf(current.entry)),
            text = strings.deleteConverterText,
            confirmText = strings.delete,
            dismissText = strings.cancel,
            onConfirm = {
                viewModel.removeConverter(current.entry.id)
                question = null
            },
            onDismiss = { question = null },
        )
        is Question.RestoreOriginal -> ConfirmDialog(
            title = strings.restoreOriginalTitle(nameOf(current.entry)),
            text = strings.restoreOriginalText,
            confirmText = strings.restore,
            dismissText = strings.cancel,
            onConfirm = {
                viewModel.removeConverter(current.entry.id)
                question = null
            },
            onDismiss = { question = null },
        )
        Question.RestoreDefaults -> ConfirmDialog(
            title = strings.restoreDefaults + "?",
            text = strings.restoreDefaultsText,
            confirmText = strings.restore,
            dismissText = strings.cancel,
            onConfirm = {
                viewModel.restoreDefaults()
                question = null
            },
            onDismiss = { question = null },
        )
        null -> Unit
    }
}

@Composable
private fun EntryCard(
    entry: LibraryEntry,
    name: String,
    first: Boolean,
    last: Boolean,
    onEdit: () -> Unit,
    onMove: (offset: Int) -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    var menuOpen by remember { mutableStateOf(false) }
    val details = listOfNotNull(
        strings.unitCount(entry.converter.units.size),
        when (entry.kind) {
            EntryKind.BuiltIn -> null
            EntryKind.Modified -> strings.kindModified
            EntryKind.Custom -> strings.kindCustom
        },
    ).joinToString(" · ")

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().testTag("entry-${entry.id}"),
    ) {
        Row(
            Modifier.clickable(role = Role.Button, onClickLabel = strings.edit, onClick = onEdit).padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConverterBadge(entry.converter.definition.icon)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            AppIconButton(AppIcons.KeyboardArrowUp, "${strings.moveUp}: $name", { onMove(-1) }, Modifier.testTag("up-${entry.id}"), enabled = !first)
            AppIconButton(AppIcons.KeyboardArrowDown, "${strings.moveDown}: $name", { onMove(1) }, Modifier.testTag("down-${entry.id}"), enabled = !last)
            Box {
                AppIconButton(AppIcons.MoreVert, "${strings.moreOptions}: $name", { menuOpen = true }, Modifier.testTag("menu-${entry.id}"))
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    fun act(action: () -> Unit): () -> Unit = {
                        menuOpen = false
                        action()
                    }
                    MenuItem(strings.edit, AppIcons.Edit, "edit", act(onEdit))
                    MenuItem(strings.duplicate, AppIcons.FileCopy, "duplicate", act(onDuplicate))
                    MenuItem(strings.exportToFile, AppIcons.Download, "export", act(onExport))
                    when (entry.kind) {
                        EntryKind.BuiltIn -> MenuItem(strings.removeFromList, AppIcons.VisibilityOff, "remove", act(onRemove))
                        EntryKind.Modified -> MenuItem(strings.restoreOriginal, AppIcons.RestartAlt, "remove", act(onRemove))
                        EntryKind.Custom -> MenuItem(strings.delete, AppIcons.Delete, "remove", act(onRemove))
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    )
}
