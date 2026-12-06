package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.remote.SquadRecruitDoc
import com.example.model.BaseDivision
import com.example.model.FronteiraCatalog
import com.example.model.PersonnelRole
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
fun BaseScreen(
    uiState: FronteiraUiState,
    onSelectOperator: (String) -> Unit,
    onRecruitSoldier: () -> Unit,
    onTrainRecruit: (SquadRecruitDoc, isPhysical: Boolean) -> Unit,
    onAssignRole: (SquadRecruitDoc, PersonnelRole) -> Unit,
    modifier: Modifier = Modifier
) {
    val levelInt = uiState.profile.level.toInt()
    val currentRank = FronteiraCatalog.rankForLevel(levelInt)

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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("OPERADOR & BASE MILITAR", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                    Text("DOSSIÊ DO OPERADOR · UNIDADE FZ", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                }
            }

            // Operator Selector
            item {
                Text("OPERADORES DA UNIDADE FZ", style = MaterialTheme.typography.titleLarge, color = BoneWhite)
            }
            items(FronteiraCatalog.operators, key = { it.id }) { op ->
                val selected = uiState.profile.operatorId == op.id
                Surface(
                    color = if (selected) AmberContainer.copy(alpha = 0.42f) else OliveSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) AmberGold else GridHairline,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectOperator(op.id) }
                        .testTag("operator_card_${op.id.lowercase()}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${op.callsign} · ${op.role}", style = MaterialTheme.typography.headlineMedium, color = if (selected) AmberGoldBright else BoneWhite)
                            if (selected) {
                                Text("EM SERVIÇO", style = MaterialTheme.typography.labelSmall, color = RadarGreen)
                            }
                        }
                        Text(op.uniform, style = MaterialTheme.typography.labelSmall, color = AmberGold)
                        Text("Habilidade (Q): ${op.abilityName} — ${op.abilityDescription}", style = MaterialTheme.typography.bodyMedium, color = SageMuted)
                    }
                }
            }

            // Combat Rank Ladder
            item {
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GridHairline, RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PATENTE DE COMBATE · ${currentRank.label.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberGoldBright
                        )
                        Text(
                            text = "Nível ${uiState.profile.level} · ${uiState.profile.totalKills} abates · ${uiState.profile.missionsCompleted} operações vencidas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageMuted
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(FronteiraCatalog.combatRanks) { rank ->
                                val reached = levelInt >= rank.minLevel
                                val isCurrent = rank.id == currentRank.id
                                Surface(
                                    color = if (isCurrent) AmberGold else OliveSurfaceHigh,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.border(
                                        1.dp,
                                        if (reached) AmberGold else GridHairline,
                                        RoundedCornerShape(6.dp)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(
                                            text = rank.label.uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isCurrent) ObsidianBg else BoneWhite
                                        )
                                        Text(
                                            text = "NV. ${rank.minLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) ObsidianBg else SageMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Base Militar Squad Management
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BASE MILITAR · EFETIVO (${uiState.recruits.size}/4)", style = MaterialTheme.typography.titleLarge, color = BoneWhite)
                        Text("Militares com TAF e Tiro aprovados concedem bônus ativos em campo.", style = MaterialTheme.typography.bodyMedium, color = SageMuted)
                    }
                    Button(
                        onClick = onRecruitSoldier,
                        enabled = uiState.recruits.size < 4,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                        modifier = Modifier.testTag("recruit_soldier_button")
                    ) {
                        Text("RECRUTAR", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Division Bonus Summary
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BaseDivision.entries) { div ->
                        val active = uiState.recruits.any { r ->
                            r.physicalPassed && r.shootingPassed &&
                                runCatching { PersonnelRole.valueOf(r.roleName).division == div }.getOrDefault(false)
                        }
                        Surface(
                            color = if (active) RadarGreen.copy(alpha = 0.14f) else OliveSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(
                                1.dp,
                                if (active) RadarGreen else GridHairline,
                                RoundedCornerShape(8.dp)
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(div.label, style = MaterialTheme.typography.labelLarge, color = if (active) RadarGreen else SageMuted)
                                Text(div.bonusLabel, style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                            }
                        }
                    }
                }
            }

            items(uiState.recruits, key = { it.id }) { recruit ->
                val isTraining = uiState.trainingInProgressRecruitId == recruit.id
                val role = runCatching { PersonnelRole.valueOf(recruit.roleName) }.getOrDefault(PersonnelRole.RECRUTA)
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GridHairline, RoundedCornerShape(10.dp))
                        .testTag("recruit_card_${recruit.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(recruit.fullName, style = MaterialTheme.typography.titleLarge, color = BoneWhite)
                                Text("${recruit.codeId} · ${role.label} (${role.division.label})", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                            }
                            Text(
                                text = "TAF ${if (recruit.physicalPassed) "✓" else "·"}  TIRO ${if (recruit.shootingPassed) "✓" else "·"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (recruit.physicalPassed && recruit.shootingPassed) RadarGreen else AmberGoldBright
                            )
                        }
                        Text(recruit.activityStatus, style = MaterialTheme.typography.bodyMedium, color = SageMuted)

                        if (isTraining) {
                            LinearProgressIndicator(
                                color = AmberGold,
                                trackColor = GridHairline,
                                modifier = Modifier.fillMaxWidth().height(6.dp)
                            )
                            Text("TREINAMENTO EM EXECUÇÃO...", style = MaterialTheme.typography.labelSmall, color = AmberGoldBright)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!recruit.physicalPassed) {
                                    OutlinedButton(
                                        onClick = { onTrainRecruit(recruit, true) },
                                        modifier = Modifier.testTag("train_taf_${recruit.id}")
                                    ) {
                                        Text("TREINAR TAF", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (!recruit.shootingPassed) {
                                    OutlinedButton(
                                        onClick = { onTrainRecruit(recruit, false) },
                                        modifier = Modifier.testTag("train_tiro_${recruit.id}")
                                    ) {
                                        Text("TREINAR TIRO", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        if (recruit.physicalPassed && recruit.shootingPassed) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(PersonnelRole.entries.filter { it != PersonnelRole.RECRUTA }) { candidateRole ->
                                    FilterChip(
                                        selected = role == candidateRole,
                                        onClick = { onAssignRole(recruit, candidateRole) },
                                        label = { Text(candidateRole.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AmberGold,
                                            selectedLabelColor = ObsidianBg,
                                            containerColor = OliveSurfaceHigh,
                                            labelColor = BoneWhite
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
