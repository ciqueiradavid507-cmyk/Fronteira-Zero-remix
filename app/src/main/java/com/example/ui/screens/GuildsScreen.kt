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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GuildBannerColor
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

@Composable
fun GuildsScreen(
    uiState: FronteiraUiState,
    onCreateGuild: (code: String, name: String, tag: String, bannerColor: String) -> Unit,
    onJoinGuild: (code: String) -> Unit,
    onUpgradeEmblem: () -> Unit,
    onLeaveGuild: () -> Unit,
    modifier: Modifier = Modifier
) {
    var createCode by remember { mutableStateOf("") }
    var createName by remember { mutableStateOf("") }
    var createTag by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(GuildBannerColor.AMBER) }
    var joinCode by remember { mutableStateOf("") }

    val profile = uiState.profile
    val guild = uiState.myGuild
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AmberGold,
        unfocusedBorderColor = GridHairline,
        focusedTextColor = BoneWhite,
        unfocusedTextColor = BoneWhite,
        focusedLabelColor = AmberGoldBright,
        unfocusedLabelColor = SageMuted,
        cursorColor = AmberGoldBright
    )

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
                    Text("CENTRAL DE GUILDAS", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                    Text("BRASÕES DE FUNDADOR & RECOMPENSAS · FIRESTORE", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                }
            }

            // Founder Seal & Urban Economy Card
            item {
                val unlocked = profile.founderSealUnlocked
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (unlocked) AmberGold else GridHairline,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = "Selo de Fundador",
                                    tint = if (unlocked) AmberGoldBright else SageMuted,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text("SELO DE FUNDADOR FZ", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                    Text(
                                        text = if (unlocked) "HONRARIA DESBLOQUEADA" else "FUNDE UMA GUILDA PARA LIBERAR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) RadarGreen else SageMuted
                                    )
                                }
                            }
                            Surface(
                                color = if (unlocked) RadarGreen.copy(alpha = 0.2f) else OliveSurfaceHigh,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (unlocked) "ATIVO" else "BLOQUEADO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) RadarGreen else SageMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RewardKpiTile("CRÉDITOS FZ", "${profile.points}", Modifier.weight(1f))
                            RewardKpiTile("CIDADE LIVRE", "${profile.cityCredits}", Modifier.weight(1f))
                            RewardKpiTile("ENTREGAS", "${profile.cityDeliveries}", Modifier.weight(1f))
                        }

                        Text(
                            text = "Recompensa da Unidade: Fundadores exibem o brasão em operações e desbloqueiam melhorias de estandarte até o nível 5.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageMuted
                        )
                    }
                }
            }

            if (guild != null) {
                val bannerEnum = GuildBannerColor.entries.firstOrNull { it.name == guild.bannerColor } ?: GuildBannerColor.AMBER
                val accent = Color(bannerEnum.hex)
                val isOwner = guild.ownerUid == profile.userId

                item {
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, accent, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        color = accent.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .border(1.dp, accent, RoundedCornerShape(8.dp))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Shield, contentDescription = null, tint = accent)
                                        }
                                    }
                                    Column {
                                        Text("[${guild.tag}] ${guild.name}", style = MaterialTheme.typography.headlineMedium, color = BoneWhite)
                                        Text("CÓDIGO: ${guild.id} · ${bannerEnum.label}", style = MaterialTheme.typography.labelSmall, color = accent)
                                    }
                                }
                                if (isOwner) {
                                    Surface(color = AmberGold, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "FUNDADOR",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RewardKpiTile("BRASÃO", "NV ${guild.emblemTier}/5", Modifier.weight(1f))
                                RewardKpiTile("MEMBROS", "${guild.memberUids.size}/20", Modifier.weight(1f))
                                RewardKpiTile("PONTOS", "${guild.totalScore}", Modifier.weight(1f))
                            }

                            if (isOwner) {
                                val nextCost = guild.emblemTier * 200L
                                val maxed = guild.emblemTier >= 5L
                                Button(
                                    onClick = onUpgradeEmblem,
                                    enabled = !maxed && profile.points >= nextCost,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("upgrade_emblem_button")
                                ) {
                                    Icon(Icons.Default.Stars, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (maxed) "BRASÃO NO NÍVEL MÁXIMO" else "APRIMORAR BRASÃO ($nextCost CRÉDITOS FZ)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onLeaveGuild,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("leave_guild_button")
                            ) {
                                Text(
                                    text = if (isOwner) "DISSOLVER GUILDA" else "SAIR DA GUILDA",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CombatRed
                                )
                            }
                        }
                    }
                }
            } else {
                // Create Guild Card
                item {
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GridHairline, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = AmberGoldBright)
                                Text("FUNDAR NOVA GUILDA", style = MaterialTheme.typography.titleLarge, color = BoneWhite)
                            }
                            Text(
                                text = "Crie um código único para reunir aliados e desbloquear o Selo de Fundador.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageMuted
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = createCode,
                                    onValueChange = { createCode = it.uppercase().take(24) },
                                    label = { Text("Código (ex: DELTA01)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("create_guild_code_input")
                                )
                                OutlinedTextField(
                                    value = createTag,
                                    onValueChange = { createTag = it.uppercase().take(5) },
                                    label = { Text("Sigla (2-5)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(0.75f).testTag("create_guild_tag_input")
                                )
                            }

                            OutlinedTextField(
                                value = createName,
                                onValueChange = { createName = it.take(40) },
                                label = { Text("Nome da Guilda") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("create_guild_name_input")
                            )

                            Text("COR DO BRASÃO", style = MaterialTheme.typography.labelSmall, color = SageMuted)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(GuildBannerColor.entries) { colorOpt ->
                                    val active = colorOpt == selectedColor
                                    val c = Color(colorOpt.hex)
                                    FilterChip(
                                        selected = active,
                                        onClick = { selectedColor = colorOpt },
                                        label = { Text(colorOpt.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = c,
                                            selectedLabelColor = ObsidianBg,
                                            containerColor = OliveSurfaceHigh,
                                            labelColor = BoneWhite
                                        )
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onCreateGuild(createCode, createName, createTag, selectedColor.name)
                                },
                                enabled = createCode.trim().length >= 3 && createName.trim().length >= 3 && createTag.trim().length >= 2,
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("create_guild_button")
                            ) {
                                Text("FUNDAR GUILDA E LIBERAR SELO", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                // Join Guild Card
                item {
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GridHairline, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = RadarGreen)
                                Text("ENTRAR EM GUILDA POR CÓDIGO", style = MaterialTheme.typography.titleLarge, color = BoneWhite)
                            }
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { joinCode = it.uppercase().take(24) },
                                label = { Text("Código da Guilda") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("join_guild_code_input")
                            )
                            OutlinedButton(
                                onClick = { onJoinGuild(joinCode) },
                                enabled = joinCode.trim().length >= 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("join_guild_button")
                            ) {
                                Text("INGRESSAR NA GUILDA", style = MaterialTheme.typography.labelLarge, color = RadarGreen)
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
private fun RewardKpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = OliveSurfaceHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.border(1.dp, GridHairline, RoundedCornerShape(8.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SageMuted)
            Text(value, style = MaterialTheme.typography.titleMedium, color = AmberGoldBright)
        }
    }
}
