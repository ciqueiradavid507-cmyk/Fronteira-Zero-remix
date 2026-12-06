package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.FronteiraUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CombatRed
import com.example.ui.theme.GridHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OliveSurface
import com.example.ui.theme.OliveSurfaceHigh
import com.example.ui.theme.RadarGreen
import com.example.ui.theme.SageMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    uiState: FronteiraUiState,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("HISTÓRICO DE OPERAÇÕES", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                        Text("DOSSIÊ DA UNIDADE · NUVEM FIRESTORE", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                    }
                    if (uiState.records.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Text("LIMPAR", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Summary KPIs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryStatTile("OPERAÇÕES", "${uiState.records.size}", Modifier.weight(1f))
                    HistoryStatTile("VITÓRIAS", "${uiState.profile.missionsCompleted}", Modifier.weight(1f))
                    HistoryStatTile("ABATES", "${uiState.profile.totalKills}", Modifier.weight(1f))
                    HistoryStatTile("FASE CAMP.", "${uiState.profile.unlockedCampaignPhase}/4", Modifier.weight(1f))
                }
            }

            if (uiState.records.isEmpty()) {
                item {
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GridHairline, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Text("NENHUMA OPERAÇÃO REGISTRADA", style = MaterialTheme.typography.titleLarge, color = BoneWhite)
                            Text(
                                text = "Inicie uma operação em Battle Royale, Extração, Campanha ou Contenção para registrar seu desempenho em campo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageMuted
                            )
                        }
                    }
                }
            } else {
                items(uiState.records, key = { it.id }) { rec ->
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (rec.victory) RadarGreen.copy(alpha = 0.55f) else CombatRed.copy(alpha = 0.45f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (rec.victory) RadarGreen.copy(alpha = 0.18f) else CombatRed.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (rec.victory) "VITÓRIA" else "BAIXA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rec.victory) RadarGreen else CombatRed,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = rec.modeName + if (rec.phaseId > 0L) " · FASE ${rec.phaseId}" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BoneWhite
                                    )
                                }
                                Text(
                                    text = rec.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Agora",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SageMuted
                                )
                            }
                            Text(rec.summaryText, style = MaterialTheme.typography.bodyMedium, color = SageMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("ARMA: ${rec.weaponUsed}", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                                Text("ABATES: ${rec.kills}", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
                                Text("TEMPO: ${rec.durationSeconds}s", style = MaterialTheme.typography.labelSmall, color = SageMuted)
                                Text("+${rec.xpEarned} XP", style = MaterialTheme.typography.labelSmall, color = AmberGoldBright)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HistoryStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = OliveSurfaceHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.border(1.dp, GridHairline, RoundedCornerShape(8.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SageMuted)
            Text(value, style = MaterialTheme.typography.titleLarge, color = AmberGoldBright)
        }
    }
}
