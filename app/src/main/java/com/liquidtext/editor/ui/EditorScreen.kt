package com.liquidtext.editor.ui

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidtext.editor.data.EditorFontStyle
import com.liquidtext.editor.data.EditorSettings
import com.liquidtext.editor.data.FileHelper
import com.liquidtext.editor.data.SearchHelper
import com.liquidtext.editor.data.SearchHighlightTransformation
import com.liquidtext.editor.data.ThemeMode
import com.liquidtext.editor.ui.components.GlassIconButton
import com.liquidtext.editor.ui.components.GlassSavePill
import com.liquidtext.editor.ui.components.GlassSegmentedControl
import com.liquidtext.editor.ui.components.LiquidAmbientBackdrop
import com.liquidtext.editor.ui.components.LiquidGlassSurface
import com.liquidtext.editor.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PendingAction {
    NONE, NEW_FILE, OPEN_FILE
}

@Composable
fun EditorScreen(
    initialExternalUri: Uri?,
    settings: EditorSettings,
    onUpdateSettings: (EditorSettings) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val palette = LocalLiquidPalette.current
    val scope = rememberCoroutineScope()
    val editorScrollState = rememberScrollState()

    // Document state
    var currentUri by remember { mutableStateOf<Uri?>(null) }
    var currentFileName by remember { mutableStateOf("Untitled.txt") }
    var text by remember { mutableStateOf("") }
    var savedSnapshot by remember { mutableStateOf("") }

    // Undo / Redo stacks
    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }

    // Search & Replace state
    var showSearchBar by remember { mutableStateOf(false) }
    var showReplaceRow by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var activeMatchIndex by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }

    // Menus & Modals
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSaveModal by remember { mutableStateOf(false) }
    var pendingDiscardAction by remember { mutableStateOf(PendingAction.NONE) }
    var statusBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val hasUnsavedChanges = text != savedSnapshot

    // Compute live search matches
    val searchMatches = remember(text, searchQuery, caseSensitive, showSearchBar) {
        if (!showSearchBar || searchQuery.isEmpty()) emptyList()
        else SearchHelper.findAllMatches(text, searchQuery, caseSensitive)
    }

    LaunchedEffect(searchMatches.size) {
        activeMatchIndex = if (searchMatches.isEmpty()) 0
        else activeMatchIndex.coerceIn(0, searchMatches.lastIndex)
    }

    LaunchedEffect(showSearchBar) {
        if (showSearchBar) {
            delay(80)
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    fun showStatus(message: String, isError: Boolean = false) {
        statusBanner = message to isError
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(2300)
            statusBanner = null
        }
    }

    fun scrollToCharOffset(charOffset: Int) {
        if (text.isEmpty() || editorScrollState.maxValue <= 0) return
        val ratio = (charOffset.toFloat() / text.length.toFloat()).coerceIn(0f, 1f)
        val target = (editorScrollState.maxValue * ratio).toInt()
        scope.launch {
            editorScrollState.animateScrollTo(target)
        }
    }

    fun pushTextChange(newText: String) {
        if (newText != text) {
            if (undoStack.size >= 100) undoStack.removeAt(0)
            undoStack.add(text)
            redoStack.clear()
            text = newText
        }
    }

    fun resetToNewDocument() {
        currentUri = null
        currentFileName = "Untitled.txt"
        text = ""
        savedSnapshot = ""
        undoStack.clear()
        redoStack.clear()
        showSearchBar = false
        searchQuery = ""
        showStatus("New document")
    }

    fun loadFile(uri: Uri) {
        FileHelper.takePersistablePermissionsIfPossible(context, uri)
        FileHelper.readText(context, uri)
            .onSuccess { content ->
                currentUri = uri
                currentFileName = FileHelper.getDisplayName(context, uri)
                text = content
                savedSnapshot = content
                undoStack.clear()
                redoStack.clear()
                showStatus("Opened $currentFileName")
            }
            .onFailure { err ->
                showStatus(err.message ?: "Failed to open file", isError = true)
            }
    }

    LaunchedEffect(initialExternalUri) {
        if (initialExternalUri != null) {
            loadFile(initialExternalUri)
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            loadFile(uri)
        }
    }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            FileHelper.takePersistablePermissionsIfPossible(context, uri)
            FileHelper.rewriteText(context, uri, text)
                .onSuccess {
                    currentUri = uri
                    currentFileName = FileHelper.getDisplayName(context, uri)
                    savedSnapshot = text
                    showStatus("Saved as $currentFileName")
                }
                .onFailure { err ->
                    showStatus(err.message ?: "Save failed", isError = true)
                }
        }
    }

    fun requestOpenFile() {
        if (hasUnsavedChanges) {
            pendingDiscardAction = PendingAction.OPEN_FILE
        } else {
            openDocumentLauncher.launch(arrayOf("*/*"))
        }
    }

    fun requestNewFile() {
        if (hasUnsavedChanges) {
            pendingDiscardAction = PendingAction.NEW_FILE
        } else {
            resetToNewDocument()
        }
    }

    fun handleRewriteOriginal() {
        val uri = currentUri
        if (uri == null) {
            saveAsLauncher.launch(currentFileName)
            return
        }
        FileHelper.rewriteText(context, uri, text)
            .onSuccess {
                savedSnapshot = text
                showStatus("Rewritten $currentFileName")
            }
            .onFailure { err ->
                showStatus(err.message ?: "Rewrite failed — try Save as New", isError = true)
            }
    }

    fun handleSaveAsNew() {
        val suggested = if (currentUri != null) {
            FileHelper.suggestCopyFileName(currentFileName)
        } else {
            currentFileName
        }
        saveAsLauncher.launch(suggested)
    }

    fun handleReplaceCurrent() {
        if (searchMatches.isEmpty()) return
        val idx = activeMatchIndex.coerceIn(0, searchMatches.lastIndex)
        val range = searchMatches[idx]
        val updated = text.replaceRange(range.first, range.last + 1, replaceQuery)
        pushTextChange(updated)
    }

    fun handleReplaceAll() {
        if (searchQuery.isEmpty() || searchMatches.isEmpty()) return
        val count = searchMatches.size
        val updated = text.replace(searchQuery, replaceQuery, ignoreCase = !caseSensitive)
        pushTextChange(updated)
        showStatus("Replaced $count matches")
    }

    // Document metrics
    val charCount = text.length
    val lineCount = if (text.isEmpty()) 1 else text.count { it == '\n' } + 1
    val wordCount = remember(text) {
        text.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0
    }
    val byteSizeLabel = remember(text) { FileHelper.formatByteSize(text) }

    val resolvedFontFamily = when (settings.fontStyle) {
        EditorFontStyle.SANS -> FontFamily.SansSerif
        EditorFontStyle.MONO -> FontFamily.Monospace
        EditorFontStyle.SERIF -> FontFamily.Serif
    }

    val highlightTransformation = remember(searchMatches, activeMatchIndex, palette) {
        SearchHighlightTransformation(
            matches = searchMatches,
            activeIndex = activeMatchIndex,
            matchBackground = palette.matchHighlight,
            activeBackground = palette.matchActiveHighlight,
            activeTextColor = palette.matchActiveText
        )
    }

    val isModalBlurActive = showSaveModal || pendingDiscardAction != PendingAction.NONE
    val workspaceBlurModifier = if (isModalBlurActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(16.dp)
    } else {
        Modifier
    }

    val topContentPadding = if (showSearchBar) {
        if (showReplaceRow) 186.dp else 136.dp
    } else {
        80.dp
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Matte Obsidian / Alabaster Ambient Canvas
        LiquidAmbientBackdrop(modifier = Modifier.fillMaxSize())

        // 2. Full-Bleed Edge-to-Edge Immersive Writing Surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(workspaceBlurModifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(editorScrollState)
                    .padding(
                        start = if (settings.showLineNumbers) 10.dp else 20.dp,
                        end = 20.dp,
                        top = topContentPadding,
                        bottom = 96.dp
                    )
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Optional crisp line numbers gutter
                    if (settings.showLineNumbers) {
                        val lineNumbersText = remember(lineCount) {
                            (1..lineCount).joinToString("\n")
                        }
                        Text(
                            text = lineNumbersText,
                            style = TextStyle(
                                color = palette.gutterText,
                                fontSize = (settings.fontSizeSp * 0.85f).sp,
                                lineHeight = (settings.fontSizeSp * 1.62f).sp,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.End
                            ),
                            modifier = Modifier
                                .widthIn(min = 28.dp)
                                .padding(end = 12.dp)
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (text.isEmpty()) {
                            Text(
                                text = "Write something or open a file...",
                                color = palette.textHint,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = (settings.fontSizeSp * 1.62f).sp,
                                fontFamily = resolvedFontFamily
                            )
                        }

                        BasicTextField(
                            value = text,
                            onValueChange = { pushTextChange(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 520.dp),
                            textStyle = TextStyle(
                                color = palette.textPrimary,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = (settings.fontSizeSp * 1.62f).sp,
                                fontFamily = resolvedFontFamily
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            visualTransformation = highlightTransformation
                        )
                    }
                }
            }

            // Subtle top & bottom fade scrims so scrolling text glides gently under the glass pills
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.canvasBase.copy(alpha = 0.82f),
                                palette.canvasBase.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.canvasBase.copy(alpha = 0.45f),
                                palette.canvasBase.copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            // 3. Top Floating Liquid Glass Chrome (Minimal Header + Expandable Search Pill)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Ultra-clean floating header pill: Filename ONLY + Open + Search + Three-Dots
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Clean single-line filename + subtle amber dirty dot
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentFileName,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.1).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (hasUnsavedChanges) {
                                Spacer(modifier = Modifier.width(7.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                            }
                        }

                        // Handy Open File button
                        GlassIconButton(
                            icon = Icons.Rounded.FolderOpen,
                            contentDescription = "Open File",
                            onClick = { requestOpenFile() }
                        )

                        // Handy Search toggle
                        GlassIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search",
                            active = showSearchBar,
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) {
                                    showReplaceRow = false
                                }
                            }
                        )

                        // Corner Three-Dots Menu (New +, Font Size, Dark/Light, Style, Line Numbers)
                        GlassIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "More Options",
                            active = showMoreMenu,
                            onClick = { showMoreMenu = !showMoreMenu }
                        )
                    }
                }

                // Floating Liquid Glass Search & Replace Bar
                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        elevated = true
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Search Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier
                                        .padding(start = 4.dp, end = 4.dp)
                                        .size(17.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Find in document...",
                                            color = palette.textHint,
                                            fontSize = 14.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = {
                                            searchQuery = it
                                            activeMatchIndex = 0
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocusRequester),
                                        textStyle = TextStyle(
                                            color = palette.textPrimary,
                                            fontSize = 14.sp
                                        ),
                                        cursorBrush = SolidColor(palette.accent)
                                    )
                                }

                                // Live match counter badge
                                if (searchQuery.isNotEmpty()) {
                                    Text(
                                        text = if (searchMatches.isEmpty()) "0/0"
                                        else "${activeMatchIndex + 1}/${searchMatches.size}",
                                        color = if (searchMatches.isEmpty()) palette.danger else palette.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }

                                // Case-sensitive Aa toggle
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (caseSensitive) palette.accentSoft else Color.Transparent)
                                        .clickable { caseSensitive = !caseSensitive }
                                        .padding(horizontal = 7.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Aa",
                                        color = if (caseSensitive) palette.accent else palette.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                // Prev / Next match arrows
                                GlassIconButton(
                                    icon = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Previous Match",
                                    enabled = searchMatches.isNotEmpty(),
                                    size = 30.dp,
                                    iconSize = 18.dp,
                                    onClick = {
                                        if (searchMatches.isNotEmpty()) {
                                            activeMatchIndex =
                                                if (activeMatchIndex <= 0) searchMatches.lastIndex
                                                else activeMatchIndex - 1
                                            scrollToCharOffset(searchMatches[activeMatchIndex].first)
                                        }
                                    }
                                )

                                GlassIconButton(
                                    icon = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Next Match",
                                    enabled = searchMatches.isNotEmpty(),
                                    size = 30.dp,
                                    iconSize = 18.dp,
                                    onClick = {
                                        if (searchMatches.isNotEmpty()) {
                                            activeMatchIndex =
                                                if (activeMatchIndex >= searchMatches.lastIndex) 0
                                                else activeMatchIndex + 1
                                            scrollToCharOffset(searchMatches[activeMatchIndex].first)
                                        }
                                    }
                                )

                                // Toggle Replace row
                                GlassIconButton(
                                    icon = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Replace",
                                    active = showReplaceRow,
                                    size = 30.dp,
                                    iconSize = 17.dp,
                                    onClick = { showReplaceRow = !showReplaceRow }
                                )

                                // Close search bar
                                GlassIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "Close Search",
                                    size = 30.dp,
                                    iconSize = 17.dp,
                                    onClick = {
                                        showSearchBar = false
                                        showReplaceRow = false
                                    }
                                )
                            }

                            // Expandable Replace Row
                            AnimatedVisibility(visible = showReplaceRow) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HorizontalDivider(color = palette.divider, thickness = 0.75.dp)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (replaceQuery.isEmpty()) {
                                                Text(
                                                    text = "Replace with...",
                                                    color = palette.textHint,
                                                    fontSize = 14.sp
                                                )
                                            }
                                            BasicTextField(
                                                value = replaceQuery,
                                                onValueChange = { replaceQuery = it },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth(),
                                                textStyle = TextStyle(
                                                    color = palette.textPrimary,
                                                    fontSize = 14.sp
                                                ),
                                                cursorBrush = SolidColor(palette.accent)
                                            )
                                        }

                                        InlineActionChip(
                                            label = "Replace",
                                            enabled = searchMatches.isNotEmpty(),
                                            onClick = { handleReplaceCurrent() }
                                        )
                                        InlineActionChip(
                                            label = "All",
                                            enabled = searchMatches.isNotEmpty(),
                                            emphasized = true,
                                            onClick = { handleReplaceAll() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Minimal Floating Bottom Liquid Glass Pill Dock
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(28.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Undo & Redo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo",
                            enabled = undoStack.isNotEmpty(),
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(text)
                                    text = undoStack.removeAt(undoStack.lastIndex)
                                }
                            }
                        )
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo",
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(text)
                                    text = redoStack.removeAt(redoStack.lastIndex)
                                }
                            }
                        )
                    }

                    // Quiet live counter
                    Text(
                        text = "$wordCount w  ·  $lineCount ln",
                        color = palette.textSecondary.copy(alpha = 0.78f),
                        fontSize = 11.5.sp,
                        letterSpacing = 0.2.sp,
                        maxLines = 1
                    )

                    // Tactile Save Pill (illuminates amber when changes exist)
                    GlassSavePill(
                        hasUnsavedChanges = hasUnsavedChanges,
                        icon = Icons.Rounded.Save,
                        onClick = { showSaveModal = true }
                    )
                }
            }
        }

        // 5. Floating Liquid Glass Corner Three-Dots Menu
        AnimatedVisibility(
            visible = showMoreMenu,
            enter = fadeIn() + scaleIn(
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(1f, 0f)
            ),
            exit = fadeOut() + scaleOut(
                targetScale = 0.90f,
                transformOrigin = TransformOrigin(1f, 0f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showMoreMenu = false }
                    )
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 68.dp, end = 14.dp)
                        .width(264.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(24.dp),
                    elevated = true,
                    borderWidth = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        // Quick Actions: New File (+) & Copy All
                        MenuActionRow(
                            icon = Icons.Rounded.Add,
                            label = "New File",
                            onClick = {
                                showMoreMenu = false
                                requestNewFile()
                            }
                        )

                        MenuActionRow(
                            icon = Icons.Rounded.ContentCopy,
                            label = "Copy All Text",
                            onClick = {
                                showMoreMenu = false
                                clipboardManager.setText(AnnotatedString(text))
                                showStatus("Copied to clipboard")
                            }
                        )

                        HorizontalDivider(color = palette.divider, thickness = 0.75.dp)

                        // Theme Switcher (Dark / Light / Auto)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Appearance",
                                color = palette.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            GlassSegmentedControl(
                                options = listOf(
                                    ThemeMode.DARK to "Dark",
                                    ThemeMode.LIGHT to "Light",
                                    ThemeMode.SYSTEM to "Auto"
                                ),
                                selected = settings.themeMode,
                                onSelect = { mode ->
                                    onUpdateSettings(settings.copy(themeMode = mode))
                                }
                            )
                        }

                        // Font Size Stepper
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Text Size",
                                color = palette.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StepperChip(label = "A−") {
                                    val next = (settings.fontSizeSp - 2f).coerceAtLeast(12f)
                                    onUpdateSettings(settings.copy(fontSizeSp = next))
                                }
                                Text(
                                    text = "${settings.fontSizeSp.toInt()}",
                                    color = palette.textSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.width(22.dp),
                                    textAlign = TextAlign.Center
                                )
                                StepperChip(label = "A+") {
                                    val next = (settings.fontSizeSp + 2f).coerceAtMost(28f)
                                    onUpdateSettings(settings.copy(fontSizeSp = next))
                                }
                            }
                        }

                        // Typeface Switcher (Sans / Mono / Serif)
                        GlassSegmentedControl(
                            options = listOf(
                                EditorFontStyle.SANS to "Sans",
                                EditorFontStyle.MONO to "Mono",
                                EditorFontStyle.SERIF to "Serif"
                            ),
                            selected = settings.fontStyle,
                            onSelect = { style ->
                                onUpdateSettings(settings.copy(fontStyle = style))
                            }
                        )

                        // Line Numbers Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onUpdateSettings(settings.copy(showLineNumbers = !settings.showLineNumbers))
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatListNumbered,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Line Numbers",
                                    color = palette.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Switch(
                                checked = settings.showLineNumbers,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings(settings.copy(showLineNumbers = enabled))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.accentOnColor,
                                    checkedTrackColor = palette.accent,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.textPrimary.copy(alpha = 0.08f),
                                    uncheckedBorderColor = palette.divider
                                )
                            )
                        }

                        HorizontalDivider(color = palette.divider, thickness = 0.75.dp)

                        // Subtle Document Info Footer
                        Text(
                            text = "$wordCount words · $charCount chars · $byteSizeLabel",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 6. Floating Status Toast Pill
        AnimatedVisibility(
            visible = statusBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 70.dp)
        ) {
            statusBanner?.let { (msg, isError) ->
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.Close else Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isError) palette.danger else palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = msg,
                            color = palette.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 7. Liquid Glass Save Mode Modal (Rewrite Same File vs Save as New File)
        AnimatedVisibility(
            visible = showSaveModal,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.52f else 0.24f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSaveModal = false }
                    ),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(28.dp),
                    elevated = true,
                    borderWidth = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Save",
                                    color = palette.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = currentFileName,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            GlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close",
                                size = 34.dp,
                                onClick = { showSaveModal = false }
                            )
                        }

                        SaveOptionCard(
                            title = "Rewrite Original File",
                            subtitle = if (currentUri != null) {
                                "Overwrite \"$currentFileName\" directly"
                            } else {
                                "Choose where to save this document"
                            },
                            icon = Icons.Rounded.Sync,
                            accentColor = palette.accent,
                            onClick = {
                                showSaveModal = false
                                handleRewriteOriginal()
                            }
                        )

                        SaveOptionCard(
                            title = "Save as New File",
                            subtitle = "Keep original intact and save a separate copy",
                            icon = Icons.Rounded.SaveAs,
                            accentColor = palette.success,
                            onClick = {
                                showSaveModal = false
                                handleSaveAsNew()
                            }
                        )
                    }
                }
            }
        }

        // 8. Unsaved Changes Protection Modal
        AnimatedVisibility(
            visible = pendingDiscardAction != PendingAction.NONE,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.52f else 0.24f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { pendingDiscardAction = PendingAction.NONE }
                    ),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(26.dp),
                    elevated = true,
                    borderWidth = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Unsaved Changes",
                            color = palette.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "You have edited \"$currentFileName\". Discard changes or save first?",
                            color = palette.textSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DialogTextButton(
                                label = "Cancel",
                                color = palette.textSecondary,
                                onClick = { pendingDiscardAction = PendingAction.NONE }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            DialogTextButton(
                                label = "Discard",
                                color = palette.danger,
                                onClick = {
                                    val action = pendingDiscardAction
                                    pendingDiscardAction = PendingAction.NONE
                                    when (action) {
                                        PendingAction.NEW_FILE -> resetToNewDocument()
                                        PendingAction.OPEN_FILE -> openDocumentLauncher.launch(arrayOf("*/*"))
                                        PendingAction.NONE -> Unit
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.accent)
                                    .clickable {
                                        pendingDiscardAction = PendingAction.NONE
                                        showSaveModal = true
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Save",
                                    color = palette.accentOnColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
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
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.textPrimary.copy(alpha = if (palette.isDark) 0.05f else 0.04f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = palette.accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun StepperChip(
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(palette.textPrimary.copy(alpha = if (palette.isDark) 0.08f else 0.06f))
            .border(0.75.dp, palette.divider, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun InlineActionChip(
    label: String,
    enabled: Boolean,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        !enabled -> palette.textPrimary.copy(alpha = 0.04f)
        emphasized -> palette.accent
        else -> palette.accentSoft
    }
    val fg = when {
        !enabled -> palette.textHint
        emphasized -> palette.accentOnColor
        else -> palette.accent
    }

    Box(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SaveOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.textPrimary.copy(alpha = if (palette.isDark) 0.045f else 0.04f))
            .border(0.85.dp, palette.divider, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun DialogTextButton(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
