package com.liquidtext.editor.ui

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidtext.editor.data.EditorSettings
import com.liquidtext.editor.data.FileHelper
import com.liquidtext.editor.data.ThemeMode
import com.liquidtext.editor.ui.components.GlassIconButton
import com.liquidtext.editor.ui.components.GlassPillButton
import com.liquidtext.editor.ui.components.LiquidGlassBackdrop
import com.liquidtext.editor.ui.components.LiquidGlassPanel
import com.liquidtext.editor.ui.theme.LocalLiquidPalette
import kotlinx.coroutines.delay

@Composable
fun EditorScreen(
    initialExternalUri: Uri?,
    settings: EditorSettings,
    onUpdateSettings: (EditorSettings) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalLiquidPalette.current

    var currentUri by remember { mutableStateOf<Uri?>(null) }
    var currentFileName by remember { mutableStateOf("Untitled.txt") }
    var text by remember { mutableStateOf("") }
    var savedSnapshot by remember { mutableStateOf("") }

    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }

    var showSaveDialog by remember { mutableStateOf(false) }
    var showTypographyBar by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val hasUnsavedChanges = text != savedSnapshot

    fun showStatus(message: String, isError: Boolean = false) {
        statusBanner = message to isError
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(2600)
            statusBanner = null
        }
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
                showStatus(err.message ?: "Rewrite failed — try Save As", isError = true)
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

    fun pushTextChange(newText: String) {
        if (newText != text) {
            if (undoStack.size >= 80) undoStack.removeAt(0)
            undoStack.add(text)
            redoStack.clear()
            text = newText
        }
    }

    val charCount = text.length
    val lineCount = if (text.isEmpty()) 1 else text.count { it == '\n' } + 1
    val wordCount = remember(text) {
        text.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0
    }

    val blurModifier = if (showSaveDialog && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(14.dp)
    } else {
        Modifier
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidGlassBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentFileName,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (hasUnsavedChanges) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(palette.warning)
                                )
                            }
                        }
                        Text(
                            text = if (currentUri != null) "Local file • Offline" else "Unsaved draft • Offline",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }

                    GlassIconButton(
                        icon = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle Theme",
                        onClick = {
                            val nextMode = if (palette.isDark) ThemeMode.LIGHT else ThemeMode.DARK
                            onUpdateSettings(settings.copy(themeMode = nextMode))
                        }
                    )

                    GlassIconButton(
                        icon = Icons.Rounded.FormatSize,
                        contentDescription = "Typography Settings",
                        active = showTypographyBar,
                        onClick = { showTypographyBar = !showTypographyBar }
                    )

                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "New File",
                        onClick = {
                            currentUri = null
                            currentFileName = "Untitled.txt"
                            text = ""
                            savedSnapshot = ""
                            undoStack.clear()
                            redoStack.clear()
                            showStatus("New blank document")
                        }
                    )
                }
            }

            AnimatedVisibility(visible = showTypographyBar) {
                LiquidGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Size ${settings.fontSizeSp.toInt()}sp",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            SmallChipButton(label = "A-") {
                                val next = (settings.fontSizeSp - 2f).coerceAtLeast(12f)
                                onUpdateSettings(settings.copy(fontSizeSp = next))
                            }
                            SmallChipButton(label = "A+") {
                                val next = (settings.fontSizeSp + 2f).coerceAtMost(28f)
                                onUpdateSettings(settings.copy(fontSizeSp = next))
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (settings.useMonospace) palette.accentSoft else Color.Transparent)
                                .border(1.dp, palette.glassBorderTop, RoundedCornerShape(50))
                                .clickable {
                                    onUpdateSettings(settings.copy(useMonospace = !settings.useMonospace))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = "Monospace",
                                tint = if (settings.useMonospace) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (settings.useMonospace) "Mono" else "Sans",
                                color = if (settings.useMonospace) palette.accent else palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            LiquidGlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(28.dp),
                elevated = false
            ) {
                val scrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = "Start writing or open a text file...",
                            color = palette.textHint,
                            fontSize = settings.fontSizeSp.sp,
                            fontFamily = if (settings.useMonospace) FontFamily.Monospace else FontFamily.Default
                        )
                    }

                    BasicTextField(
                        value = text,
                        onValueChange = { pushTextChange(it) },
                        modifier = Modifier.fillMaxSize(),
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * 1.55f).sp,
                            fontFamily = if (settings.useMonospace) FontFamily.Monospace else FontFamily.Default
                        ),
                        cursorBrush = SolidColor(palette.accent)
                    )
                }
            }

            LiquidGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        GlassIconButton(
                            icon = Icons.Rounded.FolderOpen,
                            contentDescription = "Open File",
                            onClick = { openDocumentLauncher.launch(arrayOf("*/*")) }
                        )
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

                    Text(
                        text = "$wordCount w • $lineCount ln • $charCount ch",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )

                    GlassPillButton(
                        label = "Save",
                        icon = Icons.Rounded.Save,
                        emphasized = true,
                        onClick = { showSaveDialog = true }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = statusBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp)
        ) {
            statusBanner?.let { (msg, isError) ->
                LiquidGlassPanel(
                    shape = RoundedCornerShape(50),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.Close else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isError) palette.danger else palette.success,
                            modifier = Modifier.size(16.dp)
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

        AnimatedVisibility(
            visible = showSaveDialog,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSaveDialog = false }
                    ),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(30.dp),
                    elevated = true,
                    borderWidth = 1.4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Save Changes",
                                    color = palette.textPrimary,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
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
                                onClick = { showSaveDialog = false }
                            )
                        }

                        SaveOptionCard(
                            title = "Rewrite Original File",
                            subtitle = if (currentUri != null) {
                                "Overwrite \"$currentFileName\" directly in place"
                            } else {
                                "No existing file yet — will pick location to save"
                            },
                            icon = Icons.Rounded.Sync,
                            accentColor = palette.accent,
                            onClick = {
                                showSaveDialog = false
                                handleRewriteOriginal()
                            }
                        )

                        SaveOptionCard(
                            title = "Save as New File",
                            subtitle = "Keep original untouched and create a separate copy",
                            icon = Icons.Rounded.SaveAs,
                            accentColor = palette.success,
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
private fun SaveOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorderTop, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 15.sp,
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
private fun SmallChipButton(
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorderTop, shape)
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
