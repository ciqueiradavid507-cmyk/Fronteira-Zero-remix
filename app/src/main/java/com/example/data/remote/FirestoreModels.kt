package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class OperatorProfileDoc(
    val userId: String = "",
    val callsign: String = "VULTURE",
    val operatorId: String = "VULTURE",
    val equippedWeaponId: String = "M4A1",
    val xp: Long = 0L,
    val level: Long = 1L,
    val points: Long = 0L,
    val totalKills: Long = 0L,
    val missionsCompleted: Long = 0L,
    val unlockedCampaignPhase: Long = 1L,
    val cityCredits: Long = 500L,
    val cityDeliveries: Long = 0L,
    val cityJobsCompleted: Long = 0L,
    val guildId: String = "",
    val founderSealUnlocked: Boolean = false,
    val soundEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeaponLoadoutDoc(
    val weaponId: String = "M4A1",
    val opticLevel: Long = 0L,
    val barrelLevel: Long = 0L,
    val magazineLevel: Long = 0L,
    val killsWithWeapon: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadRecruitDoc(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val codeId: String = "",
    val roleName: String = "RECRUTA",
    val physicalPassed: Boolean = false,
    val shootingPassed: Boolean = false,
    val activityStatus: String = "AGUARDANDO ORDENS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OperationRecordDoc(
    @DocumentId val id: String = "",
    val modeName: String = "",
    val modeCode: String = "",
    val difficultyName: String = "REGULAR",
    val phaseId: Long = 0L,
    val weaponUsed: String = "M4A1",
    val victory: Boolean = false,
    val kills: Long = 0L,
    val durationSeconds: Long = 0L,
    val xpEarned: Long = 0L,
    val summaryText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GuildDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val bannerColor: String = "AMBER",
    val emblemTier: Long = 1L,
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val totalScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
