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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidtext.editor.data.EditorSettings
import com.liquidtext.editor.data.FileHelper
import com.liquidtext.editor.data.ThemeMode
import com.liquidtext.editor.ui.components.LiquidGlassSurface
import com.liquidtext.editor.ui.components.MinimalCanvasBackdrop
import com.liquidtext.editor.ui.components.MinimalIconButton
import com.liquidtext.editor.ui.components.PrimaryGlassActionPill
import com.liquidtext.editor.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(
    initialExternalUri: Uri?,
    settings: EditorSettings,
    onUpdateSettings: (EditorSettings) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var currentUri by remember { mutableStateOf<Uri?>(null) }
    var currentFileName by remember { mutableStateOf("Untitled.txt") }
    var fieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var savedSnapshot by remember { mutableStateOf("") }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var activeMatchIndex by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val text = fieldValue.text
    val hasUnsavedChanges = text != savedSnapshot

    fun showStatus(message: String, isError: Boolean = false) {
        statusBanner = message to isError
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(2400)
            statusBanner = null
        }
    }

    LaunchedEffect(showSearchBar) {
        if (showSearchBar) {
            delay(80)
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val matchRanges = remember(text, searchQuery, caseSensitive, showSearchBar) {
        if (!showSearchBar || searchQuery.isEmpty()) {
            emptyList()
        } else {
            val matches = mutableListOf<IntRange>()
            var startIndex = 0
            while (startIndex <= text.length - searchQuery.length) {
                val found = text.indexOf(
                    string = searchQuery,
                    startIndex = startIndex,
                    ignoreCase = !caseSensitive
                )
                if (found < 0) break
                matches.add(found until (found + searchQuery.length))
                startIndex = found + searchQuery.length.coerceAtLeast(1)
            }
            matches
        }
    }

    LaunchedEffect(matchRanges) {
        activeMatchIndex = when {
            matchRanges.isEmpty() -> 0
            activeMatchIndex >= matchRanges.size -> 0
            else -> activeMatchIndex
        }
    }

    fun focusMatch(index: Int) {
        if (matchRanges.isEmpty()) return
        val wrapped = ((index % matchRanges.size) + matchRanges.size) % matchRanges.size
        activeMatchIndex = wrapped
        val range = matchRanges[wrapped]
        val endExclusive = (range.last + 1).coerceAtMost(fieldValue.text.length)
        fieldValue = fieldValue.copy(selection = TextRange(range.first, endExclusive))

        textLayoutResult?.let { layout ->
            if (layout.layoutInput.text.isNotEmpty()) {
                val offset = range.first.coerceIn(0, layout.layoutInput.text.length - 1)
                val rect = layout.getBoundingBox(offset)
                val targetY = (rect.top - 160f).coerceAtLeast(0f).toInt()
                coroutineScope.launch {
                    scrollState.animateScrollTo(targetY)
                }
            }
        }
    }

    val highlightTransformation = remember(searchQuery, matchRanges, activeMatchIndex, palette, showSearchBar) {
        if (!showSearchBar || searchQuery.isEmpty() || matchRanges.isEmpty()) {
            VisualTransformation.None
        } else {
            VisualTransformation { original ->
                val annotated = buildAnnotatedString {
                    append(original.text)
                    matchRanges.forEachIndexed { idx, range ->
                        val start = range.first.coerceIn(0, original.text.length)
                        val end = (range.last + 1).coerceIn(start, original.text.length)
                        if (start < end) {
                            val isActive = idx == activeMatchIndex
                            addStyle(
                                style = SpanStyle(
                                    background = if (isActive) palette.searchActiveBg else palette.searchMatchBg,
                                    color = if (isActive) palette.searchActiveText else palette.textPrimary
                                ),
                                start = start,
                                end = end
                            )
                        }
                    }
                }
                TransformedText(annotated, OffsetMapping.Identity)
            }
        }
    }

    fun loadFile(uri: Uri) {
        FileHelper.takePersistablePermissionsIfPossible(context, uri)
        FileHelper.readText(context, uri)
            .onSuccess { content ->
                currentUri = uri
                currentFileName = FileHelper.getDisplayName(context, uri)
                fieldValue = TextFieldValue(content)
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
        if (uri != null) loadFile(uri)
    }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            FileHelper.takePersistablePermissionsIfPossible(context, uri)
            FileHelper.rewriteText(context, uri, fieldValue.text)
                .onSuccess {
                    currentUri = uri
                    currentFileName = FileHelper.getDisplayName(context, uri)
                    savedSnapshot = fieldValue.text
                    showStatus("Saved as $currentFileName")
                }
                .onFailure { err ->
                    showStatus(err.message ?: "Save failed", isError = true)
                }
        }
    }

    fun handleRewriteOriginal() {
        val uri = currentUri
        if (uri == null) {
            saveAsLauncher.launch(currentFileName)
            return
        }
        FileHelper.rewriteText(context, uri, fieldValue.text)
            .onSuccess {
                savedSnapshot = fieldValue.text
                showStatus("Rewritten $currentFileName")
            }
            .onFailure { err ->
                showStatus(err.message ?: "Rewrite failed — try Save as New File", isError = true)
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

    fun handleNewFile() {
        currentUri = null
        currentFileName = "Untitled.txt"
        fieldValue = TextFieldValue("")
        savedSnapshot = ""
        undoStack.clear()
        redoStack.clear()
        showSearchBar = false
        searchQuery = ""
        showStatus("New document")
    }

    fun onEditorValueChange(newValue: TextFieldValue) {
        if (newValue.text != fieldValue.text) {
            if (undoStack.size >= 80) undoStack.removeAt(0)
            undoStack.add(fieldValue)
            redoStack.clear()
        }
        fieldValue = newValue
    }

    val lineCount = if (text.isEmpty()) 1 else text.count { it == '\n' } + 1
    val wordCount = remember(text) {
        text.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0
    }

    val modalBlur = if (showSaveDialog && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(18.dp)
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MinimalCanvasBackdrop(modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(modalBlur)
                .imePadding()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                val topInset = if (showSearchBar) 136.dp else 78.dp
                val bottomInset = 92.dp
                val minEditorHeight = (maxHeight - topInset - bottomInset).coerceAtLeast(220.dp)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(
                            start = 22.dp,
                            end = 22.dp,
                            top = topInset,
                            bottom = bottomInset
                        )
                ) {
                    if (fieldValue.text.isEmpty()) {
                        Text(
                            text = "Write something...",
                            color = palette.textMuted,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * 1.6f).sp,
                            fontFamily = if (settings.useMonospace) FontFamily.Monospace else FontFamily.Default
                        )
                    }

                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { onEditorValueChange(it) },
                        onTextLayout = { textLayoutResult = it },
                        visualTransformation = highlightTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = minEditorHeight),
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * 1.6f).sp,
                            fontFamily = if (settings.useMonospace) FontFamily.Monospace else FontFamily.Default
                        ),
                        cursorBrush = SolidColor(palette.accent)
                    )
                }
            }

            // Soft top fade beneath floating header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.canvasTopTint.copy(alpha = 0.88f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Soft bottom fade beneath floating dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.canvasBase.copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            // TOP FLOATING LIQUID GLASS HEADER + COLLAPSIBLE SEARCH BAR
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    elevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Clean filename + tiny amber dot when unsaved
                        Row(
                            modifier = Modifier.weight(1f),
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
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                            }
                        }

                        MinimalIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search",
                            active = showSearchBar,
                            onClick = {
                                showMoreMenu = false
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            }
                        )

                        MinimalIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "Menu",
                            active = showMoreMenu,
                            onClick = { showMoreMenu = !showMoreMenu }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        strong = true,
                        elevation = 14.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Find in file...",
                                        color = palette.textMuted,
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
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { focusMatch(activeMatchIndex) }
                                    ),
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

                            if (searchQuery.isNotEmpty()) {
                                Text(
                                    text = if (matchRanges.isEmpty()) {
                                        "0"
                                    } else {
                                        "${activeMatchIndex + 1}/${matchRanges.size}"
                                    },
                                    color = if (matchRanges.isEmpty()) palette.textMuted else palette.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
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

                            MinimalIconButton(
                                icon = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Previous Match",
                                enabled = matchRanges.isNotEmpty(),
                                size = 32.dp,
                                iconSize = 19.dp,
                                onClick = { focusMatch(activeMatchIndex - 1) }
                            )

                            MinimalIconButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Next Match",
                                enabled = matchRanges.isNotEmpty(),
                                size = 32.dp,
                                iconSize = 19.dp,
                                onClick = { focusMatch(activeMatchIndex + 1) }
                            )

                            MinimalIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close Search",
                                size = 32.dp,
                                iconSize = 17.dp,
                                onClick = {
                                    searchQuery = ""
                                    showSearchBar = false
                                }
                            )
                        }
                    }
                }
            }

            // BOTTOM FLOATING LIQUID GLASS ACTION DOCK
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    elevation = 16.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MinimalIconButton(
                                icon = Icons.Rounded.FolderOpen,
                                contentDescription = "Open File",
                                onClick = { openDocumentLauncher.launch(arrayOf("*/*")) }
                            )
                            MinimalIconButton(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                enabled = undoStack.isNotEmpty(),
                                onClick = {
                                    if (undoStack.isNotEmpty()) {
                                        redoStack.add(fieldValue)
                                        fieldValue = undoStack.removeAt(undoStack.lastIndex)
                                    }
                                }
                            )
                            MinimalIconButton(
                                icon = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                enabled = redoStack.isNotEmpty(),
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        undoStack.add(fieldValue)
                                        fieldValue = redoStack.removeAt(redoStack.lastIndex)
                                    }
                                }
                            )
                        }

                        Text(
                            text = "$wordCount w · $lineCount ln",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )

                        PrimaryGlassActionPill(
                            label = "Save",
                            onClick = {
                                showMoreMenu = false
                                showSaveDialog = true
                            }
                        )
                    }
                }
            }
        }

        // FLOATING THREE-DOT LIQUID GLASS MENU
        AnimatedVisibility(
            visible = showMoreMenu,
            enter = fadeIn(),
            exit = fadeOut()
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
                        .padding(top = 66.dp, end = 16.dp)
                        .width(248.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(24.dp),
                    strong = true,
                    elevation = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuActionRow(
                            icon = Icons.Rounded.Add,
                            label = "New File",
                            onClick = {
                                showMoreMenu = false
                                handleNewFile()
                            }
                        )

                        HorizontalDivider(color = palette.divider, thickness = 0.7.dp)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Appearance",
                                color = palette.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.segmentedTrack)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                SegmentedMenuOption(
                                    label = "Dark",
                                    icon = Icons.Rounded.DarkMode,
                                    selected = palette.isDark,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onUpdateSettings(settings.copy(themeMode = ThemeMode.DARK))
                                    }
                                )
                                SegmentedMenuOption(
                                    label = "Light",
                                    icon = Icons.Rounded.LightMode,
                                    selected = !palette.isDark,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onUpdateSettings(settings.copy(themeMode = ThemeMode.LIGHT))
                                    }
                                )
                            }
                        }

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
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.segmentedTrack)
                                    .padding(3.dp)
                            ) {
                                SizeStepChip(label = "−") {
                                    val next = (settings.fontSizeSp - 2f).coerceAtLeast(12f)
                                    onUpdateSettings(settings.copy(fontSizeSp = next))
                                }
                                Text(
                                    text = "${settings.fontSizeSp.toInt()}",
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                SizeStepChip(label = "+") {
                                    val next = (settings.fontSizeSp + 2f).coerceAtMost(28f)
                                    onUpdateSettings(settings.copy(fontSizeSp = next))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.segmentedTrack)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            SegmentedMenuOption(
                                label = "Sans",
                                icon = null,
                                selected = !settings.useMonospace,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onUpdateSettings(settings.copy(useMonospace = false))
                                }
                            )
                            SegmentedMenuOption(
                                label = "Mono",
                                icon = null,
                                selected = settings.useMonospace,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onUpdateSettings(settings.copy(useMonospace = true))
                                }
                            )
                        }
                    }
                }
            }
        }

        // FLOATING TOAST PILL
        AnimatedVisibility(
            visible = statusBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 72.dp)
        ) {
            statusBanner?.let { (msg, isError) ->
                LiquidGlassSurface(
                    shape = CircleShape,
                    strong = true,
                    elevation = 16.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isError) palette.danger else palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = msg,
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // LIQUID GLASS SAVE MODAL (Rewrite Original vs Save as New File)
        AnimatedVisibility(
            visible = showSaveDialog,
            enter = fadeIn() + scaleIn(initialScale = 0.95f),
            exit = fadeOut() + scaleOut(targetScale = 0.95f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.56f else 0.24f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSaveDialog = false }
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
                    strong = true,
                    elevation = 24.dp,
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
                            MinimalIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close",
                                size = 34.dp,
                                iconSize = 18.dp,
                                onClick = { showSaveDialog = false }
                            )
                        }

                        SaveChoiceCard(
                            title = "Rewrite Original",
                            subtitle = if (currentUri != null) {
                                "Overwrite $currentFileName in place"
                            } else {
                                "Choose where to save this file"
                            },
                            icon = Icons.Rounded.Sync,
                            tint = palette.accent,
                            onClick = {
                                showSaveDialog = false
                                handleRewriteOriginal()
                            }
                        )

                        SaveChoiceCard(
                            title = "Save as New File",
                            subtitle = "Keep the original untouched and save a copy",
                            icon = Icons.Rounded.SaveAs,
                            tint = palette.textPrimary,
                            onClick = {
                                showSaveDialog = false
                                handleSaveAsNew()
                            }
                        )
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
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = palette.accent,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SegmentedMenuOption(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) palette.segmentedActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) palette.textPrimary else palette.textSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun SizeStepChip(
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(palette.segmentedActive)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SaveChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.segmentedTrack.copy(alpha = 0.72f))
            .border(0.75.dp, palette.divider, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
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
