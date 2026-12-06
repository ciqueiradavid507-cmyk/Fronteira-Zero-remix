package com.example.game

import com.example.model.CityJobKind
import com.example.model.WeaponSpec

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
    fun length(): Float = kotlin.math.sqrt(x * x + y * y)
    fun normalized(): Vec2 {
        val len = length()
        return if (len > 0.0001f) Vec2(x / len, y / len) else Vec2(0f, 0f)
    }
}

data class ObstacleRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val label: String = "",
    val isWater: Boolean = false
)

data class PlayerBarrier(
    val id: Int,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val hp: Float = 160f,
    val maxHp: Float = 160f
)

data class VehicleUnit(
    val id: Int,
    val name: String,
    val x: Float,
    val y: Float,
    val angleRad: Float = -1.57f,
    val speed: Float = 0f,
    val maxSpeed: Float = 380f,
    val hp: Float = 320f,
    val maxHp: Float = 320f,
    val occupied: Boolean = false
)

data class CityPoi(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float
)

enum class CityJobStage {
    PICKUP,
    DELIVER
}

data class ActiveCityJob(
    val kind: CityJobKind,
    val stage: CityJobStage,
    val pickupPoi: CityPoi,
    val destPoi: CityPoi
)

enum class TacticalSoundEvent {
    SHOT_M4A1,
    SHOT_MP5,
    SHOT_L96,
    SHOT_P226,
    HIT,
    RELOAD,
    ZONE_ALERT,
    VEHICLE_ENTER
}

enum class EnemyArchetype {
    RIFLEMAN,
    SCOUT,
    HEAVY,
    ZOMBIE,
    MUTANT,
    BOSS,
    TARGET_DUMMY
}

data class EnemyUnit(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angleRad: Float = 0f,
    val hp: Float,
    val maxHp: Float,
    val speed: Float,
    val attackRange: Float,
    val damage: Float,
    val fireCooldown: Float = 0f,
    val archetype: EnemyArchetype,
    val patrolOrigin: Vec2,
    val patrolPhase: Float = 0f,
    val hitFlash: Float = 0f
)

data class Projectile(
    val id: Int,
    val x: Float,
    val y: Float,
    val prevX: Float,
    val prevY: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val fromPlayer: Boolean,
    val distanceLeft: Float,
    val isPowered: Boolean = false
)

enum class PickupType {
    MEDKIT,
    AMMO,
    INTEL
}

data class WorldPickup(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: PickupType,
    val collected: Boolean = false
)

data class FloatingNumber(
    val id: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val isCritical: Boolean,
    val ttl: Float = 0.75f
)

data class WeaponSlotState(
    val spec: WeaponSpec,
    val ammoInMag: Int,
    val maxMag: Int,
    val reserveAmmo: Int,
    val damageMult: Float,
    val rangeMult: Float,
    val spreadMult: Float
)

data class ArenaSnapshot(
    val worldSize: Float = 1600f,
    val playerPos: Vec2 = Vec2(800f, 1280f),
    val playerAngleRad: Float = -1.57f,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val shield: Float = 25f,
    val maxShield: Float = 50f,
    val stamina: Float = 1f,
    val sprinting: Boolean = false,
    val healingProgress: Float = 0f,
    val isHealing: Boolean = false,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val medkits: Int = 3,
    val barriersRemaining: Int = 2,
    val abilityCooldown: Float = 0f,
    val abilityMaxCooldown: Float = 14f,
    val abilityActiveRemaining: Float = 0f,
    val abilityName: String = "Rastro do Caçador",
    val activeSlotIndex: Int = 0,
    val weaponSlots: List<WeaponSlotState> = emptyList(),
    val kills: Int = 0,
    val aliveHostiles: Int = 0,
    val elapsedSeconds: Int = 0,
    val remainingTimeSeconds: Int? = null,
    val zoneCenter: Vec2 = Vec2(800f, 800f),
    val zoneRadius: Float = 760f,
    val nextZoneCountdown: Int = 25,
    val inDangerGas: Boolean = false,
    val waveNumber: Int = 1,
    val maxWaves: Int = 1,
    val bossUnit: EnemyUnit? = null,
    val antennaPos: Vec2? = null,
    val antennaHoldProgress: Float = 0f,
    val antennaHoldTarget: Float = 45f,
    val antennaContested: Boolean = false,
    val extractionPos: Vec2? = null,
    val extractionReady: Boolean = false,
    val extractionProgress: Float = 0f,
    val intelCollected: Int = 0,
    val intelRequired: Int = 0,
    val radarBoosted: Boolean = false,
    val radarRange: Float = 420f,
    val hitMarkerAlpha: Float = 0f,
    val damageFlashAlpha: Float = 0f,
    val statusBanner: String = "OPERAÇÃO INICIADA",
    val objectiveTitle: String = "",
    val compassHeading: String = "N",
    val obstacles: List<ObstacleRect> = emptyList(),
    val barriers: List<PlayerBarrier> = emptyList(),
    val vehicles: List<VehicleUnit> = emptyList(),
    val nearbyVehicleId: Int? = null,
    val drivingVehicle: VehicleUnit? = null,
    val vehicleZoomWide: Boolean = false,
    val cityPois: List<CityPoi> = emptyList(),
    val activeCityJob: ActiveCityJob? = null,
    val cityClockMinutes: Int = 480,
    val cityAlertLevel: Int = 0,
    val cityCreditsEarned: Int = 0,
    val cityDeliveriesEarned: Int = 0,
    val cityJobsEarned: Int = 0,
    val enemies: List<EnemyUnit> = emptyList(),
    val projectiles: List<Projectile> = emptyList(),
    val pickups: List<WorldPickup> = emptyList(),
    val floatingNumbers: List<FloatingNumber> = emptyList(),
    val soundEvents: List<TacticalSoundEvent> = emptyList(),
    val paused: Boolean = false,
    val finished: Boolean = false,
    val victory: Boolean = false,
    val finishReason: String = ""
)
