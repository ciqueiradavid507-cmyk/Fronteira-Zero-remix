package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.TacticalAudioEngine
import com.example.data.OperationOutcomeSummary
import com.example.game.ArenaSnapshot
import com.example.game.CityJobStage
import com.example.game.EnemyArchetype
import com.example.game.PickupType
import com.example.game.TacticalEngine
import com.example.game.TacticalSoundEvent
import com.example.game.Vec2
import com.example.model.CityJobKind
import com.example.model.DifficultyLevel
import com.example.model.OperationMode
import com.example.ui.FronteiraUiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.AntennaBlue
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CombatRed
import com.example.ui.theme.GridHairline
import com.example.ui.theme.HitLime
import com.example.ui.theme.IntelYellow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OliveSurface
import com.example.ui.theme.OliveSurfaceHigh
import com.example.ui.theme.RadarGreen
import com.example.ui.theme.SageMuted
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun ArenaScreen(
    uiState: FronteiraUiState,
    onOperationFinished: (
        victory: Boolean,
        kills: Int,
        durationSec: Int,
        cityCreditsEarned: Int,
        cityDeliveriesEarned: Int,
        cityJobsEarned: Int,
        summary: String
    ) -> Unit,
    onExitToLobby: () -> Unit
) {
    val engine = remember(
        uiState.selectedMode,
        uiState.selectedDifficulty,
        uiState.selectedCampaignPhase,
        uiState.profile.operatorId,
        uiState.profile.equippedWeaponId
    ) {
        TacticalEngine(
            mode = uiState.selectedMode,
            difficulty = uiState.selectedDifficulty,
            campaignPhaseId = uiState.selectedCampaignPhase,
            operatorId = uiState.profile.operatorId,
            primaryWeaponId = uiState.profile.equippedWeaponId,
            loadouts = uiState.loadouts,
            recruits = uiState.recruits
        )
    }

    val audioEngine = remember { TacticalAudioEngine() }
    val haptic = LocalHapticFeedback.current

    DisposableEffect(audioEngine) {
        onDispose { audioEngine.release() }
    }
    LaunchedEffect(uiState.profile.soundEnabled) {
        audioEngine.enabled = uiState.profile.soundEnabled
    }

    fun dispatchSounds(events: List<TacticalSoundEvent>) {
        events.forEach { ev ->
            when (ev) {
                TacticalSoundEvent.SHOT_M4A1 -> audioEngine.playShot("M4A1")
                TacticalSoundEvent.SHOT_MP5 -> audioEngine.playShot("MP5")
                TacticalSoundEvent.SHOT_L96 -> audioEngine.playShot("L96")
                TacticalSoundEvent.SHOT_P226 -> audioEngine.playShot("P226")
                TacticalSoundEvent.HIT -> {
                    audioEngine.playHitMarker()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                TacticalSoundEvent.RELOAD -> audioEngine.playReload()
                TacticalSoundEvent.ZONE_ALERT -> {
                    audioEngine.playZoneAlert()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                TacticalSoundEvent.VEHICLE_ENTER -> {
                    audioEngine.playVehicleIgnition()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    var snapshot by remember(engine) { mutableStateOf(engine.snapshot()) }
    var moveVec by remember { mutableStateOf(Vec2(0f, 0f)) }
    var aimVec by remember { mutableStateOf(Vec2(0f, 0f)) }
    var isAimPadFiring by remember { mutableStateOf(false) }
    var sprintActive by remember { mutableStateOf(false) }
    var reportedFinish by remember(engine) { mutableStateOf(false) }
    var showFullMap by remember { mutableStateOf(false) }

    val fireInteraction = remember { MutableInteractionSource() }
    val fireButtonPressed by fireInteraction.collectIsPressedAsState()

    BackHandler {
        if (showFullMap) {
            showFullMap = false
        } else if (!snapshot.finished) {
            engine.togglePause()
            snapshot = engine.snapshot()
        } else {
            onExitToLobby()
        }
    }

    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                engine.step(
                    dtRaw = dt,
                    moveInput = moveVec,
                    aimInput = aimVec,
                    firing = isAimPadFiring || fireButtonPressed,
                    sprintingWanted = sprintActive
                )
                dispatchSounds(engine.drainSoundEvents())
                val next = engine.snapshot()
                snapshot = next
                if (next.finished && !reportedFinish) {
                    reportedFinish = true
                    onOperationFinished(
                        next.victory,
                        next.kills,
                        next.elapsedSeconds,
                        next.cityCreditsEarned,
                        next.cityDeliveriesEarned,
                        next.cityJobsEarned,
                        next.finishReason
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // 1. Tactical World Canvas
        BattlefieldCanvas(
            snapshot = snapshot,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Damage vignette flash
        if (snapshot.damageFlashAlpha > 0.01f || snapshot.inDangerGas) {
            val alpha = maxOf(snapshot.damageFlashAlpha * 0.42f, if (snapshot.inDangerGas) 0.22f else 0f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, CombatRed.copy(alpha = alpha))
                        )
                    )
            )
        }

        // 3. Top Tactical HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TopHudBar(
                mode = uiState.selectedMode,
                snapshot = snapshot,
                onPauseClick = {
                    engine.togglePause()
                    snapshot = engine.snapshot()
                },
                onEndEarlyClick = if (uiState.selectedMode == OperationMode.TRAINING || uiState.selectedMode == OperationMode.INDEPENDENT) {
                    {
                        engine.finishTrainingOrCityEarly()
                        snapshot = engine.snapshot()
                    }
                } else null
            )

            // Independent Mode City Contracts Strip
            if (uiState.selectedMode == OperationMode.INDEPENDENT && !snapshot.finished) {
                CityContractsBar(
                    snapshot = snapshot,
                    onStartJob = { kind ->
                        engine.startCityJob(kind)
                        snapshot = engine.snapshot()
                    },
                    onCancelJob = {
                        engine.cancelCityJob()
                        snapshot = engine.snapshot()
                    }
                )
            }

            // Boss bar (Zombies / Mutants final wave)
            snapshot.bossUnit?.let { boss ->
                BossHealthBanner(name = "CHEFE · ALPHA DA ILHA", hp = boss.hp, maxHp = boss.maxHp)
            }

            // Status / Radio alert banner
            if (snapshot.statusBanner.isNotEmpty()) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                ) {
                    Text(
                        text = snapshot.statusBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 4. Mini Radar on top-right below top bar
        val mapTopPad = if (uiState.selectedMode == OperationMode.INDEPENDENT) 136.dp else 86.dp
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = mapTopPad, end = 12.dp)
                .size(if (showFullMap) 220.dp else 98.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianBg.copy(alpha = 0.86f))
                .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .clickable { showFullMap = !showFullMap }
                .testTag("tactical_minimap")
        ) {
            TacticalMinimap(snapshot = snapshot, modifier = Modifier.fillMaxSize())
            Text(
                text = if (showFullMap) "FECHAR MAPA" else "MAPA",
                style = MaterialTheme.typography.labelSmall,
                color = AmberGoldBright,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .background(ObsidianBg.copy(alpha = 0.75f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        // 5. Healing channel indicator
        if (snapshot.isHealing) {
            Surface(
                color = OliveSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(1.dp, RadarGreen, RoundedCornerShape(8.dp))
                    .padding(14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(210.dp)
                ) {
                    Text(
                        text = "APLICANDO KIT MÉDICO",
                        style = MaterialTheme.typography.labelLarge,
                        color = RadarGreen
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { snapshot.healingProgress },
                        color = RadarGreen,
                        trackColor = GridHairline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Mover ou atirar interrompe",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { engine.cancelMedkit() },
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("CANCELAR", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 6. Bottom Combat Controls, Vehicle HUD & Vitals
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Contextual Boarding Prompt when near a vehicle
            if (snapshot.nearbyVehicleId != null && snapshot.drivingVehicle == null) {
                Button(
                    onClick = {
                        engine.boardOrExitVehicle()
                        dispatchSounds(engine.drainSoundEvents())
                        snapshot = engine.snapshot()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .height(48.dp)
                        .testTag("board_vehicle_button")
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("EMBARCAR NO VEÍCULO", style = MaterialTheme.typography.titleMedium)
                }
            }

            // Active Vehicle HUD when driving
            val activeVehicle = snapshot.drivingVehicle
            if (activeVehicle != null) {
                val kmh = (abs(activeVehicle.speed) * 0.24f).toInt()
                Surface(
                    color = OliveSurface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberGold, RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${activeVehicle.name} · $kmh KM/H",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberGoldBright
                            )
                            LinearProgressIndicator(
                                progress = { (activeVehicle.hp / activeVehicle.maxHp).coerceIn(0f, 1f) },
                                color = RadarGreen,
                                trackColor = GridHairline,
                                modifier = Modifier.fillMaxWidth(0.92f).height(5.dp)
                            )
                            Text(
                                text = "BLINDAGEM ${activeVehicle.hp.toInt()} / ${activeVehicle.maxHp.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageMuted
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    engine.toggleVehicleZoom()
                                    snapshot = engine.snapshot()
                                },
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("vehicle_zoom_button")
                            ) {
                                Icon(Icons.Default.ZoomOutMap, contentDescription = "Zoom", modifier = Modifier.size(16.dp), tint = AmberGoldBright)
                                Spacer(Modifier.width(4.dp))
                                Text(if (snapshot.vehicleZoomWide) "1X" else "ZOOM", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                            }
                            Button(
                                onClick = {
                                    engine.boardOrExitVehicle()
                                    dispatchSounds(engine.drainSoundEvents())
                                    snapshot = engine.snapshot()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CombatRed, contentColor = BoneWhite),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("exit_vehicle_button")
                            ) {
                                Text("SAIR", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Vitals + Weapon bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .width(176.dp)
                        .border(1.dp, GridHairline, RoundedCornerShape(8.dp))
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("HP ${snapshot.hp.toInt()}", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                            Text("COLETE ${snapshot.shield.toInt()}", style = MaterialTheme.typography.labelSmall, color = AntennaBlue)
                        }
                        LinearProgressIndicator(
                            progress = { (snapshot.hp / snapshot.maxHp).coerceIn(0f, 1f) },
                            color = if (snapshot.hp > 35f) RadarGreen else CombatRed,
                            trackColor = GridHairline,
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        LinearProgressIndicator(
                            progress = { (snapshot.shield / snapshot.maxShield).coerceIn(0f, 1f) },
                            color = AntennaBlue,
                            trackColor = GridHairline,
                            modifier = Modifier.fillMaxWidth().height(4.dp)
                        )
                    }
                }

                val activeWeapon = snapshot.weaponSlots.getOrNull(snapshot.activeSlotIndex)
                Surface(
                    color = ObsidianBg.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, GridHairline, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        if (activeWeapon != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = activeWeapon.spec.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberGoldBright
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (snapshot.isReloading) "RECARREGANDO" else "${activeWeapon.ammoInMag} / ${activeWeapon.reserveAmmo}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (activeWeapon.ammoInMag == 0) CombatRed else BoneWhite
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            snapshot.weaponSlots.forEachIndexed { idx, slot ->
                                val selected = idx == snapshot.activeSlotIndex
                                Surface(
                                    color = if (selected) AmberGold else OliveSurfaceHigh,
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .clickable { engine.switchWeapon(idx) }
                                        .padding(horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}·${slot.spec.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ObsidianBg else BoneWhite,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Touch Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VirtualStick(
                        label = if (activeVehicle != null) "DIRIGIR" else "MOVER",
                        accentColor = AmberGold,
                        onVectorChange = { moveVec = it },
                        modifier = Modifier
                            .size(124.dp)
                            .testTag("move_joystick")
                    )
                    if (activeVehicle == null) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = if (sprintActive) AmberGold else OliveSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .clickable { sprintActive = !sprintActive }
                                .border(1.dp, if (sprintActive) AmberGoldBright else GridHairline, RoundedCornerShape(16.dp))
                                .testTag("sprint_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.DirectionsRun,
                                    contentDescription = "Corrida tática",
                                    tint = if (sprintActive) ObsidianBg else BoneWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "CORRER ${(snapshot.stamina * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sprintActive) ObsidianBg else BoneWhite
                                )
                            }
                        }
                    }
                }

                if (activeVehicle == null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TacticalActionChip(
                                icon = Icons.Default.LocalHospital,
                                label = "CURAR (${snapshot.medkits})",
                                active = snapshot.isHealing,
                                enabled = snapshot.medkits > 0 && snapshot.hp < snapshot.maxHp,
                                accent = RadarGreen,
                                onClick = { engine.startMedkit() },
                                modifier = Modifier.testTag("heal_button")
                            )
                            TacticalActionChip(
                                icon = Icons.Default.Shield,
                                label = "BARREIRA (${snapshot.barriersRemaining})",
                                active = false,
                                enabled = snapshot.barriersRemaining > 0,
                                accent = AntennaBlue,
                                onClick = { engine.deployBarrier() },
                                modifier = Modifier.testTag("barrier_button")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TacticalActionChip(
                                icon = Icons.Default.Refresh,
                                label = "RECARGA",
                                active = snapshot.isReloading,
                                enabled = !snapshot.isReloading,
                                accent = AmberGold,
                                onClick = {
                                    engine.startReload()
                                    dispatchSounds(engine.drainSoundEvents())
                                },
                                modifier = Modifier.testTag("reload_button")
                            )
                            val readyAbility = snapshot.abilityCooldown <= 0f
                            TacticalActionChip(
                                icon = Icons.Default.FlashOn,
                                label = if (readyAbility) "Q · PODER" else "${snapshot.abilityCooldown.toInt()}s",
                                active = snapshot.abilityActiveRemaining > 0f,
                                enabled = readyAbility,
                                accent = AmberGoldBright,
                                onClick = { engine.triggerAbility() },
                                modifier = Modifier.testTag("ability_button")
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        VirtualStick(
                            label = "MIRAR / ATIRAR",
                            accentColor = CombatRed,
                            onVectorChange = { v ->
                                aimVec = v
                                isAimPadFiring = v.length() > 0.18f
                            },
                            modifier = Modifier
                                .size(124.dp)
                                .testTag("aim_fire_joystick")
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { /* hold handled via interactionSource */ },
                            interactionSource = fireInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CombatRed,
                                contentColor = BoneWhite
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("auto_fire_button")
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = "Disparo automático", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("DISPARAR", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // 7. Pause Modal
        if (snapshot.paused && !snapshot.finished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(0.88f)
                        .border(1.dp, AmberGold, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("TRANSMISSÃO EM ESPERA", style = MaterialTheme.typography.labelMedium, color = AmberGold)
                        Text("OPERAÇÃO PAUSADA", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                        Text(
                            text = snapshot.objectiveTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                engine.togglePause()
                                snapshot = engine.snapshot()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("RETOMAR OPERAÇÃO")
                        }
                        OutlinedButton(
                            onClick = onExitToLobby,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("ABORTAR E VOLTAR AO HANGAR")
                        }
                    }
                }
            }
        }

        // 8. Post-Operation Report Modal
        if (snapshot.finished) {
            PostOperationOverlay(
                snapshot = snapshot,
                mode = uiState.selectedMode,
                difficulty = uiState.selectedDifficulty,
                outcome = uiState.lastOutcome,
                onBackToLobby = onExitToLobby
            )
        }
    }
}

@Composable
private fun CityContractsBar(
    snapshot: ArenaSnapshot,
    onStartJob: (CityJobKind) -> Unit,
    onCancelJob: () -> Unit
) {
    val active = snapshot.activeCityJob
    Surface(
        color = ObsidianBg.copy(alpha = 0.84f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
    ) {
        if (active != null) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${active.kind.label} (+${active.kind.payCredits})",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGoldBright
                    )
                    Text(
                        text = if (active.stage == CityJobStage.PICKUP) {
                            "Retirar carga em ${active.pickupPoi.label}"
                        } else {
                            "Entregar em ${active.destPoi.label}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onCancelJob,
                    modifier = Modifier.height(34.dp).testTag("cancel_city_job_button")
                ) {
                    Text("CANCELAR", style = MaterialTheme.typography.labelSmall, color = CombatRed)
                }
            }
        } else {
            LazyRow(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(CityJobKind.entries) { kind ->
                    FilterChip(
                        selected = false,
                        onClick = { onStartJob(kind) },
                        label = {
                            Text(
                                text = "${kind.label} +${kind.payCredits}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = OliveSurfaceHigh,
                            labelColor = AmberGoldBright
                        ),
                        modifier = Modifier.testTag("city_job_${kind.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun TopHudBar(
    mode: OperationMode,
    snapshot: ArenaSnapshot,
    onPauseClick: () -> Unit,
    onEndEarlyClick: (() -> Unit)?
) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.86f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GridHairline, RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("FZ", style = MaterialTheme.typography.titleMedium, color = AmberGoldBright)
                    Text(" · ${mode.title}", style = MaterialTheme.typography.labelLarge, color = BoneWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(8.dp))
                    Text(snapshot.compassHeading, style = MaterialTheme.typography.labelSmall, color = SageMuted)
                }
                Text(
                    text = snapshot.objectiveTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (snapshot.extractionReady) RadarGreen else AmberGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    if (mode == OperationMode.INDEPENDENT) {
                        val h = snapshot.cityClockMinutes / 60
                        val m = snapshot.cityClockMinutes % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d · +${snapshot.cityCreditsEarned} URB", h, m),
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberGoldBright
                        )
                        Text(
                            text = "ALERTA ${snapshot.cityAlertLevel}/3",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (snapshot.cityAlertLevel > 0) CombatRed else RadarGreen
                        )
                    } else {
                        Text("ABATES ${snapshot.kills}", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                        val timeStr = if (snapshot.remainingTimeSeconds != null) {
                            val m = snapshot.remainingTimeSeconds / 60
                            val s = snapshot.remainingTimeSeconds % 60
                            String.format(Locale.US, "%02d:%02d", m, s)
                        } else if (mode == OperationMode.BATTLE_ROYALE) {
                            "ZONA ${snapshot.nextZoneCountdown}s"
                        } else {
                            val m = snapshot.elapsedSeconds / 60
                            val s = snapshot.elapsedSeconds % 60
                            String.format(Locale.US, "%02d:%02d", m, s)
                        }
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (snapshot.inDangerGas) CombatRed else SageMuted
                        )
                    }
                }

                if (onEndEarlyClick != null) {
                    OutlinedButton(
                        onClick = onEndEarlyClick,
                        modifier = Modifier.height(36.dp).testTag("end_shift_button")
                    ) {
                        Text(
                            text = if (mode == OperationMode.INDEPENDENT) "ENCERRAR" else "SAIR",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(OliveSurfaceHigh)
                        .testTag("pause_button")
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Pausar operação", tint = BoneWhite)
                }
            }
        }
    }
}

@Composable
private fun BossHealthBanner(name: String, hp: Float, maxHp: Float) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.90f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CombatRed, RoundedCornerShape(6.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, style = MaterialTheme.typography.labelLarge, color = CombatRed)
                Text("${hp.toInt()} / ${maxHp.toInt()}", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (hp / maxHp).coerceIn(0f, 1f) },
                color = CombatRed,
                trackColor = GridHairline,
                modifier = Modifier.fillMaxWidth().height(6.dp)
            )
        }
    }
}

@Composable
private fun TacticalActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = when {
            active -> accent.copy(alpha = 0.25f)
            enabled -> OliveSurface.copy(alpha = 0.90f)
            else -> ObsidianBg.copy(alpha = 0.65f)
        },
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .size(width = 88.dp, height = 48.dp)
            .border(
                width = 1.dp,
                color = if (enabled) accent.copy(alpha = 0.65f) else GridHairline,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else SageMuted.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) BoneWhite else SageMuted.copy(alpha = 0.5f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VirtualStick(
    label: String,
    accentColor: Color,
    onVectorChange: (Vec2) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(ObsidianBg.copy(alpha = 0.55f))
            .border(1.5.dp, accentColor.copy(alpha = 0.55f), CircleShape)
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.36f
                detectDragGestures(
                    onDragStart = { start ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = start - center
                        val dist = delta.getDistance()
                        val clamped = if (dist > maxRadius && dist > 0f) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        onVectorChange(Vec2(clamped.x / maxRadius, clamped.y / maxRadius))
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChange(Vec2(0f, 0f))
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChange(Vec2(0f, 0f))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = change.position - center
                        val dist = delta.getDistance()
                        val clamped = if (dist > maxRadius && dist > 0f) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        onVectorChange(Vec2(clamped.x / maxRadius, clamped.y / maxRadius))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = accentColor.copy(alpha = 0.18f),
                radius = size.minDimension * 0.36f,
                center = center,
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.85f),
                radius = size.minDimension * 0.17f,
                center = center + knobOffset
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SageMuted.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun BattlefieldCanvas(
    snapshot: ArenaSnapshot,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawRect(color = Color(0xFF151C16), size = size)
        val zoom = if (snapshot.vehicleZoomWide) 0.70f else 1.0f
        scale(scaleX = zoom, scaleY = zoom, pivot = Offset(size.width / 2f, size.height / 2f)) {
            drawBattlefieldWorld(snapshot)
        }
    }
}

private fun DrawScope.drawBattlefieldWorld(snapshot: ArenaSnapshot) {
    val camX = snapshot.playerPos.x - size.width / 2f
    val camY = snapshot.playerPos.y - size.height / 2f

    fun toScreen(wx: Float, wy: Float) = Offset(wx - camX, wy - camY)

    val topLeft = toScreen(0f, 0f)
    drawRect(
        color = Color(0xFF1C241D),
        topLeft = topLeft,
        size = Size(snapshot.worldSize, snapshot.worldSize)
    )
    drawRect(
        color = AmberGold.copy(alpha = 0.35f),
        topLeft = topLeft,
        size = Size(snapshot.worldSize, snapshot.worldSize),
        style = Stroke(width = 4f)
    )

    // Tactical Grid lines
    val gridStep = 160f
    var gx = 0f
    while (gx <= snapshot.worldSize) {
        val sx = gx - camX
        drawLine(
            color = Color(0xFF283229),
            start = Offset(sx, topLeft.y),
            end = Offset(sx, topLeft.y + snapshot.worldSize),
            strokeWidth = 1.5f
        )
        gx += gridStep
    }
    var gy = 0f
    while (gy <= snapshot.worldSize) {
        val sy = gy - camY
        drawLine(
            color = Color(0xFF283229),
            start = Offset(topLeft.x, sy),
            end = Offset(topLeft.x + snapshot.worldSize, sy),
            strokeWidth = 1.5f
        )
        gy += gridStep
    }

    // Safe Zone circle
    val zoneScreen = toScreen(snapshot.zoneCenter.x, snapshot.zoneCenter.y)
    drawCircle(
        color = CombatRed.copy(alpha = 0.14f),
        radius = snapshot.zoneRadius + 1400f,
        center = zoneScreen,
        style = Stroke(width = 2800f)
    )
    drawCircle(
        color = RadarGreen.copy(alpha = 0.7f),
        radius = snapshot.zoneRadius,
        center = zoneScreen,
        style = Stroke(
            width = 4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
        )
    )

    // Independent City POIs
    snapshot.cityPois.forEach { poi ->
        val pos = toScreen(poi.x, poi.y)
        val activeJob = snapshot.activeCityJob
        val isPickupTarget = activeJob?.stage == CityJobStage.PICKUP && activeJob.pickupPoi.id == poi.id
        val isDeliverTarget = activeJob?.stage == CityJobStage.DELIVER && activeJob.destPoi.id == poi.id
        val poiColor = when {
            isPickupTarget -> IntelYellow
            isDeliverTarget -> RadarGreen
            else -> AntennaBlue
        }
        drawCircle(color = poiColor.copy(alpha = 0.18f), radius = 64f, center = pos)
        drawCircle(color = poiColor, radius = 64f, center = pos, style = Stroke(width = if (isPickupTarget || isDeliverTarget) 4f else 2f))
        drawCircle(color = poiColor, radius = 10f, center = pos)
    }

    // Antenna perimeter
    snapshot.antennaPos?.let { ant ->
        val aPos = toScreen(ant.x, ant.y)
        drawCircle(
            color = (if (snapshot.antennaContested) CombatRed else AntennaBlue).copy(alpha = 0.16f),
            radius = 115f,
            center = aPos
        )
        drawCircle(
            color = if (snapshot.antennaContested) CombatRed else AntennaBlue,
            radius = 115f,
            center = aPos,
            style = Stroke(width = 3f)
        )
        drawCircle(color = AntennaBlue, radius = 14f, center = aPos)
    }

    // Extraction zone
    snapshot.extractionPos?.let { ext ->
        val ePos = toScreen(ext.x, ext.y)
        val color = if (snapshot.extractionReady) RadarGreen else SageMuted
        drawCircle(color = color.copy(alpha = 0.18f), radius = 68f, center = ePos)
        drawCircle(color = color, radius = 68f, center = ePos, style = Stroke(width = 3f))
        drawCircle(color = color, radius = 10f, center = ePos)
    }

    // Bunkers / Obstacles
    snapshot.obstacles.forEach { o ->
        val p = toScreen(o.left, o.top)
        val w = o.right - o.left
        val h = o.bottom - o.top
        drawRoundRect(
            color = Color(0xFF2B352D),
            topLeft = p,
            size = Size(w, h),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color(0xFF475449),
            topLeft = p,
            size = Size(w, h),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 2.5f)
        )
    }

    // Military Vehicles
    snapshot.vehicles.forEach { v ->
        val vp = toScreen(v.x, v.y)
        val isNearby = snapshot.nearbyVehicleId == v.id
        if (isNearby || v.occupied) {
            drawCircle(
                color = (if (v.occupied) RadarGreen else AmberGold).copy(alpha = 0.20f),
                radius = 44f,
                center = vp
            )
        }
        rotate(degrees = v.angleRad * 180f / PI.toFloat(), pivot = vp) {
            // Armored chassis
            drawRoundRect(
                color = Color(0xFF4F5D46),
                topLeft = vp - Offset(30f, 18f),
                size = Size(60f, 36f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = if (v.occupied) AmberGoldBright else AmberGold.copy(alpha = 0.8f),
                topLeft = vp - Offset(30f, 18f),
                size = Size(60f, 36f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2.5f)
            )
            // Windshield & roof hatch
            drawRoundRect(
                color = Color(0xFF1F2822),
                topLeft = vp + Offset(6f, -12f),
                size = Size(12f, 24f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawCircle(
                color = Color(0xFF333E34),
                radius = 7f,
                center = vp - Offset(6f, 0f)
            )
        }
    }

    // Pickups
    snapshot.pickups.filter { !it.collected }.forEach { pk ->
        val p = toScreen(pk.x, pk.y)
        val c = when (pk.type) {
            PickupType.MEDKIT -> RadarGreen
            PickupType.AMMO -> AmberGold
            PickupType.INTEL -> IntelYellow
        }
        drawCircle(color = c.copy(alpha = 0.22f), radius = 22f, center = p)
        drawRoundRect(
            color = c,
            topLeft = p - Offset(10f, 10f),
            size = Size(20f, 20f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Player deployed tactical barriers
    snapshot.barriers.forEach { b ->
        val bp = toScreen(b.x, b.y)
        rotate(degrees = (b.angleRad * 180f / PI.toFloat()) + 90f, pivot = bp) {
            drawRoundRect(
                color = AntennaBlue,
                topLeft = bp - Offset(24f, 6f),
                size = Size(48f, 12f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }

    // Enemies
    snapshot.enemies.forEach { e ->
        val ep = toScreen(e.x, e.y)
        val radius = if (e.archetype == EnemyArchetype.BOSS) 26f else 17f
        val baseColor = when {
            e.hitFlash > 0f -> BoneWhite
            e.archetype == EnemyArchetype.BOSS -> Color(0xFFD9383A)
            e.archetype == EnemyArchetype.ZOMBIE -> Color(0xFF7CB342)
            e.archetype == EnemyArchetype.MUTANT -> Color(0xFFAB47BC)
            e.archetype == EnemyArchetype.TARGET_DUMMY -> AmberGold
            else -> CombatRed
        }
        drawCircle(color = baseColor.copy(alpha = 0.25f), radius = radius + 6f, center = ep)
        drawCircle(color = baseColor, radius = radius, center = ep)
        val dirEnd = ep + Offset(cos(e.angleRad) * (radius + 10f), sin(e.angleRad) * (radius + 10f))
        drawLine(color = BoneWhite, start = ep, end = dirEnd, strokeWidth = 3f, cap = StrokeCap.Round)
        val hpRatio = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawRect(
            color = ObsidianBg,
            topLeft = ep - Offset(18f, radius + 12f),
            size = Size(36f, 5f)
        )
        drawRect(
            color = baseColor,
            topLeft = ep - Offset(18f, radius + 12f),
            size = Size(36f * hpRatio, 5f)
        )
    }

    // Projectiles
    snapshot.projectiles.forEach { pr ->
        val p1 = toScreen(pr.prevX, pr.prevY)
        val p2 = toScreen(pr.x, pr.y)
        val col = when {
            !pr.fromPlayer -> CombatRed
            pr.isPowered -> HitLime
            else -> AmberGoldBright
        }
        drawLine(color = col, start = p1, end = p2, strokeWidth = if (pr.fromPlayer) 4f else 3.5f, cap = StrokeCap.Round)
    }

    // Player Operator (shown on foot; inside vehicle when driving)
    val playerScreen = toScreen(snapshot.playerPos.x, snapshot.playerPos.y)
    if (snapshot.drivingVehicle == null) {
        val aimEnd = playerScreen + Offset(
            cos(snapshot.playerAngleRad) * 140f,
            sin(snapshot.playerAngleRad) * 140f
        )
        drawLine(
            color = AmberGold.copy(alpha = 0.35f),
            start = playerScreen,
            end = aimEnd,
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )
        drawCircle(
            color = AmberGold.copy(alpha = if (snapshot.abilityActiveRemaining > 0f) 0.40f else 0.18f),
            radius = 28f,
            center = playerScreen
        )
        drawCircle(color = AmberGoldBright, radius = 17f, center = playerScreen)
        drawCircle(color = ObsidianBg, radius = 17f, center = playerScreen, style = Stroke(width = 3f))
        val barrelTip = playerScreen + Offset(
            cos(snapshot.playerAngleRad) * 26f,
            sin(snapshot.playerAngleRad) * 26f
        )
        drawLine(color = BoneWhite, start = playerScreen, end = barrelTip, strokeWidth = 5f, cap = StrokeCap.Round)
    }

    if (snapshot.hitMarkerAlpha > 0.05f) {
        val a = snapshot.hitMarkerAlpha
        val c = HitLime.copy(alpha = a)
        val d1 = 10f
        val d2 = 22f
        drawLine(c, playerScreen + Offset(-d2, -d2), playerScreen + Offset(-d1, -d1), strokeWidth = 3.5f)
        drawLine(c, playerScreen + Offset(d2, -d2), playerScreen + Offset(d1, -d1), strokeWidth = 3.5f)
        drawLine(c, playerScreen + Offset(-d2, d2), playerScreen + Offset(-d1, d1), strokeWidth = 3.5f)
        drawLine(c, playerScreen + Offset(d2, d2), playerScreen + Offset(d1, d1), strokeWidth = 3.5f)
    }
}

@Composable
private fun TacticalMinimap(
    snapshot: ArenaSnapshot,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val scale = min(size.width, size.height) / snapshot.worldSize
        drawCircle(
            color = RadarGreen.copy(alpha = 0.6f),
            radius = snapshot.zoneRadius * scale,
            center = Offset(snapshot.zoneCenter.x * scale, snapshot.zoneCenter.y * scale),
            style = Stroke(width = 1.5f)
        )
        snapshot.obstacles.forEach { o ->
            drawRect(
                color = SageMuted.copy(alpha = 0.45f),
                topLeft = Offset(o.left * scale, o.top * scale),
                size = Size((o.right - o.left) * scale, (o.bottom - o.top) * scale)
            )
        }
        snapshot.cityPois.forEach { poi ->
            val job = snapshot.activeCityJob
            val col = when {
                job?.stage == CityJobStage.PICKUP && job.pickupPoi.id == poi.id -> IntelYellow
                job?.stage == CityJobStage.DELIVER && job.destPoi.id == poi.id -> RadarGreen
                else -> AntennaBlue
            }
            drawCircle(color = col, radius = 4.2f, center = Offset(poi.x * scale, poi.y * scale))
        }
        snapshot.vehicles.forEach { v ->
            drawRect(
                color = if (v.occupied) RadarGreen else AmberGold,
                topLeft = Offset(v.x * scale - 2.5f, v.y * scale - 2.5f),
                size = Size(5f, 5f)
            )
        }
        snapshot.pickups.filter { !it.collected && it.type == PickupType.INTEL }.forEach { pk ->
            drawCircle(color = IntelYellow, radius = 3.5f, center = Offset(pk.x * scale, pk.y * scale))
        }
        snapshot.extractionPos?.let { ext ->
            drawCircle(
                color = if (snapshot.extractionReady) RadarGreen else SageMuted,
                radius = 5f,
                center = Offset(ext.x * scale, ext.y * scale)
            )
        }
        snapshot.antennaPos?.let { ant ->
            drawCircle(color = AntennaBlue, radius = 5f, center = Offset(ant.x * scale, ant.y * scale))
        }
        snapshot.enemies.forEach { e ->
            val d = (Vec2(e.x, e.y) - snapshot.playerPos).length()
            if (snapshot.radarBoosted || d <= snapshot.radarRange) {
                drawCircle(color = CombatRed, radius = 3f, center = Offset(e.x * scale, e.y * scale))
            }
        }
        drawCircle(
            color = AmberGoldBright,
            radius = 4.5f,
            center = Offset(snapshot.playerPos.x * scale, snapshot.playerPos.y * scale)
        )
    }
}

@Composable
private fun PostOperationOverlay(
    snapshot: ArenaSnapshot,
    mode: OperationMode,
    difficulty: DifficultyLevel,
    outcome: OperationOutcomeSummary?,
    onBackToLobby: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.90f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = OliveSurface,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(0.92f)
                .border(
                    1.5.dp,
                    if (snapshot.victory) RadarGreen else CombatRed,
                    RoundedCornerShape(12.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "RELATÓRIO PÓS-OPERAÇÃO · ${mode.title}",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGold
                )
                Text(
                    text = if (snapshot.victory) "OPERAÇÃO CONCLUÍDA" else "BAIXA EM CAMPO",
                    style = MaterialTheme.typography.displayMedium,
                    color = if (snapshot.victory) RadarGreen else CombatRed
                )
                Text(
                    text = snapshot.finishReason,
                    style = MaterialTheme.typography.bodyLarge,
                    color = BoneWhite
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutcomeStatBox("ABATES", "${snapshot.kills}", Modifier.weight(1f))
                    OutcomeStatBox("TEMPO", "${snapshot.elapsedSeconds}s", Modifier.weight(1f))
                    OutcomeStatBox(
                        if (mode == OperationMode.INDEPENDENT) "CRÉD. URB" else "DIFICULDADE",
                        if (mode == OperationMode.INDEPENDENT) "+${snapshot.cityCreditsEarned}" else difficulty.label,
                        Modifier.weight(1f)
                    )
                }

                if (outcome != null) {
                    Surface(
                        color = OliveSurfaceHigh,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "+${outcome.xpEarned} XP DE COMBATE · +${outcome.pointsEarned} CRÉDITOS FZ",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGoldBright
                            )
                            if (outcome.leveledUp) {
                                Text(
                                    text = "PROMOÇÃO! Nível ${outcome.newLevel} alcançado.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RadarGreen
                                )
                            }
                            if (outcome.unlockedNextPhase) {
                                Text(
                                    text = "NOVA FASE DA CAMPANHA LIBERADA!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmberGoldBright
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onBackToLobby,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("return_to_hangar_button")
                ) {
                    Text("VOLTAR AO HANGAR DA ILHA")
                }
            }
        }
    }
}

@Composable
private fun OutcomeStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianBg,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.border(1.dp, GridHairline, RoundedCornerShape(6.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SageMuted)
            Text(value, style = MaterialTheme.typography.titleLarge, color = BoneWhite)
        }
    }
}
