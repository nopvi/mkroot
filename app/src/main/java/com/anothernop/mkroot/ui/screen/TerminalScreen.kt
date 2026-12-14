package com.anothernop.mkroot.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anothernop.mkroot.R
import com.anothernop.mkroot.data.DistroCatalog
import com.anothernop.mkroot.data.TerminalSession
import com.anothernop.mkroot.data.computeTypedEdit
import com.anothernop.mkroot.ui.MikarootViewModel
import com.anothernop.mkroot.ui.theme.tokens.FolkDimens
import com.anothernop.mkroot.ui.theme.tokens.FolkShape
import com.anothernop.mkroot.ui.theme.tokens.FolkTheme
import com.anothernop.mkroot.ui.theme.tokens.FolkType

private val TerminalBg = Color(0xFF0B100C)
private val TerminalFg = Color(0xFFB9F5C8)

@OptIn(
    ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun TerminalScreen(
    vm: MikarootViewModel,
    onBackHome: () -> Unit,
    onOpenDistros: () -> Unit,
) {
    val context = LocalContext.current
    val sessions by vm.terminalSessions.sessions.collectAsState()
    val selectedId by vm.terminalSessions.selectedId.collectAsState()
    val installed by vm.installed.collectAsState()
    val installedList = DistroCatalog.all.filter { installed[it.id]?.installed == true }

    val session = sessions.firstOrNull { it.id == selectedId } ?: sessions.firstOrNull()
    var output by remember(session?.id) { mutableStateOf("") }
    var running by remember(session?.id) { mutableStateOf(false) }
    LaunchedEffect(session?.id) {
        val s = session ?: return@LaunchedEffect
        s.output.collect { output = it }
    }
    LaunchedEffect(session?.id) {
        val s = session ?: return@LaunchedEffect
        s.running.collect { running = it }
    }
    var sessionName by remember(session?.id) { mutableStateOf(session?.name?.value ?: "Terminal") }
    LaunchedEffect(session?.id) {
        val s = session ?: return@LaunchedEffect
        s.name.collect { sessionName = it }
    }

    var lineBuffer by remember(session?.id) { mutableStateOf(TextFieldValue("")) }
    var ctrlSticky by remember { mutableStateOf(false) }
    var altSticky by remember { mutableStateOf(false) }
    var extraExpanded by remember { mutableStateOf(false) }
    var fontSize by remember { mutableFloatStateOf(vm.prefs.terminalFontSize) }
    var drawerOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<TerminalSession?>(null) }
    var renameText by remember { mutableStateOf("") }

    val scroll = rememberScrollState()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.isImeVisible
    val retrying by vm.retryingNetwork.collectAsState()
    val noDistroMsg = stringResource(R.string.no_distro_installed_msg)
    val clipboardEmptyMsg = stringResource(R.string.clipboard_empty)
    val outputCopiedMsg = stringResource(R.string.output_copied_msg)

    LaunchedEffect(session?.id, output.length) {
        if (scroll.maxValue - scroll.value < 400) {
            scroll.animateScrollTo(scroll.maxValue)
        }
    }

    var fetchEvent by remember(session?.id) { mutableStateOf(0L) }
    LaunchedEffect(session?.id) {
        session?.fetchFailedEvent?.collect { fetchEvent = it }
    }
    var dismissedFetchEvent by remember(session?.id) { mutableStateOf(-1L) }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    fun setFontSize(value: Float) {
        fontSize = value.coerceIn(9f, 22f)
        vm.prefs.terminalFontSize = fontSize
    }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val adaptiveFontSize = remember(fontSize, configuration.screenWidthDp, density.fontScale) {
        var v = fontSize / density.fontScale.coerceAtLeast(1f)
        if (configuration.screenWidthDp < 360) v *= 0.88f
        if (configuration.screenWidthDp < 320) v *= 0.85f
        v.coerceIn(8f, 20f)
    }
    val adaptiveDrawerWidth = (configuration.screenWidthDp.dp * 0.85f).coerceIn(220.dp, 304.dp)

    fun applySticky(payload: String): String {
        var out = payload
        if (ctrlSticky && payload.isNotEmpty()) {
            val c = payload.first().uppercaseChar()
            if (c in 'A'..'Z' || c in '@'..'_') {
                out = (c.code - 'A'.code + 1).toChar().toString() + payload.drop(1)
            }
            ctrlSticky = false
        }
        if (altSticky) {
            out = "\u001B" + out
            altSticky = false
        }
        return out
    }

    fun sendKey(raw: String) {
        val s = session ?: return
        s.sendRaw(applySticky(raw))
    }

    fun submitLine() {
        val s = session ?: return
        if (lineBuffer.text.isNotBlank()) s.lastCommand = lineBuffer.text.trim()
        s.sendRaw("\n")
        lineBuffer = TextFieldValue("")
        ctrlSticky = false
        altSticky = false
    }

    fun typeDirect(text: String) {
        val s = session ?: return
        if (text.isEmpty()) return
        val parts = text.split("\n")
        parts.forEachIndexed { index, part ->
            if (part.isNotEmpty()) {
                s.sendRaw(applySticky(part))
            }
            if (index < parts.lastIndex) submitLine()
        }
    }

    fun backspaceDirect(count: Int = 1) {
        val s = session ?: return
        if (lineBuffer.text.isEmpty()) return
        val n = minOf(count, lineBuffer.text.length)
        s.sendRaw("\u007F".repeat(n))
        val remaining = lineBuffer.text.dropLast(n)
        lineBuffer = TextFieldValue(remaining, selection = TextRange(remaining.length))
    }

    fun handleTypedEdit(newValue: TextFieldValue) {
        val edit = computeTypedEdit(lineBuffer.text, newValue.text)
        if (edit.deletes > 0) {
            session?.sendRaw("\u007F".repeat(edit.deletes))
        }
        if (edit.insert.isNotEmpty()) typeDirect(edit.insert)
        lineBuffer = TextFieldValue(newValue.text, selection = TextRange(newValue.text.length))
    }

    LaunchedEffect(session?.id, running) {
        if (running) runCatching { focusRequester.requestFocus() }
    }

    fun pasteFromClipboard() {
        val text = readClipboardText(context)
        if (!text.isNullOrBlank()) {
            ctrlSticky = false
            altSticky = false
            typeDirect(text)
            val lastLine = text.substringAfterLast('\n')
            lineBuffer = TextFieldValue(
                if ('\n' in text) lastLine else lineBuffer.text + lastLine,
                selection = TextRange((if ('\n' in text) lastLine else lineBuffer.text + lastLine).length),
            )
        } else {
            vm.showMessage(clipboardEmptyMsg)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size8, vertical = FolkDimens.Size4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { drawerOpen = true }) { Icon(Icons.Filled.Menu, stringResource(R.string.side_panel_desc)) }
                Column(Modifier.weight(1f)) {
                    Text(
                        session?.let { sessionName } ?: "Terminal",
                        style = FolkType.Title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = {
                        if (installedList.isEmpty()) {
                            vm.showMessage(noDistroMsg)
                        } else {
                            drawerOpen = true
                        }
                    },
                ) {
                    Icon(Icons.Filled.Add, stringResource(R.string.new_session_desc))
                }
                IconButton(onClick = onBackHome) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.nav_home)) }
            }

            if (fetchEvent > 0 && fetchEvent != dismissedFetchEvent && session != null) {
                Surface(
                    shape = FolkShape.Corner20,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = FolkDimens.Size12, vertical = FolkDimens.Size4),
                ) {
                    Row(
                        Modifier.padding(horizontal = FolkDimens.Size12, vertical = FolkDimens.Size8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Warning, null, Modifier.size(FolkDimens.Size18))
                        Spacer(Modifier.width(FolkDimens.Size8))
                        Text(
                            stringResource(R.string.package_failed_banner),
                            style = FolkType.Caption,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TextButton(
                            enabled = !retrying,
                            onClick = {
                                dismissedFetchEvent = fetchEvent
                                session?.let { vm.fixNetworkAndRetry(it) }
                            },
                        ) {
                            Text(if (retrying) "…" else stringResource(R.string.fix_btn))
                        }
                        IconButton(onClick = { dismissedFetchEvent = fetchEvent }, modifier = Modifier.size(FolkDimens.Size32)) {
                            Icon(Icons.Filled.Close, stringResource(R.string.dismiss_desc), Modifier.size(FolkDimens.Size18))
                        }
                    }
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = FolkDimens.Size8)
                    .clip(FolkShape.Corner20)
                    .background(TerminalBg)
                    .border(FolkDimens.Size1, MaterialTheme.colorScheme.outlineVariant, FolkShape.Corner20)
                    .pointerInput(session?.id) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) setFontSize(fontSize * zoom)
                        }
                    }
                    .pointerInput(session?.id) {
                        detectTapGestures(onTap = { runCatching { focusRequester.requestFocus() } })
                    }
                    .padding(FolkDimens.Size12),
            ) {
                if (session == null) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            stringResource(R.string.no_sessions_yet),
                            style = FolkType.Summary,
                            color = TerminalFg,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.height(FolkDimens.Size16))
                        Surface(
                            shape = FolkShape.CornerFull,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { drawerOpen = true },
                        ) {
                            Text(
                                stringResource(R.string.open_panel_btn), Modifier.padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size10),
                                color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else {
                    SelectionContainer {
                        val shown = output.takeLast(120_000) + if (running) "▌" else ""
                        Text(
                            text = shown.ifBlank { " " },
                            color = TerminalFg,
                            fontFamily = FontFamily.Monospace,
                            fontSize = adaptiveFontSize.sp,
                            lineHeight = (adaptiveFontSize * 1.35f).sp,
                            modifier = Modifier.fillMaxSize().verticalScroll(scroll),
                        )
                    }
                    BasicTextField(
                        value = lineBuffer,
                        onValueChange = { if (running) handleTypedEdit(it) },
                        enabled = running,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                        cursorBrush = SolidColor(Color.Transparent),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(onSend = { if (running) submitLine() }),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(FolkDimens.Size2)
                            .focusRequester(focusRequester),
                    )
                }
            }

            Surface(
                color = FolkTheme.palette.groupedSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = FolkDimens.Size8, vertical = FolkDimens.Size6)) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size6),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExtraKey("ESC") { sendKey("\u001B") }
                        ExtraKey("TAB") { sendKey("\t") }
                        ExtraKey("CTRL", active = ctrlSticky) { ctrlSticky = !ctrlSticky }
                        ExtraKey("ALT", active = altSticky) { altSticky = !altSticky }
                        ExtraKey("↑") { sendKey("\u001B[A") }
                        ExtraKey("↓") { sendKey("\u001B[B") }
                        ExtraKey("←") { sendKey("\u001B[D") }
                        ExtraKey("→") { sendKey("\u001B[C") }
                        ExtraKey("ENTER") { sendKey("\n") }
                        ExtraKey(if (extraExpanded) "⌃" else "⌄") { extraExpanded = !extraExpanded }
                    }
                    if (extraExpanded) {
                        Spacer(Modifier.height(FolkDimens.Size6))
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size6),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExtraKey("HOME") { sendKey("\u001B[H") }
                            ExtraKey("END") { sendKey("\u001B[F") }
                            ExtraKey("PGUP") { sendKey("\u001B[5~") }
                            ExtraKey("PGDN") { sendKey("\u001B[6~") }
                            ExtraKey("DEL") { sendKey("\u001B[3~") }
                            ExtraKey("BKSP") { backspaceDirect() }
                            listOf("/", "-", "|", "\\", "$", ">", "<", ";", ":", "~", "!", "=", "+").forEach { symbol ->
                                ExtraKey(symbol) { sendKey(symbol) }
                            }
                        }
                    }
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(FolkDimens.Size24)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        if (dragAmount > 0f) {
                            change.consume()
                            drawerOpen = true
                        }
                    }
                },
        )

        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { drawerOpen = false },
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(adaptiveDrawerWidth)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                if (dragAmount < -24f) {
                                    change.consume()
                                    drawerOpen = false
                                }
                            }
                        },
                ) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(FolkDimens.Size16),
                        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = FolkShape.Corner12, color = FolkTheme.palette.groupedInset) {
                                Box(Modifier.size(FolkDimens.Size40), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Extension, null, Modifier.size(FolkDimens.Size22))
                                }
                            }
                            Spacer(Modifier.width(FolkDimens.Size12))
                            Column(Modifier.weight(1f)) {
                                Text("Mikaroot Terminal", style = FolkType.Title)
                            }
                            IconButton(onClick = { drawerOpen = false }) { Icon(Icons.Filled.Close, stringResource(R.string.close_panel_desc)) }
                        }
                        HorizontalDivider(color = FolkTheme.palette.separator)

                        DrawerSectionLabel(stringResource(R.string.sessions_section))
                        sessions.forEach { s ->
                            val sName by s.name.collectAsState()
                            val sRunning by s.running.collectAsState()
                            val isSelected = s.id == session?.id
                            Surface(
                                shape = FolkShape.Corner20,
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else FolkTheme.palette.groupedSurface,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    vm.selectSession(s.id)
                                    drawerOpen = false
                                },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = FolkDimens.Size12, vertical = FolkDimens.Size10),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.size(FolkDimens.Size8).background(
                                            if (sRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                            CircleShape,
                                        ),
                                    )
                                    Spacer(Modifier.width(FolkDimens.Size10))
                                    Column(Modifier.weight(1f)) {
                                        Text(sName, style = FolkType.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${s.distroId} · ${stringResource(if (sRunning) R.string.running_word else R.string.stopped_word)}",
                                            style = FolkType.Caption,
                                            maxLines = 1,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            renameTarget = s
                                            renameText = sName
                                        },
                                        modifier = Modifier.size(FolkDimens.Size36),
                                    ) {
                                        Icon(Icons.Filled.Edit, stringResource(R.string.rename_desc), Modifier.size(FolkDimens.Size18))
                                    }
                                    IconButton(
                                        onClick = { vm.closeSession(s.id) },
                                        modifier = Modifier.size(FolkDimens.Size36),
                                    ) {
                                        Icon(Icons.Filled.Delete, stringResource(R.string.close_session_desc), Modifier.size(FolkDimens.Size18))
                                    }
                                }
                            }
                        }

                        DrawerSectionLabel(stringResource(R.string.choose_chroot_section))
                        if (installedList.isEmpty()) {
                            Surface(shape = FolkShape.CornerFull, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onOpenDistros() }) {
                                Text(
                                    stringResource(R.string.open_distro_tab_btn), Modifier.padding(horizontal = FolkDimens.Size16, vertical = FolkDimens.Size8),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        } else {
                            installedList.forEach { distro ->
                                Surface(
                                    shape = FolkShape.Corner20,
                                    color = FolkTheme.palette.groupedSurface,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        vm.openDistroSession(distro.id)
                                        drawerOpen = false
                                    },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = FolkDimens.Size12, vertical = FolkDimens.Size10),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(shape = FolkShape.Corner12, color = FolkTheme.palette.groupedInset) {
                                            Box(Modifier.size(FolkDimens.Size36), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Extension, null, Modifier.size(FolkDimens.Size20))
                                            }
                                        }
                                        Spacer(Modifier.width(FolkDimens.Size12))
                                        Column(Modifier.weight(1f)) {
                                            Text(distro.name, style = FolkType.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Icons.Filled.PlayArrow, stringResource(R.string.open_chroot_desc))
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = FolkTheme.palette.separator)

                        DrawerSectionLabel(stringResource(R.string.tools_section))
                        DrawerToolRow(
                            icon = { Icon(Icons.Filled.ContentCopy, null) },
                            label = stringResource(R.string.copy_all_output),
                            enabled = output.isNotBlank(),
                        ) {
                            copyTextToClipboard(context, "output", session?.output?.value ?: output)
                            vm.showMessage(outputCopiedMsg)
                        }
                        DrawerToolRow(
                            icon = { Icon(Icons.Filled.ContentPaste, null) },
                            label = stringResource(R.string.paste_from_clipboard),
                            enabled = running,
                        ) {
                            drawerOpen = false
                            pasteFromClipboard()
                        }
                        DrawerToolRow(
                            icon = { Icon(Icons.Filled.DeleteSweep, null) },
                            label = stringResource(R.string.clear_screen),
                            enabled = output.isNotBlank(),
                        ) {
                            session?.clear()
                        }
                        DrawerToolRow(
                            icon = { Icon(Icons.Filled.Dns, null) },
                            label = stringResource(if (retrying) R.string.fixing_network else R.string.fix_dns_retry),
                            enabled = running && !retrying,
                        ) {
                            drawerOpen = false
                            session?.let { vm.fixNetworkAndRetry(it) }
                        }
                        DrawerToolRow(
                            icon = { Icon(Icons.Filled.Keyboard, null) },
                            label = stringResource(if (imeVisible) R.string.hide_keyboard else R.string.show_keyboard),
                            enabled = session != null,
                        ) {
                            drawerOpen = false
                            if (imeVisible) {
                                keyboardController?.hide()
                            } else {
                                runCatching { focusRequester.requestFocus() }
                                keyboardController?.show()
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Font", style = FolkType.Summary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { setFontSize(fontSize - 1f) }) { Icon(Icons.Filled.ZoomOut, stringResource(R.string.font_smaller_desc)) }
                            Text("${fontSize.toInt()}sp", style = FolkType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            IconButton(onClick = { setFontSize(fontSize + 1f) }) { Icon(Icons.Filled.ZoomIn, stringResource(R.string.font_bigger_desc)) }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.session_name_title)) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(stringResource(R.string.name_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) vm.renameSession(target.id, renameText)
                    renameTarget = null
                }) { Text(stringResource(R.string.save_btn)) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.cancel_btn)) } },
        )
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = FolkType.Caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = FolkDimens.Size4),
    )
}

@Composable
private fun DrawerToolRow(
    icon: @Composable () -> Unit,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = FolkDimens.Size10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(FolkDimens.Size24), contentAlignment = Alignment.Center) {
            CompositionLocalIconAlpha(enabled) { icon() }
        }
        Spacer(Modifier.width(FolkDimens.Size12))
        Text(
            label,
            style = FolkType.Summary,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompositionLocalIconAlpha(enabled: Boolean, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides
            if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        content()
    }
}

@Composable
private fun ExtraKey(label: String, active: Boolean = false, onClick: () -> Unit) {
    Surface(
        shape = FolkShape.Corner12,
        color = if (active) MaterialTheme.colorScheme.primary else FolkTheme.palette.groupedInset,
        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.heightIn(min = FolkDimens.Size36).clickable { onClick() },
    ) {
        Box(
            Modifier.padding(horizontal = FolkDimens.Size12, vertical = FolkDimens.Size8),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
