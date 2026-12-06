package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttachmentSlot
import com.example.data.remote.WeaponLoadoutDoc
import com.example.model.FronteiraCatalog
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
fun ArsenalScreen(
    uiState: FronteiraUiState,
    onEquipWeapon: (String) -> Unit,
    onUpgradeAttachment: (String, AttachmentSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedWeaponId by remember(uiState.profile.equippedWeaponId) {
        mutableStateOf(uiState.profile.equippedWeaponId)
    }
    val loadoutMap = uiState.loadouts.associateBy { it.weaponId }
    val selectedSpec = FronteiraCatalog.weaponById(inspectedWeaponId)
    val selectedLoadout = loadoutMap[inspectedWeaponId] ?: WeaponLoadoutDoc(weaponId = inspectedWeaponId)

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SEU ARSENAL", style = MaterialTheme.typography.headlineLarge, color = BoneWhite)
                        Text("ILHA DE CINZAS · BANCADA TÁTICA", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                    }
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    ) {
                        Text(
                            text = "${uiState.profile.points} CRÉDITOS",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberGoldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Armory Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, GridHairline, RoundedCornerShape(12.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_arsenal_bench),
                        contentDescription = "Bancada de armas Fronteira Zero",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(ObsidianBg.copy(alpha = 0.25f), ObsidianBg.copy(alpha = 0.92f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(selectedSpec.category, style = MaterialTheme.typography.labelSmall, color = AmberGold)
                        Text(
                            text = "${selectedSpec.name} · ${selectedLoadout.killsWithWeapon} ABATES",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BoneWhite
                        )
                    }
                }
            }

            // Weapon Cards
            items(FronteiraCatalog.weapons, key = { it.id }) { weapon ->
                val equipped = uiState.profile.equippedWeaponId == weapon.id
                val inspected = inspectedWeaponId == weapon.id
                val wLoadout = loadoutMap[weapon.id] ?: WeaponLoadoutDoc(weapon.id)
                Surface(
                    color = if (inspected) AmberContainer.copy(alpha = 0.36f) else OliveSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (inspected) 1.5.dp else 1.dp,
                            color = if (inspected) AmberGold else GridHairline,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { inspectedWeaponId = weapon.id }
                        .testTag("weapon_card_${weapon.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(weapon.category, style = MaterialTheme.typography.labelSmall, color = AmberGold)
                            Text(weapon.name, style = MaterialTheme.typography.headlineMedium, color = BoneWhite)
                            Text(
                                text = "Carregador: ${weapon.magSize} · Reserva: ${weapon.reserveMax} · Abates: ${wLoadout.killsWithWeapon}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageMuted
                            )
                        }
                        if (equipped) {
                            Surface(
                                color = RadarGreen.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.border(1.dp, RadarGreen, RoundedCornerShape(6.dp))
                            ) {
                                Text(
                                    text = "EQUIPADA",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RadarGreen,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    inspectedWeaponId = weapon.id
                                    onEquipWeapon(weapon.id)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                modifier = Modifier.testTag("equip_${weapon.id.lowercase()}")
                            ) {
                                Text("EQUIPAR", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Ballistics & Attachment Upgrades for Inspected Weapon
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "BALÍSTICA E MÓDULOS · ${selectedSpec.name}",
                            style = MaterialTheme.typography.titleLarge,
                            color = AmberGoldBright
                        )
                        Text(
                            text = selectedSpec.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SageMuted
                        )

                        StatBar("DANO", (selectedSpec.statDamage + selectedLoadout.barrelLevel.toInt() * 0.08f).coerceAtMost(1f))
                        StatBar("CADÊNCIA", selectedSpec.statFireRate)
                        StatBar("PRECISÃO", (selectedSpec.statPrecision + selectedLoadout.opticLevel.toInt() * 0.08f).coerceAtMost(1f))
                        StatBar("ALCANCE", (selectedSpec.statRange + selectedLoadout.opticLevel.toInt() * 0.08f).coerceAtMost(1f))

                        Spacer(Modifier.height(4.dp))
                        Text("APRIMORAMENTOS DE CAMPO", style = MaterialTheme.typography.titleMedium, color = BoneWhite)

                        AttachmentRow(
                            slot = AttachmentSlot.OPTIC,
                            tier = selectedLoadout.opticLevel.toInt(),
                            effect = "+14% Alcance / -22% Dispersão",
                            points = uiState.profile.points.toInt(),
                            onUpgrade = { onUpgradeAttachment(selectedSpec.id, AttachmentSlot.OPTIC) }
                        )
                        AttachmentRow(
                            slot = AttachmentSlot.BARREL,
                            tier = selectedLoadout.barrelLevel.toInt(),
                            effect = "+12% Dano por projétil",
                            points = uiState.profile.points.toInt(),
                            onUpgrade = { onUpgradeAttachment(selectedSpec.id, AttachmentSlot.BARREL) }
                        )
                        AttachmentRow(
                            slot = AttachmentSlot.MAGAZINE,
                            tier = selectedLoadout.magazineLevel.toInt(),
                            effect = "+Capacidade do carregador",
                            points = uiState.profile.points.toInt(),
                            onUpgrade = { onUpgradeAttachment(selectedSpec.id, AttachmentSlot.MAGAZINE) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SageMuted)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
        }
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            color = AmberGold,
            trackColor = GridHairline,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun AttachmentRow(
    slot: AttachmentSlot,
    tier: Int,
    effect: String,
    points: Int,
    onUpgrade: () -> Unit
) {
    val maxed = tier >= 2
    val cost = (tier + 1) * 150
    Surface(
        color = OliveSurfaceHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${slot.label} · NÍVEL $tier / 2", style = MaterialTheme.typography.labelLarge, color = BoneWhite)
                Text(effect, style = MaterialTheme.typography.bodyMedium, color = SageMuted)
            }
            if (maxed) {
                Text("MÁXIMO", style = MaterialTheme.typography.labelLarge, color = RadarGreen)
            } else {
                OutlinedButton(
                    onClick = onUpgrade,
                    enabled = points >= cost,
                    modifier = Modifier.testTag("upgrade_${slot.name.lowercase()}")
                ) {
                    Text("$cost PTS", style = MaterialTheme.typography.labelLarge, color = if (points >= cost) AmberGoldBright else SageMuted)
                }
            }
        }
    }
}
