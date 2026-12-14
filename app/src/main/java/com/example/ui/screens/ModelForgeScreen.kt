package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomModelEntity
import com.example.data.local.WeaponSkinEntity
import com.example.engine3d.Bootstrap3DEngine
import com.example.engine3d.FortPropType
import com.example.engine3d.ModelBlueprintSerializer
import com.example.engine3d.ModelCategory
import com.example.engine3d.ModelPartSpec
import com.example.engine3d.ModelPrimitive
import com.example.model.CharacterOperator
import com.example.model.SkinCatalog
import com.example.ui.components.Viewport3D
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldHud
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary
import java.util.UUID

private enum class StudioPreviewTarget {
    CUSTOM_BUILDER,
    ALL_WEAPONS,
    ALL_CHARACTERS,
    ALL_FORT_PROPS
}

@Composable
fun ModelForgeScreen(
    inventory: List<WeaponSkinEntity>,
    equippedSkin: WeaponSkinEntity?,
    customModels: List<CustomModelEntity>,
    onSaveModel: (modelId: String?, name: String, category: ModelCategory, parts: List<ModelPartSpec>) -> Unit,
    onDeleteModel: (String) -> Unit
) {
    var studioMode by remember { mutableIntStateOf(0) } // 0 = Create / Bootstrap Any Model, 1 = All 3D Assets Showcase

    // Builder State
    var editingModelId by remember { mutableStateOf<String?>(null) }
    var modelName by remember { mutableStateOf("Apex Custom MK-1") }
    var modelCategory by remember { mutableStateOf(ModelCategory.WEAPON) }
    val parts = remember {
        mutableStateListOf<ModelPartSpec>().apply {
            addAll(Bootstrap3DEngine.createStarterBlueprint(ModelCategory.WEAPON))
        }
    }
    var selectedPartId by remember { mutableStateOf(parts.firstOrNull()?.id) }

    // Showcase State
    var showcaseGroup by remember { mutableStateOf(StudioPreviewTarget.ALL_WEAPONS) }
    var selectedWeaponIndex by remember { mutableIntStateOf(0) }
    var selectedOperatorIndex by remember { mutableIntStateOf(0) }
    var selectedPropIndex by remember { mutableIntStateOf(0) }

    // Viewport Controls
    var autoSpin by remember { mutableStateOf(true) }
    var showGrid by remember { mutableStateOf(true) }
    var showWireframe by remember { mutableStateOf(false) }

    val selectedPart = parts.firstOrNull { it.id == selectedPartId } ?: parts.firstOrNull()

    val activeMesh = remember(
        studioMode,
        parts.toList(),
        showcaseGroup,
        selectedWeaponIndex,
        selectedOperatorIndex,
        selectedPropIndex,
        inventory,
        equippedSkin
    ) {
        if (studioMode == 0) {
            Bootstrap3DEngine.buildCustomMesh3D(parts)
        } else {
            when (showcaseGroup) {
                StudioPreviewTarget.ALL_WEAPONS -> {
                    val templates = SkinCatalog.templates
                    val t = templates[selectedWeaponIndex.coerceIn(0, templates.lastIndex)]
                    Bootstrap3DEngine.buildWeaponMesh3D(t, 0.08)
                }
                StudioPreviewTarget.ALL_CHARACTERS -> {
                    val ops = CharacterOperator.entries
                    val op = ops[selectedOperatorIndex.coerceIn(0, ops.lastIndex)]
                    val eqTemplate = equippedSkin?.let { SkinCatalog.findTemplate(it.templateId) }
                        ?: SkinCatalog.findTemplate("r_vandal_cobalt")
                    Bootstrap3DEngine.buildOperatorMesh3D(op, eqTemplate, equippedSkin?.wearFloat ?: 0.12)
                }
                StudioPreviewTarget.ALL_FORT_PROPS -> {
                    val props = FortPropType.entries
                    val prop = props[selectedPropIndex.coerceIn(0, props.lastIndex)]
                    Bootstrap3DEngine.buildFortPropMesh3D(prop)
                }
                StudioPreviewTarget.CUSTOM_BUILDER -> Bootstrap3DEngine.buildCustomMesh3D(parts)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = studioMode,
            containerColor = SlateSurface,
            contentColor = NeonCyan
        ) {
            Tab(
                selected = studioMode == 0,
                onClick = { studioMode = 0 },
                text = { Text("3D MODEL BOOTSTRAPPER (CREATE ANY)") },
                modifier = Modifier.testTag("tab_model_creator")
            )
            Tab(
                selected = studioMode == 1,
                onClick = { studioMode = 1 },
                text = { Text("ALL GAME 3D MODELS (${SkinCatalog.templates.size + CharacterOperator.entries.size + FortPropType.entries.size})") },
                modifier = Modifier.testTag("tab_all_3d_models")
            )
        }

        if (studioMode == 0) {
            // 3-Pane Unity-Style Bootstrap Engine Workspace
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // LEFT 28%: Scene Hierarchy + Templates + Saved Models
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .weight(0.28f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("HIERARCHY (${parts.size})", style = MaterialTheme.typography.labelLarge, color = NeonCyan)

                        // Bootstrap Quick Actions
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    val newPart = ModelPartSpec(
                                        id = UUID.randomUUID().toString().take(8),
                                        name = "Part ${parts.size + 1}",
                                        primitive = ModelPrimitive.BOX,
                                        posX = 0f,
                                        posY = 0.25f,
                                        posZ = 0f,
                                        scaleX = 0.36f,
                                        scaleY = 0.36f,
                                        scaleZ = 0.36f,
                                        colorArgb = 0xFF00E5FFL,
                                        emissive = false
                                    )
                                    parts += newPart
                                    selectedPartId = newPart.id
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SlateBackground),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("add_3d_part_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PART", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    val generated = Bootstrap3DEngine.bootstrapRandomParts(modelCategory)
                                    parts.clear()
                                    parts.addAll(generated)
                                    selectedPartId = parts.firstOrNull()?.id
                                    editingModelId = null
                                },
                                border = BorderStroke(1.dp, RarityEpic),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("bootstrap_random_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RarityEpic, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("BOOT", style = MaterialTheme.typography.labelSmall, color = RarityEpic)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(parts, key = { it.id }) { part ->
                                val isSel = part.id == selectedPart?.id
                                Surface(
                                    onClick = { selectedPartId = part.id },
                                    color = if (isSel) SlateSurfaceElevated else SlateBackground,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isSel) NeonCyan else SlateBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            part.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) Color.White else TextSecondary,
                                            maxLines = 1
                                        )
                                        Text(
                                            part.primitive.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (part.emissive) TacticalAmber else NeonCyan
                                        )
                                    }
                                }
                            }

                            if (customModels.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text("SAVED MODELS (${customModels.size})", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                                }
                                items(customModels, key = { it.modelId }) { saved ->
                                    Surface(
                                        onClick = {
                                            val loaded = ModelBlueprintSerializer.deserialize(saved.partsSerialized)
                                            if (loaded.isNotEmpty()) {
                                                editingModelId = saved.modelId
                                                modelName = saved.name
                                                modelCategory = ModelCategory.entries.firstOrNull { it.name == saved.category } ?: ModelCategory.CUSTOM
                                                parts.clear()
                                                parts.addAll(loaded)
                                                selectedPartId = loaded.firstOrNull()?.id
                                            }
                                        },
                                        color = SlateBackground,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (editingModelId == saved.modelId) TacticalAmber else SlateBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(saved.name, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                                Text("${saved.partCount} parts", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            }
                                            IconButton(
                                                onClick = { onDeleteModel(saved.modelId) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete model", tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // CENTER 42%: Live 3D Engine Viewport
                Surface(
                    color = SlateBackground,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Viewport3D(
                            mesh = activeMesh,
                            autoSpin = autoSpin,
                            showUnityGrid = showGrid,
                            showWireframe = showWireframe,
                            highlightTag = selectedPart?.id
                        )

                        // Top Viewport Telemetry
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = SlateSurface.copy(alpha = 0.86f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Text(
                                    text = "DRAG TO ORBIT • ${activeMesh.vertexCount}V / ${activeMesh.faceCount}F",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Bottom Viewport Gizmo / Render Toggles
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ViewportToggleChip("SPIN", autoSpin) { autoSpin = !autoSpin }
                            ViewportToggleChip("GRID", showGrid) { showGrid = !showGrid }
                            ViewportToggleChip("WIRE", showWireframe) { showWireframe = !showWireframe }
                        }
                    }
                }

                // RIGHT 30%: Unity-Style Model & Part Inspector
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .weight(0.30f)
                        .fillMaxHeight()
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text("INSPECTOR", style = MaterialTheme.typography.labelLarge, color = TacticalAmber)
                            Spacer(Modifier.height(4.dp))
                            OutlinedTextField(
                                value = modelName,
                                onValueChange = { modelName = it },
                                label = { Text("Model Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_name_input")
                            )
                        }

                        item {
                            Text("Archetype Bootstrap", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ModelCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = modelCategory == cat,
                                        onClick = {
                                            modelCategory = cat
                                            editingModelId = null
                                            val bp = Bootstrap3DEngine.createStarterBlueprint(cat)
                                            parts.clear()
                                            parts.addAll(bp)
                                            selectedPartId = bp.firstOrNull()?.id
                                            modelName = "Custom ${cat.displayName.substringBefore(" ")}"
                                        },
                                        label = { Text(cat.displayName.substringBefore(" ")) }
                                    )
                                }
                            }
                        }

                        if (selectedPart != null) {
                            val idx = parts.indexOfFirst { it.id == selectedPart.id }
                            fun updatePart(updated: ModelPartSpec) {
                                if (idx >= 0) parts[idx] = updated
                            }

                            item {
                                Surface(
                                    color = SlateBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SlateBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Selected: ${selectedPart.name}", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        val clone = selectedPart.copy(
                                                            id = UUID.randomUUID().toString().take(8),
                                                            name = "${selectedPart.name} Copy",
                                                            posX = (selectedPart.posX + 0.2f).coerceIn(-1.2f, 1.2f)
                                                        )
                                                        parts += clone
                                                        selectedPartId = clone.id
                                                    },
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "Clone part", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (parts.size > 1 && idx >= 0) {
                                                            parts.removeAt(idx)
                                                            selectedPartId = parts.firstOrNull()?.id
                                                        }
                                                    },
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete part", tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }

                                        // Primitive Shape Picker
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            ModelPrimitive.entries.forEach { prim ->
                                                FilterChip(
                                                    selected = selectedPart.primitive == prim,
                                                    onClick = { updatePart(selectedPart.copy(primitive = prim)) },
                                                    label = { Text(prim.displayName) }
                                                )
                                            }
                                        }

                                        AxisSlider("Pos X", selectedPart.posX, -1.2f..1.2f) { updatePart(selectedPart.copy(posX = it)) }
                                        AxisSlider("Pos Y", selectedPart.posY, -1.2f..1.2f) { updatePart(selectedPart.copy(posY = it)) }
                                        AxisSlider("Pos Z", selectedPart.posZ, -1.2f..1.2f) { updatePart(selectedPart.copy(posZ = it)) }
                                        AxisSlider("Width", selectedPart.scaleX, 0.1f..1.5f) { updatePart(selectedPart.copy(scaleX = it)) }
                                        AxisSlider("Height", selectedPart.scaleY, 0.1f..1.5f) { updatePart(selectedPart.copy(scaleY = it)) }
                                        AxisSlider("Depth", selectedPart.scaleZ, 0.1f..1.5f) { updatePart(selectedPart.copy(scaleZ = it)) }

                                        // Color Swatches
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Bootstrap3DEngine.paletteSwatches.forEach { (label, argb) ->
                                                val swatchColor = Color(
                                                    red = ((argb shr 16) and 0xFF) / 255f,
                                                    green = ((argb shr 8) and 0xFF) / 255f,
                                                    blue = (argb and 0xFF) / 255f
                                                )
                                                val isChosen = selectedPart.colorArgb == argb
                                                Surface(
                                                    onClick = { updatePart(selectedPart.copy(colorArgb = argb)) },
                                                    shape = CircleShape,
                                                    color = swatchColor,
                                                    border = BorderStroke(if (isChosen) 2.5.dp else 1.dp, if (isChosen) Color.White else SlateBorder),
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .testTag("swatch_$label")
                                                ) {}
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Neon Emissive Glow", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                            Switch(
                                                checked = selectedPart.emissive,
                                                onCheckedChange = { updatePart(selectedPart.copy(emissive = it)) },
                                                colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = {
                                    onSaveModel(editingModelId, modelName, modelCategory, parts.toList())
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldHud, contentColor = SlateBackground),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_3d_model_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (editingModelId == null) "SAVE 3D MODEL" else "UPDATE MODEL")
                            }
                        }
                    }
                }
            }
        } else {
            // ALL GAME 3D MODELS BROWSER (WEAPONS, CHARACTERS, FORT PROPS & MECHS)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = showcaseGroup == StudioPreviewTarget.ALL_WEAPONS,
                                onClick = { showcaseGroup = StudioPreviewTarget.ALL_WEAPONS },
                                label = { Text("Weapons (${SkinCatalog.templates.size})") }
                            )
                            FilterChip(
                                selected = showcaseGroup == StudioPreviewTarget.ALL_CHARACTERS,
                                onClick = { showcaseGroup = StudioPreviewTarget.ALL_CHARACTERS },
                                label = { Text("Characters (${CharacterOperator.entries.size})") }
                            )
                            FilterChip(
                                selected = showcaseGroup == StudioPreviewTarget.ALL_FORT_PROPS,
                                onClick = { showcaseGroup = StudioPreviewTarget.ALL_FORT_PROPS },
                                label = { Text("Mechs & Props (${FortPropType.entries.size})") }
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (showcaseGroup) {
                                StudioPreviewTarget.ALL_WEAPONS -> {
                                    items(SkinCatalog.templates.indices.toList()) { idx ->
                                        val tpl = SkinCatalog.templates[idx]
                                        val isSel = selectedWeaponIndex == idx
                                        Surface(
                                            onClick = { selectedWeaponIndex = idx },
                                            color = if (isSel) SlateSurfaceElevated else SlateBackground,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (isSel) tpl.rarity.neonColor else SlateBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(tpl.skinName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                                Text(tpl.weaponType.shortCode, style = MaterialTheme.typography.labelSmall, color = tpl.rarity.neonColor)
                                            }
                                        }
                                    }
                                }
                                StudioPreviewTarget.ALL_CHARACTERS -> {
                                    items(CharacterOperator.entries.indices.toList()) { idx ->
                                        val op = CharacterOperator.entries[idx]
                                        val isSel = selectedOperatorIndex == idx
                                        Surface(
                                            onClick = { selectedOperatorIndex = idx },
                                            color = if (isSel) SlateSurfaceElevated else SlateBackground,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (isSel) op.visorGlow else SlateBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(op.displayName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                                Text(op.roleTitle, style = MaterialTheme.typography.labelSmall, color = op.visorGlow)
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    items(FortPropType.entries.indices.toList()) { idx ->
                                        val prop = FortPropType.entries[idx]
                                        val isSel = selectedPropIndex == idx
                                        Surface(
                                            onClick = { selectedPropIndex = idx },
                                            color = if (isSel) SlateSurfaceElevated else SlateBackground,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (isSel) NeonCyan else SlateBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(prop.displayName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                                Text(prop.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = SlateBackground,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Viewport3D(
                            mesh = activeMesh,
                            autoSpin = autoSpin,
                            showUnityGrid = showGrid,
                            showWireframe = showWireframe,
                            cameraZoom = 1.15f
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ViewportToggleChip("SPIN", autoSpin) { autoSpin = !autoSpin }
                            ViewportToggleChip("GRID", showGrid) { showGrid = !showGrid }
                            ViewportToggleChip("WIRE", showWireframe) { showWireframe = !showWireframe }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AxisSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan),
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
private fun ViewportToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
            selectedLabelColor = NeonCyan
        )
    )
}
