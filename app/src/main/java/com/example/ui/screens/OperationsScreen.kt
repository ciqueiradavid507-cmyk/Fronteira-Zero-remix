package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DifficultyLevel
import com.example.model.FronteiraCatalog
import com.example.model.OperationMode
import com.example.ui.FronteiraUiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.GridHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OliveSurface
import com.example.ui.theme.OliveSurfaceHigh
import com.example.ui.theme.RadarGreen
import com.example.ui.theme.SageMuted

@Composable
fun OperationsScreen(
    uiState: FronteiraUiState,
    onSelectMode: (OperationMode) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectCampaignPhase: (Int) -> Unit,
    onNavigateToArsenal: () -> Unit,
    onToggleSound: () -> Unit,
    onSignOut: () -> Unit,
    onLaunchOperation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHowToPlay by remember { mutableStateOf(false) }
    val operator = FronteiraCatalog.operatorById(uiState.profile.operatorId)
    val levelInt = uiState.profile.level.toInt()
    val rank = FronteiraCatalog.rankForLevel(levelInt)
    val nextLevelXp = levelInt * 1000
    val xpProgress = (uiState.profile.xp.toFloat() / nextLevelXp.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Tactical Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = AmberGold,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "FZ",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ObsidianBg
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "FRONTEIRA ZERO",
                                style = MaterialTheme.typography.headlineMedium,
                                color = BoneWhite
                            )
                            Text(
                                text = "TACTICAL SURVIVAL · V. 2.8.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.profile.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = "Alternar áudio",
                                tint = SageMuted
                            )
                        }
                        IconButton(
                            onClick = { showHowToPlay = true },
                            modifier = Modifier.testTag("how_to_play_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.HelpOutline,
                                contentDescription = "Como jogar",
                                tint = AmberGoldBright
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sair da conta",
                                tint = SageMuted
                            )
                        }
                    }
                }
            }

            // Hero Hangar Card
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OliveSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_island_hero),
                            contentDescription = "Ilha de Cinzas ao pôr do sol",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianBg.copy(alpha = 0.94f),
                                            ObsidianBg.copy(alpha = 0.72f),
                                            ObsidianBg.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "HANGAR DA ILHA · NUVEM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGoldBright
                                    )
                                    if (uiState.profile.founderSealUnlocked) {
                                        Surface(color = AmberGold, shape = RoundedCornerShape(4.dp)) {
                                            Text(
                                                text = "FUNDADOR",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ObsidianBg,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${operator.callsign} · ${operator.role}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BoneWhite
                                )
                                Text(
                                    text = "Conta: ${uiState.profile.callsign} · ${operator.abilityName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SageMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${rank.label.uppercase()} · NV ${levelInt} · ${uiState.profile.points} FZ · ${uiState.profile.cityCredits} URB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberGold
                                )
                                LinearProgressIndicator(
                                    progress = { xpProgress },
                                    color = AmberGold,
                                    trackColor = GridHairline,
                                    modifier = Modifier
                                        .fillMaxWidth(0.88f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = "${uiState.profile.xp} / $nextLevelXp XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SageMuted
                                )
                            }

                            Spacer(Modifier.width(10.dp))
                            Image(
                                painter = painterResource(id = R.drawable.img_operator_vulture),
                                contentDescription = "Operador ${operator.callsign}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(178.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }

            // Section Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "01 / ESCOLHA SUA OPERAÇÃO",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BoneWhite
                        )
                        Text(
                            text = "Operações táticas e Cidade Livre na Ilha de Cinzas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageMuted
                        )
                    }
                    Surface(
                        color = OliveSurfaceHigh,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "SOLO VS. IA",
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Mode Cards
            items(OperationMode.entries, key = { it.name }) { mode ->
                val selected = mode == uiState.selectedMode
                OperationModeCard(
                    mode = mode,
                    selected = selected,
                    onClick = { onSelectMode(mode) }
                )
            }

            // Campaign Phases Selector when CAMPAIGN is selected
            item {
                AnimatedVisibility(visible = uiState.selectedMode == OperationMode.CAMPAIGN) {
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AmberGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "FASES DA CAMPANHA NA ILHA",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberGoldBright
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(FronteiraCatalog.campaignPhases) { phase ->
                                    val unlocked = phase.id <= uiState.profile.unlockedCampaignPhase
                                    val active = phase.id == uiState.selectedCampaignPhase
                                    FilterChip(
                                        selected = active,
                                        onClick = { onSelectCampaignPhase(phase.id) },
                                        label = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (!unlocked) {
                                                    Icon(
                                                        Icons.Default.Lock,
                                                        contentDescription = "Bloqueada",
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                }
                                                Text("FASE ${phase.id}")
                                            }
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AmberGold,
                                            selectedLabelColor = ObsidianBg,
                                            containerColor = OliveSurfaceHigh,
                                            labelColor = if (unlocked) BoneWhite else SageMuted
                                        ),
                                        modifier = Modifier.testTag("campaign_phase_${phase.id}")
                                    )
                                }
                            }
                            val currentPhase = FronteiraCatalog.phaseById(uiState.selectedCampaignPhase)
                            Text(
                                text = "${currentPhase.tag} · ${currentPhase.name.uppercase()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = BoneWhite
                            )
                            Text(
                                text = currentPhase.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageMuted
                            )
                        }
                    }
                }
            }

            // Deployment Bar & Launch CTA
            item {
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GridHairline, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("OPERAÇÃO SELECIONADA", style = MaterialTheme.typography.labelSmall, color = SageMuted)
                                    Text(
                                        text = "${uiState.selectedMode.title} · SOLO",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BoneWhite
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onNavigateToArsenal,
                                modifier = Modifier.testTag("deployment_loadout_button")
                            ) {
                                Text(
                                    text = "ARMA: ${uiState.profile.equippedWeaponId}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberGoldBright
                                )
                            }
                        }

                        // Difficulty Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DIFICULDADE:", style = MaterialTheme.typography.labelMedium, color = SageMuted)
                            DifficultyLevel.entries.forEach { diff ->
                                val isSel = diff == uiState.selectedDifficulty
                                FilterChip(
                                    selected = isSel,
                                    onClick = { onSelectDifficulty(diff) },
                                    label = { Text(diff.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberContainer,
                                        selectedLabelColor = AmberGoldBright,
                                        containerColor = ObsidianBg,
                                        labelColor = SageMuted
                                    ),
                                    modifier = Modifier.testTag("difficulty_${diff.name.lowercase()}")
                                )
                            }
                        }

                        Button(
                            onClick = onLaunchOperation,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberGold,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("launch_operation_button")
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("INICIAR OPERAÇÃO", style = MaterialTheme.typography.titleMedium)
                                Text("PREPARE-SE PARA SOBREVIVER", style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showHowToPlay) {
        AlertDialog(
            onDismissRequest = { showHowToPlay = false },
            containerColor = OliveSurface,
            titleContentColor = AmberGoldBright,
            textContentColor = BoneWhite,
            title = { Text("MANUAL DE SOBREVIVÊNCIA", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Controle Esquerdo: mova o operador ou pilote veículos militares.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Controle Direito / DISPARAR: arraste para mirar em 360° ou segure DISPARAR para travar no alvo mais próximo.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Veículos Militares: aproxime-se de uma viatura e toque em EMBARCAR para dirigir em KM/H, usar zoom e atropelar hostis.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Modo Independente (Cidade Livre): aceite contratos urbanos, retire na origem e entregue no destino evitando disparos.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Guildas & Selo de Fundador: crie ou entre por código na aba Guildas para liberar brasões e progresso na nuvem.", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showHowToPlay = false }) {
                    Text("ENTENDIDO", color = AmberGoldBright)
                }
            }
        )
    }
}

@Composable
private fun OperationModeCard(
    mode: OperationMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) AmberContainer.copy(alpha = 0.48f) else OliveSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) AmberGold else GridHairline,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag("mode_card_${mode.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(mode.code, style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    Text("·", color = SageMuted)
                    Text(mode.tag, style = MaterialTheme.typography.labelSmall, color = SageMuted)
                    if (mode.recommended) {
                        Surface(
                            color = AmberGold,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "RECOMENDADO",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (selected) AmberGoldBright else BoneWhite
                )
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SageMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(mode.metaLeft, style = MaterialTheme.typography.labelSmall, color = RadarGreen)
                    Text(mode.metaRight, style = MaterialTheme.typography.labelSmall, color = AmberGold)
                }
            }

            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) AmberGold else OliveSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = "Selecionado", tint = ObsidianBg, modifier = Modifier.size(20.dp))
                } else {
                    Text(mode.code, style = MaterialTheme.typography.labelLarge, color = SageMuted)
                }
            }
        }
    }
}
