package com.example.core.design

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.platform.packages.InstalledApp
import com.example.platform.packages.MinimalIconStorage
import kotlinx.coroutines.launch

private enum class IconStudioTab(val label: String) {
    PRESETS("Icons"),
    CREATOR("Make Icon"),
    PHOTO_MODES("Photo & Auto")
}

/**
 * Full-featured MINIMAL Icon Studio modal sheet.
 * Lets users assign any of 55+ bespoke game/app icons, design a brand-new custom icon
 * (custom text/glyph + frame + accent), or pick any gallery image via the zero-permission
 * Android Photo Picker for any installed app or newly released game.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MinimalIconStudioSheet(
    app: InstalledApp,
    onSelectCustomIconKey: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val extended = LocalMinimalColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val existingMaker = remember(app.customIconKey) {
        CustomIconMakerSpec.parse(app.customIconKey)
    }

    var activeTab by remember {
        mutableStateOf(
            if (existingMaker != null) IconStudioTab.CREATOR else IconStudioTab.PRESETS
        )
    }
    var selectedCategory by remember { mutableStateOf(MinimalIconCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    // Creator tab state
    var makerText by remember(app.componentKey) {
        mutableStateOf(
            existingMaker?.customText ?: MinimalCustomIconCatalog.smartMonogramText(app.displayLabel)
        )
    }
    var makerUseGlyph by remember(app.componentKey) {
        mutableStateOf(existingMaker?.glyphId != null)
    }
    var makerGlyphId by remember(app.componentKey) {
        mutableStateOf(
            existingMaker?.glyphId
                ?: MinimalCustomIconCatalog.resolveAutoGlyph(app)?.id
                ?: "games"
        )
    }
    var makerFrame by remember(app.componentKey) {
        mutableStateOf(existingMaker?.frameStyle ?: MinimalIconFrameStyle.TACTICAL)
    }
    var makerAccent by remember(app.componentKey) {
        mutableStateOf(existingMaker?.accent ?: MinimalIconAccent.DEFAULT)
    }

    // Photo picker state
    var photoMonochromeTint by remember { mutableStateOf(true) }
    var isSavingPhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingPhoto = true
            scope.launch {
                val savedPath = MinimalIconStorage.persistCustomIconPhoto(context, app.componentKey, uri)
                isSavingPhoto = false
                if (savedPath != null) {
                    val prefix = if (photoMonochromeTint) {
                        MinimalCustomIconCatalog.PHOTO_MONO_PREFIX
                    } else {
                        MinimalCustomIconCatalog.PHOTO_PREFIX
                    }
                    onSelectCustomIconKey("$prefix$savedPath")
                    onDismiss()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("minimal_icon_studio_sheet")
        ) {
            // Header with live preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val previewGlyph = if (activeTab == IconStudioTab.CREATOR) {
                    if (makerUseGlyph) MinimalCustomIconCatalog.findById(makerGlyphId) else null
                } else {
                    MinimalCustomIconCatalog.findById(app.customIconKey)
                        ?: MinimalCustomIconCatalog.resolveAutoGlyph(app)
                }
                MinimalCustomIconBadge(
                    appLabel = app.displayLabel,
                    glyph = previewGlyph,
                    shape = CircleShape,
                    iconSize = 52.dp,
                    frameStyle = if (activeTab == IconStudioTab.CREATOR) makerFrame
                    else (existingMaker?.frameStyle ?: previewGlyph?.defaultFrame ?: MinimalIconFrameStyle.CLASSIC),
                    accentOverride = if (activeTab == IconStudioTab.CREATOR) makerAccent
                    else (existingMaker?.accent ?: MinimalIconAccent.DEFAULT),
                    customBadgeText = if (activeTab == IconStudioTab.CREATOR && !makerUseGlyph) makerText
                    else existingMaker?.customText?.takeIf { it.isNotBlank() }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ICON STUDIO",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.signalAccent
                    )
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pick a game/app symbol, make a custom badge, or use a photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Studio Tabs
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconStudioTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { activeTab = tab }
                            .padding(vertical = 9.dp)
                            .testTag("icon_studio_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = extended.hairline)
            Spacer(modifier = Modifier.height(10.dp))

            when (activeTab) {
                IconStudioTab.PRESETS -> {
                    // Search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search icons",
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        placeholder = {
                            Text(
                                "Search Free Fire, PUBG, COD, WhatsApp…",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("icon_studio_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Category filter pills
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(MinimalIconCategory.entries) { cat ->
                            val active = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (active) extended.signalAccent.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        width = if (active) 1.dp else 0.dp,
                                        color = if (active) extended.signalAccent else Color.Transparent,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) extended.signalAccent
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val filteredGlyphs = remember(selectedCategory, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        MinimalCustomIconCatalog.glyphs.filter { g ->
                            val matchesCat = selectedCategory == MinimalIconCategory.ALL || g.category == selectedCategory
                            val matchesQuery = q.isEmpty() ||
                                g.label.lowercase().contains(q) ||
                                g.id.lowercase().contains(q) ||
                                g.category.displayName.lowercase().contains(q)
                            matchesCat && matchesQuery
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 330.dp)
                    ) {
                        items(filteredGlyphs, key = { it.id }) { glyph ->
                            val selected = app.customIconKey == glyph.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) extended.signalAccent.copy(alpha = 0.14f)
                                        else Color.Transparent
                                    )
                                    .border(
                                        width = if (selected) 1.dp else 0.dp,
                                        color = if (selected) extended.signalAccent else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onSelectCustomIconKey(glyph.id)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                MinimalCustomIconBadge(
                                    appLabel = app.displayLabel,
                                    glyph = glyph,
                                    shape = CircleShape,
                                    iconSize = 42.dp
                                )
                                Text(
                                    text = glyph.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) extended.signalAccent else extended.mutedText,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                IconStudioTab.CREATOR -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 12.dp)
                    ) {
                        // Content mode: Custom Text vs Styled Symbol
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to "Custom Letters (FF, COD…)", true to "Styled Symbol").forEach { (useSym, label) ->
                                val active = makerUseGlyph == useSym
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (active) extended.signalAccent.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            if (active) 1.dp else 0.dp,
                                            if (active) extended.signalAccent else Color.Transparent,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { makerUseGlyph = useSym }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) extended.signalAccent
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (!makerUseGlyph) {
                            OutlinedTextField(
                                value = makerText,
                                onValueChange = { makerText = it.take(3).uppercase() },
                                singleLine = true,
                                label = { Text("Badge Text (1–3 chars)") },
                                placeholder = { Text("FF, COD, WA, GTA") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("icon_maker_text_input")
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MinimalCustomIconCatalog.glyphs, key = { "mk_${it.id}" }) { g ->
                                    val selected = makerGlyphId == g.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                if (selected) 1.2.dp else 0.dp,
                                                if (selected) extended.signalAccent else Color.Transparent,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { makerGlyphId = g.id }
                                            .padding(6.dp)
                                    ) {
                                        MinimalCustomIconBadge(
                                            appLabel = g.label,
                                            glyph = g,
                                            shape = CircleShape,
                                            iconSize = 36.dp,
                                            frameStyle = makerFrame,
                                            accentOverride = makerAccent
                                        )
                                    }
                                }
                            }
                        }

                        // Frame style picker
                        Text(
                            text = "FRAME STYLE",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.mutedText
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MinimalIconFrameStyle.entries.forEach { frame ->
                                val active = makerFrame == frame
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { makerFrame = frame }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = frame.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Accent color swatches
                        Text(
                            text = "ACCENT TINT",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.mutedText
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(MinimalIconAccent.entries) { accent ->
                                val active = makerAccent == accent
                                val swatchColor = accent.resolveColor(MaterialTheme.colorScheme.onSurface)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable { makerAccent = accent }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (active) 2.dp else 0.75.dp,
                                                color = if (active) MaterialTheme.colorScheme.onSurface else extended.hairline,
                                                shape = CircleShape
                                            )
                                    ) {
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = accent.displayName,
                                                tint = Color.Black,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = accent.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else extended.mutedText
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val spec = CustomIconMakerSpec(
                                    glyphId = if (makerUseGlyph) makerGlyphId else null,
                                    customText = if (makerUseGlyph) "" else makerText.ifBlank {
                                        MinimalCustomIconCatalog.smartMonogramText(app.displayLabel)
                                    },
                                    frameStyle = makerFrame,
                                    accent = makerAccent
                                )
                                onSelectCustomIconKey(spec.encode())
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("icon_maker_apply_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Apply Custom Icon", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                IconStudioTab.PHOTO_MODES -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        // Gallery Photo Picker card
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .border(0.75.dp, extended.hairline, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = "Custom gallery icon",
                                    tint = extended.signalAccent
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Custom Image from Gallery",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Use any logo, PNG, or game artwork for ${app.displayLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.mutedText
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Apply MINIMAL monochrome tint",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = photoMonochromeTint,
                                    onCheckedChange = { photoMonochromeTint = it }
                                )
                            }
                            Button(
                                enabled = !isSavingPhoto,
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("icon_studio_pick_photo_button")
                            ) {
                                Text(if (isSavingPhoto) "Saving icon…" else "Choose Image from Gallery")
                            }
                        }

                        Text(
                            text = "AUTOMATIC & SYSTEM MODES",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.mutedText
                        )

                        listOf(
                            Triple(null, "Auto Match (Recommended)", "Bespoke emblem, game/category match, or adaptive monochrome"),
                            Triple(MinimalCustomIconCatalog.KEY_ADAPTIVE_MONO, "Auto Monochrome Logo", "Extracts this app's own logo onto a MINIMAL obsidian plate"),
                            Triple(MinimalCustomIconCatalog.KEY_MONOGRAM, "Smart Letter Badge", "Minimal 1–2 character monogram (${MinimalCustomIconCatalog.smartMonogramText(app.displayLabel)})"),
                            Triple(MinimalCustomIconCatalog.KEY_SYSTEM, "System Original Icon", "Show the app's untouched full-color Android icon")
                        ).forEach { (key, title, subtitle) ->
                            val active = app.customIconKey == key
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (active) extended.signalAccent.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                    .border(
                                        width = if (active) 1.dp else 0.5.dp,
                                        color = if (active) extended.signalAccent else extended.hairline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onSelectCustomIconKey(key)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) extended.signalAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.mutedText
                                    )
                                }
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = extended.signalAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
