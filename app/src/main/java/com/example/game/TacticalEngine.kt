package com.example.game

import com.example.data.remote.SquadRecruitDoc
import com.example.data.remote.WeaponLoadoutDoc
import com.example.model.BaseDivision
import com.example.model.CampaignGoal
import com.example.model.CityJobKind
import com.example.model.DifficultyLevel
import com.example.model.FronteiraCatalog
import com.example.model.OperationMode
import com.example.model.PersonnelRole
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class TacticalEngine(
    private val mode: OperationMode,
    private val difficulty: DifficultyLevel,
    private val campaignPhaseId: Int,
    private val operatorId: String,
    private val primaryWeaponId: String,
    loadouts: List<WeaponLoadoutDoc>,
    recruits: List<SquadRecruitDoc>
) {
    private val worldSize = 1600f
    private val operatorSpec = FronteiraCatalog.operatorById(operatorId)
    private val phase = FronteiraCatalog.phaseById(campaignPhaseId)

    private val trainedRoles = recruits.filter { it.physicalPassed && it.shootingPassed }
        .mapNotNull { runCatching { PersonnelRole.valueOf(it.roleName) }.getOrNull() }
    private val infantryBonusDmg = if (trainedRoles.any { it.division == BaseDivision.INFANTARIA }) 1.10f else 1.0f
    private val logisticsBonusMedkit = if (trainedRoles.any { it.division == BaseDivision.LOGISTICA }) 1 else 0
    private val medicalBonusHp = if (trainedRoles.any { it.division == BaseDivision.SAUDE }) 15f else 0f
    private val reconRadarMult = if (trainedRoles.any { it.division == BaseDivision.RECONHECIMENTO }) 1.18f else 1.0f

    private var nextId = 100
    private var fireTimer = 0f
    private var reloadTimer = 0f
    private var totalElapsed = 0f
    private var zoneTimer = 24f
    private var zoneStage = 1
    private var gasTickTimer = 0f
    private var statusBannerTimer = 3.5f
    private var cityClockAcc = 0f
    private var cityAlertDecayTimer = 0f
    private val pendingSoundEvents = mutableListOf<TacticalSoundEvent>()

    private var state: ArenaSnapshot

    init {
        val loadoutMap = loadouts.associateBy { it.weaponId }
        val secondaryId = if (primaryWeaponId == "MP5") "M4A1" else "MP5"
        val slotIds = listOf(primaryWeaponId, secondaryId, "P226")
        val slots = slotIds.map { id ->
            val spec = FronteiraCatalog.weaponById(id)
            val l = loadoutMap[id]
            val optic = (l?.opticLevel ?: 0L).toInt()
            val barrel = (l?.barrelLevel ?: 0L).toInt()
            val mag = (l?.magazineLevel ?: 0L).toInt()
            val maxMag = spec.magSize + mag * max(2, spec.magSize / 5)
            WeaponSlotState(
                spec = spec,
                ammoInMag = maxMag,
                maxMag = maxMag,
                reserveAmmo = spec.reserveMax,
                damageMult = (1f + barrel * 0.12f) * infantryBonusDmg,
                rangeMult = 1f + optic * 0.14f,
                spreadMult = 1f - optic * 0.22f
            )
        }

        val maxHp = 100f + operatorSpec.bonusHp + medicalBonusHp
        val obstacles = buildIslandObstacles()
        val spawn = when (mode) {
            OperationMode.CAMPAIGN -> when (phase.id) {
                1 -> Vec2(800f, 1340f)
                2 -> Vec2(800f, 1260f)
                3 -> Vec2(800f, 1200f)
                else -> Vec2(280f, 280f)
            }
            OperationMode.TRAINING -> Vec2(800f, 1140f)
            OperationMode.INDEPENDENT -> Vec2(800f, 1180f)
            else -> Vec2(800f, 1220f)
        }

        val initialPickups = mutableListOf<WorldPickup>()
        val initialEnemies = mutableListOf<EnemyUnit>()
        val initialVehicles = mutableListOf<VehicleUnit>()
        val cityPois = if (mode == OperationMode.INDEPENDENT) buildCityPois() else emptyList()

        var antennaPos: Vec2? = null
        var extractionPos: Vec2? = null
        var intelRequired = 0
        var maxWaves = 1
        var timeLimit: Int? = null

        when (mode) {
            OperationMode.BATTLE_ROYALE -> {
                repeat(10) { idx ->
                    val angle = (idx / 10f) * (2f * PI.toFloat())
                    val dist = Random.nextFloat() * 440f + 220f
                    val ex = (800f + cos(angle) * dist).coerceIn(140f, 1460f)
                    val ey = (760f + sin(angle) * dist).coerceIn(140f, 1460f)
                    val arch = when {
                        idx % 4 == 0 -> EnemyArchetype.HEAVY
                        idx % 2 == 0 -> EnemyArchetype.RIFLEMAN
                        else -> EnemyArchetype.SCOUT
                    }
                    initialEnemies += createEnemy(ex, ey, arch)
                }
                repeat(8) { initialPickups += randomSupplyPickup(obstacles) }
                initialVehicles += VehicleUnit(nextId++, "VIATURA FZ-4x4", 660f, 1160f)
                initialVehicles += VehicleUnit(nextId++, "JIPE TÁTICO", 960f, 540f)
            }
            OperationMode.EXTRACTION -> {
                intelRequired = 3
                extractionPos = Vec2(800f, 1380f)
                initialPickups += WorldPickup(nextId++, 340f, 440f, PickupType.INTEL)
                initialPickups += WorldPickup(nextId++, 1260f, 460f, PickupType.INTEL)
                initialPickups += WorldPickup(nextId++, 800f, 260f, PickupType.INTEL)
                repeat(5) { initialPickups += randomSupplyPickup(obstacles) }
                listOf(
                    Vec2(400f, 520f), Vec2(1200f, 520f), Vec2(800f, 340f),
                    Vec2(620f, 760f), Vec2(980f, 760f), Vec2(800f, 560f), Vec2(500f, 940f)
                ).forEachIndexed { idx, p ->
                    val arch = if (idx % 3 == 0) EnemyArchetype.HEAVY else EnemyArchetype.RIFLEMAN
                    initialEnemies += createEnemy(p.x, p.y, arch)
                }
                initialVehicles += VehicleUnit(nextId++, "VIATURA EXTRAÇÃO", 690f, 1250f)
            }
            OperationMode.TRAINING -> {
                listOf(
                    Vec2(560f, 780f), Vec2(720f, 700f), Vec2(880f, 700f),
                    Vec2(1040f, 780f), Vec2(660f, 560f), Vec2(940f, 560f)
                ).forEach { p ->
                    initialEnemies += createEnemy(p.x, p.y, EnemyArchetype.TARGET_DUMMY)
                }
                initialPickups += WorldPickup(nextId++, 740f, 1080f, PickupType.AMMO)
                initialPickups += WorldPickup(nextId++, 860f, 1080f, PickupType.MEDKIT)
                initialVehicles += VehicleUnit(nextId++, "VIATURA DE TREINO", 620f, 1140f)
            }
            OperationMode.CAMPAIGN -> {
                timeLimit = phase.timeLimitSeconds
                intelRequired = phase.intelRequired
                when (phase.goal) {
                    CampaignGoal.INTEL_EXTRACT -> {
                        extractionPos = Vec2(800f, 1380f)
                        val intelCoords = if (phase.id == 1) {
                            listOf(Vec2(520f, 680f), Vec2(1080f, 640f))
                        } else {
                            listOf(Vec2(320f, 780f), Vec2(1280f, 760f), Vec2(800f, 440f))
                        }
                        intelCoords.forEach { p ->
                            initialPickups += WorldPickup(nextId++, p.x, p.y, PickupType.INTEL)
                        }
                    }
                    CampaignGoal.ASSAULT_EXTRACT -> extractionPos = Vec2(800f, 1360f)
                    CampaignGoal.HOLD_ANTENNA -> antennaPos = Vec2(800f, 720f)
                }
                repeat(phase.enemyCount) { i ->
                    val angle = (i.toFloat() / phase.enemyCount) * 2f * PI.toFloat()
                    val cx = 800f + cos(angle) * 340f
                    val cy = 620f + sin(angle) * 260f
                    val arch = if (i % 3 == 0) EnemyArchetype.HEAVY else EnemyArchetype.RIFLEMAN
                    initialEnemies += createEnemy(cx, cy, arch)
                }
                repeat(5) { initialPickups += randomSupplyPickup(obstacles) }
                if (phase.id == 1 || phase.id == 4) {
                    initialVehicles += VehicleUnit(nextId++, "VIATURA TÁTICA", spawn.x + 85f, spawn.y - 30f)
                }
            }
            OperationMode.ZOMBIES -> {
                maxWaves = 5
                spawnWaveEnemies(1, isMutantMode = false, initialEnemies)
                repeat(6) { initialPickups += randomSupplyPickup(obstacles) }
            }
            OperationMode.MUTANTS -> {
                maxWaves = 3
                spawnWaveEnemies(1, isMutantMode = true, initialEnemies)
                repeat(6) { initialPickups += randomSupplyPickup(obstacles) }
            }
            OperationMode.INDEPENDENT -> {
                initialVehicles += VehicleUnit(nextId++, "VIATURA URBANA FZ", 720f, 1140f)
                initialVehicles += VehicleUnit(nextId++, "UTILITÁRIO LOGÍSTICO", 1120f, 620f)
                initialPickups += WorldPickup(nextId++, 410f, 580f, PickupType.MEDKIT)
                initialPickups += WorldPickup(nextId++, 1180f, 580f, PickupType.AMMO)
            }
        }

        val objTitle = when (mode) {
            OperationMode.BATTLE_ROYALE -> "Seja o último sobrevivente"
            OperationMode.EXTRACTION -> "Colete 3 suprimentos e alcance a extração"
            OperationMode.TRAINING -> "Domine seu arsenal nos alvos táticos"
            OperationMode.CAMPAIGN -> "${phase.tag}: ${phase.name}"
            OperationMode.ZOMBIES -> "Onda 1/5 · Contenha os infectados"
            OperationMode.MUTANTS -> "Rodada 1/3 · Sobreviva à mutação"
            OperationMode.INDEPENDENT -> "Cidade Livre · Aceite um contrato no painel"
        }

        state = ArenaSnapshot(
            worldSize = worldSize,
            playerPos = spawn,
            hp = maxHp,
            maxHp = maxHp,
            shield = 30f,
            maxShield = 50f,
            medkits = 3 + logisticsBonusMedkit,
            abilityName = operatorSpec.abilityName,
            weaponSlots = slots,
            aliveHostiles = initialEnemies.size,
            remainingTimeSeconds = timeLimit,
            maxWaves = maxWaves,
            antennaPos = antennaPos,
            antennaHoldTarget = phase.holdSeconds.toFloat().coerceAtLeast(45f),
            extractionPos = extractionPos,
            intelRequired = intelRequired,
            radarRange = 430f * reconRadarMult,
            statusBanner = "${mode.title} · ILHA DE CINZAS",
            objectiveTitle = objTitle,
            obstacles = obstacles,
            vehicles = initialVehicles,
            cityPois = cityPois,
            enemies = initialEnemies,
            pickups = initialPickups
        )
    }

    fun snapshot(): ArenaSnapshot = state

    fun drainSoundEvents(): List<TacticalSoundEvent> {
        if (pendingSoundEvents.isEmpty()) return emptyList()
        val copy = pendingSoundEvents.toList()
        pendingSoundEvents.clear()
        return copy
    }

    fun togglePause() {
        if (state.finished) return
        state = state.copy(paused = !state.paused)
    }

    fun toggleVehicleZoom() {
        state = state.copy(vehicleZoomWide = !state.vehicleZoomWide)
    }

    fun boardOrExitVehicle() {
        val currentDriving = state.drivingVehicle
        if (currentDriving != null) {
            val exitPos = Vec2(
                (currentDriving.x + cos(currentDriving.angleRad + 1.57f) * 44f).coerceIn(50f, worldSize - 50f),
                (currentDriving.y + sin(currentDriving.angleRad + 1.57f) * 44f).coerceIn(50f, worldSize - 50f)
            )
            val updatedVehicles = state.vehicles.map {
                if (it.id == currentDriving.id) it.copy(occupied = false, speed = 0f) else it
            }
            state = state.copy(
                playerPos = exitPos,
                vehicles = updatedVehicles,
                drivingVehicle = null,
                statusBanner = "DESEMBARCADO DA VIATURA"
            )
            statusBannerTimer = 1.6f
            return
        }

        val nearbyId = state.nearbyVehicleId ?: return
        val target = state.vehicles.firstOrNull { it.id == nearbyId } ?: return
        val updatedVehicles = state.vehicles.map {
            if (it.id == nearbyId) it.copy(occupied = true) else it
        }
        val occupied = target.copy(occupied = true)
        pendingSoundEvents += TacticalSoundEvent.VEHICLE_ENTER
        state = state.copy(
            playerPos = Vec2(target.x, target.y),
            vehicles = updatedVehicles,
            drivingVehicle = occupied,
            isHealing = false,
            healingProgress = 0f,
            statusBanner = "${target.name} · NO COMANDO",
            soundEvents = state.soundEvents + TacticalSoundEvent.VEHICLE_ENTER
        )
        statusBannerTimer = 1.8f
    }

    fun startCityJob(kind: CityJobKind) {
        if (mode != OperationMode.INDEPENDENT) return
        val clinic = state.cityPois.firstOrNull { it.id == "clinic" } ?: return
        val dist = state.cityPois.firstOrNull { it.id == "distribution" } ?: return
        val armory = state.cityPois.firstOrNull { it.id == "armory" } ?: return
        val allied = state.cityPois.firstOrNull { it.id == "allied" } ?: return

        val pickup = if (kind == CityJobKind.MEDICAL) clinic else dist
        val dest = when (kind) {
            CityJobKind.DELIVERY -> if (state.cityDeliveriesEarned % 2 == 0) clinic else armory
            CityJobKind.SUPPLY -> allied
            CityJobKind.MEDICAL -> allied
        }
        val job = ActiveCityJob(kind = kind, stage = CityJobStage.PICKUP, pickupPoi = pickup, destPoi = dest)
        state = state.copy(
            activeCityJob = job,
            statusBanner = "${kind.label} · RETIRE EM ${pickup.label}"
        )
        statusBannerTimer = 3.0f
    }

    fun cancelCityJob() {
        if (state.activeCityJob != null) {
            state = state.copy(
                activeCityJob = null,
                statusBanner = "CONTRATO CANCELADO"
            )
            statusBannerTimer = 1.8f
        }
    }

    fun switchWeapon(slotIndex: Int) {
        if (slotIndex in state.weaponSlots.indices && slotIndex != state.activeSlotIndex) {
            reloadTimer = 0f
            state = state.copy(
                activeSlotIndex = slotIndex,
                isReloading = false,
                reloadProgress = 0f,
                statusBanner = "ARMA: ${state.weaponSlots[slotIndex].spec.name}"
            )
            statusBannerTimer = 1.6f
        }
    }

    fun startReload() {
        val active = state.weaponSlots[state.activeSlotIndex]
        if (state.isReloading || active.ammoInMag >= active.maxMag || active.reserveAmmo <= 0) return
        reloadTimer = active.spec.reloadSeconds
        pendingSoundEvents += TacticalSoundEvent.RELOAD
        state = state.copy(
            isReloading = true,
            reloadProgress = 0f,
            isHealing = false,
            healingProgress = 0f,
            soundEvents = state.soundEvents + TacticalSoundEvent.RELOAD
        )
    }

    fun startMedkit() {
        if (state.drivingVehicle != null) return
        if (state.medkits <= 0 || state.hp >= state.maxHp || state.isHealing) return
        state = state.copy(
            isHealing = true,
            healingProgress = 0f,
            isReloading = false,
            reloadProgress = 0f,
            statusBanner = "APLICANDO KIT MÉDICO"
        )
        statusBannerTimer = 2.6f
    }

    fun cancelMedkit() {
        if (state.isHealing) {
            state = state.copy(isHealing = false, healingProgress = 0f)
        }
    }

    fun deployBarrier() {
        if (state.barriersRemaining <= 0 || state.drivingVehicle != null) return
        val dist = 54f
        val bx = (state.playerPos.x + cos(state.playerAngleRad) * dist).coerceIn(60f, worldSize - 60f)
        val by = (state.playerPos.y + sin(state.playerAngleRad) * dist).coerceIn(60f, worldSize - 60f)
        val newBarrier = PlayerBarrier(
            id = nextId++,
            x = bx,
            y = by,
            angleRad = state.playerAngleRad
        )
        state = state.copy(
            barriersRemaining = state.barriersRemaining - 1,
            barriers = state.barriers + newBarrier,
            statusBanner = "BARREIRA TÁTICA IMPLANTADA"
        )
        statusBannerTimer = 1.8f
    }

    fun triggerAbility() {
        if (state.abilityCooldown > 0f) return
        var hp = state.hp
        var barriers = state.barriers
        var slots = state.weaponSlots
        var banner = "HABILIDADE: ${operatorSpec.abilityName.uppercase()}"

        when (operatorId) {
            "KESTREL" -> {
                hp = min(state.maxHp, hp + 35f)
                val bx = (state.playerPos.x + cos(state.playerAngleRad) * 56f).coerceIn(60f, worldSize - 60f)
                val by = (state.playerPos.y + sin(state.playerAngleRad) * 56f).coerceIn(60f, worldSize - 60f)
                barriers = barriers + PlayerBarrier(nextId++, bx, by, state.playerAngleRad, hp = 240f, maxHp = 240f)
                banner = "ESCUDO TÁTICO ATIVADO (+35 HP)"
            }
            "TITAN" -> {
                val active = slots[state.activeSlotIndex]
                val updated = active.copy(ammoInMag = active.maxMag)
                slots = slots.toMutableList().apply { set(state.activeSlotIndex, updated) }
                banner = "SOBRECARGA: RECARGA +45% DANO"
            }
        }

        state = state.copy(
            hp = hp,
            barriers = barriers,
            weaponSlots = slots,
            abilityCooldown = state.abilityMaxCooldown,
            abilityActiveRemaining = 6.0f,
            radarBoosted = operatorId == "VULTURE" || operatorId == "SPECTRE",
            statusBanner = banner
        )
        statusBannerTimer = 2.4f
    }

    fun finishTrainingOrCityEarly() {
        if ((mode == OperationMode.TRAINING || mode == OperationMode.INDEPENDENT) && !state.finished) {
            val reason = if (mode == OperationMode.INDEPENDENT) {
                "Turno urbano encerrado (${state.cityJobsEarned} trabalhos, +${state.cityCreditsEarned} créditos)."
            } else {
                "Treinamento tático finalizado no Campo de Treino."
            }
            state = state.copy(
                finished = true,
                victory = true,
                finishReason = reason
            )
        }
    }

    fun step(
        dtRaw: Float,
        moveInput: Vec2,
        aimInput: Vec2,
        firing: Boolean,
        sprintingWanted: Boolean
    ) {
        if (state.paused || state.finished) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        totalElapsed += dt

        val soundEvents = mutableListOf<TacticalSoundEvent>()
        fireTimer = max(0f, fireTimer - dt)
        statusBannerTimer = max(0f, statusBannerTimer - dt)
        val abilityActive = max(0f, state.abilityActiveRemaining - dt)
        val abilityCd = max(0f, state.abilityCooldown - dt)
        val hitAlpha = max(0f, state.hitMarkerAlpha - dt * 3.2f)
        val dmgFlash = max(0f, state.damageFlashAlpha - dt * 2.4f)

        // Independent mode clock & alert decay
        var cityMinutes = state.cityClockMinutes
        var cityAlertLevel = state.cityAlertLevel
        if (mode == OperationMode.INDEPENDENT) {
            cityClockAcc += dt
            if (cityClockAcc >= 1.2f) {
                cityClockAcc -= 1.2f
                cityMinutes = (cityMinutes + 1) % 1440
            }
            if (cityAlertLevel > 0) {
                cityAlertDecayTimer += dt
                if (cityAlertDecayTimer >= 8f) {
                    cityAlertDecayTimer = 0f
                    cityAlertLevel = max(0, cityAlertLevel - 1)
                }
            }
        }

        // Healing channel
        var isHealing = state.isHealing
        var healProgress = state.healingProgress
        var hp = state.hp
        var medkits = state.medkits
        if (isHealing) {
            if (firing || moveInput.length() > 0.35f) {
                isHealing = false
                healProgress = 0f
            } else {
                healProgress += dt / 2.6f
                if (healProgress >= 1f) {
                    isHealing = false
                    healProgress = 0f
                    medkits = max(0, medkits - 1)
                    hp = min(state.maxHp, hp + 55f)
                }
            }
        }

        // Reload channel
        var isReloading = state.isReloading
        var reloadProgress = state.reloadProgress
        val slots = state.weaponSlots.toMutableList()
        if (isReloading) {
            val active = slots[state.activeSlotIndex]
            reloadTimer -= dt
            reloadProgress = (1f - (reloadTimer / active.spec.reloadSeconds)).coerceIn(0f, 1f)
            if (reloadTimer <= 0f) {
                val needed = active.maxMag - active.ammoInMag
                val taken = min(needed, active.reserveAmmo)
                slots[state.activeSlotIndex] = active.copy(
                    ammoInMag = active.ammoInMag + taken,
                    reserveAmmo = active.reserveAmmo - taken
                )
                isReloading = false
                reloadProgress = 0f
            }
        }

        // Movement: Driving Vehicle OR On-Foot Operator
        var playerPos = state.playerPos
        var playerAngle = state.playerAngleRad
        var vehicles = state.vehicles.toMutableList()
        var drivingVehicle = state.drivingVehicle
        var kills = state.kills
        var enemies = state.enemies.toMutableList()
        var hitMarkerAlpha = hitAlpha
        val floatingNumbers = state.floatingNumbers.mapNotNull { fn ->
            val nextTtl = fn.ttl - dt
            if (nextTtl > 0f) fn.copy(y = fn.y - 26f * dt, ttl = nextTtl) else null
        }.toMutableList()

        val moving = moveInput.length() > 0.08f
        var stamina = state.stamina
        var canSprint = false

        if (drivingVehicle != null) {
            // Vehicle physics: steer toward moveInput or drive directly with momentum
            val throttle = moveInput.length().coerceIn(0f, 1f)
            val targetSpeed = if (moving) drivingVehicle.maxSpeed * throttle else 0f
            val newSpeed = if (drivingVehicle.speed < targetSpeed) {
                min(targetSpeed, drivingVehicle.speed + 420f * dt)
            } else {
                max(targetSpeed, drivingVehicle.speed - 520f * dt)
            }
            var newAngle = drivingVehicle.angleRad
            if (moving) {
                val desiredAngle = atan2(moveInput.y, moveInput.x)
                val diff = normalizeAngle(desiredAngle - newAngle)
                newAngle += diff.coerceIn(-4.2f * dt, 4.2f * dt)
            }
            var vx = drivingVehicle.x
            var vy = drivingVehicle.y
            if (abs(newSpeed) > 1f) {
                val nx = (vx + cos(newAngle) * newSpeed * dt).coerceIn(55f, worldSize - 55f)
                val ny = (vy + sin(newAngle) * newSpeed * dt).coerceIn(55f, worldSize - 55f)
                if (!collidesWithObstacles(Vec2(nx, vy), 24f, state.obstacles)) vx = nx
                if (!collidesWithObstacles(Vec2(vx, ny), 24f, state.obstacles)) vy = ny
            }
            // Kinetic ram against enemies
            if (newSpeed > 150f) {
                val iter = enemies.listIterator()
                while (iter.hasNext()) {
                    val e = iter.next()
                    if (Vec2(e.x - vx, e.y - vy).length() < 34f) {
                        val ramDmg = 90f
                        hitMarkerAlpha = 1f
                        if (e.hp - ramDmg <= 0f) {
                            iter.remove()
                            kills += 1
                        } else {
                            iter.set(e.copy(hp = e.hp - ramDmg, hitFlash = 0.2f))
                        }
                    }
                }
            }
            val updatedVehicle = drivingVehicle.copy(x = vx, y = vy, angleRad = newAngle, speed = newSpeed, occupied = true)
            drivingVehicle = updatedVehicle
            vehicles = vehicles.map { if (it.id == updatedVehicle.id) updatedVehicle else it }.toMutableList()
            playerPos = Vec2(vx, vy)
            playerAngle = newAngle
        } else {
            canSprint = sprintingWanted && moving && state.stamina > 0.05f && !isHealing
            stamina = if (canSprint) {
                max(0f, state.stamina - dt * 0.28f)
            } else {
                min(1f, state.stamina + dt * 0.22f)
            }
            val speedBoost = if (abilityActive > 0f && operatorId == "VULTURE") 1.32f else 1f
            val baseSpeed = 195f * operatorSpec.bonusSpeed * (if (canSprint) 1.42f else 1f) * speedBoost
            if (moving) {
                val dir = moveInput.normalized()
                val nx = (playerPos.x + dir.x * baseSpeed * dt).coerceIn(50f, worldSize - 50f)
                val ny = (playerPos.y + dir.y * baseSpeed * dt).coerceIn(50f, worldSize - 50f)
                val tryX = Vec2(nx, playerPos.y)
                if (!collidesWithObstacles(tryX, 18f, state.obstacles)) playerPos = tryX
                val tryY = Vec2(playerPos.x, ny)
                if (!collidesWithObstacles(tryY, 18f, state.obstacles)) playerPos = tryY
            }

            if (aimInput.length() > 0.2f) {
                playerAngle = atan2(aimInput.y, aimInput.x)
            } else if (firing) {
                val activeWeapon = slots[state.activeSlotIndex]
                val maxRange = activeWeapon.spec.range * activeWeapon.rangeMult
                val target = enemies.minByOrNull { e ->
                    Vec2(e.x - playerPos.x, e.y - playerPos.y).length()
                }
                if (target != null && Vec2(target.x - playerPos.x, target.y - playerPos.y).length() <= maxRange * 1.15f) {
                    playerAngle = atan2(target.y - playerPos.y, target.x - playerPos.x)
                } else if (moving) {
                    playerAngle = atan2(moveInput.y, moveInput.x)
                }
            } else if (moving) {
                playerAngle = atan2(moveInput.y, moveInput.x)
            }
        }

        // Nearby vehicle detection when on foot
        val nearbyVehicleId = if (drivingVehicle == null) {
            vehicles.firstOrNull { Vec2(it.x - playerPos.x, it.y - playerPos.y).length() <= 68f }?.id
        } else null

        // Firing (disabled while driving so driving controls stay clean)
        val projectiles = state.projectiles.toMutableList()
        var statusBannerOverride: String? = null
        if (firing && !isReloading && drivingVehicle == null) {
            val active = slots[state.activeSlotIndex]
            if (active.ammoInMag > 0 && fireTimer <= 0f) {
                val rateBoost = if (abilityActive > 0f && operatorId == "VULTURE") 1.30f else 1f
                fireTimer = 1f / (active.spec.fireRatePerSec * rateBoost)
                val spreadRad = ((active.spec.spreadDeg * active.spreadMult) * (PI / 180.0)).toFloat()
                val jitter = (Random.nextFloat() - 0.5f) * 2f * spreadRad
                val shotAngle = playerAngle + jitter
                val dmgBoost = if (abilityActive > 0f && operatorId == "TITAN") 1.45f else 1f
                val dmg = active.spec.damage * active.damageMult * dmgBoost
                val bulletSpeed = if (active.spec.id == "L96") 1080f else 780f
                val muzzleX = playerPos.x + cos(playerAngle) * 22f
                val muzzleY = playerPos.y + sin(playerAngle) * 22f
                projectiles += Projectile(
                    id = nextId++,
                    x = muzzleX,
                    y = muzzleY,
                    prevX = playerPos.x,
                    prevY = playerPos.y,
                    vx = cos(shotAngle) * bulletSpeed,
                    vy = sin(shotAngle) * bulletSpeed,
                    damage = dmg,
                    fromPlayer = true,
                    distanceLeft = active.spec.range * active.rangeMult,
                    isPowered = abilityActive > 0f && operatorId == "TITAN"
                )
                soundEvents += when (active.spec.id) {
                    "MP5" -> TacticalSoundEvent.SHOT_MP5
                    "L96" -> TacticalSoundEvent.SHOT_L96
                    "P226" -> TacticalSoundEvent.SHOT_P226
                    else -> TacticalSoundEvent.SHOT_M4A1
                }
                if (mode == OperationMode.INDEPENDENT) {
                    cityAlertLevel = min(3, cityAlertLevel + 1)
                    cityAlertDecayTimer = 0f
                    statusBannerOverride = "DISPARO NA CIDADE · ALERTA NÍVEL $cityAlertLevel"
                    statusBannerTimer = 2.4f
                }
                val remainingMag = active.ammoInMag - 1
                slots[state.activeSlotIndex] = active.copy(ammoInMag = remainingMag)
                if (remainingMag == 0 && active.reserveAmmo > 0) {
                    reloadTimer = active.spec.reloadSeconds
                    isReloading = true
                    soundEvents += TacticalSoundEvent.RELOAD
                }
            } else if (active.ammoInMag == 0 && active.reserveAmmo > 0) {
                reloadTimer = active.spec.reloadSeconds
                isReloading = true
                soundEvents += TacticalSoundEvent.RELOAD
            }
        }

        // Independent Mode Job Progression
        var activeCityJob = state.activeCityJob
        var cityCreditsEarned = state.cityCreditsEarned
        var cityDeliveriesEarned = state.cityDeliveriesEarned
        var cityJobsEarned = state.cityJobsEarned
        if (mode == OperationMode.INDEPENDENT && activeCityJob != null) {
            if (activeCityJob.stage == CityJobStage.PICKUP) {
                if (Vec2(activeCityJob.pickupPoi.x - playerPos.x, activeCityJob.pickupPoi.y - playerPos.y).length() <= 68f) {
                    activeCityJob = activeCityJob.copy(stage = CityJobStage.DELIVER)
                    statusBannerOverride = "CARGA COLETADA · ENTREGUE EM ${activeCityJob.destPoi.label}"
                    statusBannerTimer = 3.0f
                }
            } else {
                if (Vec2(activeCityJob.destPoi.x - playerPos.x, activeCityJob.destPoi.y - playerPos.y).length() <= 68f) {
                    val pay = activeCityJob.kind.payCredits
                    cityCreditsEarned += pay
                    cityDeliveriesEarned += 1
                    cityJobsEarned += 1
                    statusBannerOverride = "${activeCityJob.kind.label} CONCLUÍDA (+$pay CRÉDITOS)"
                    statusBannerTimer = 3.2f
                    activeCityJob = null
                }
            }
        }

        // Pickups
        var intelCollected = state.intelCollected
        val pickups = state.pickups.map { p ->
            if (!p.collected && Vec2(p.x - playerPos.x, p.y - playerPos.y).length() < 34f) {
                when (p.type) {
                    PickupType.MEDKIT -> medkits = min(5, medkits + 1)
                    PickupType.AMMO -> {
                        val active = slots[state.activeSlotIndex]
                        slots[state.activeSlotIndex] = active.copy(
                            reserveAmmo = min(active.spec.reserveMax, active.reserveAmmo + active.maxMag)
                        )
                    }
                    PickupType.INTEL -> intelCollected += 1
                }
                p.copy(collected = true)
            } else p
        }

        // Enemies update & AI
        enemies = enemies.map { e -> updateEnemy(e, dt, playerPos, projectiles) }.toMutableList()

        // Projectiles update & collisions
        var shield = state.shield
        var damageFlashAlpha = dmgFlash
        val barriers = state.barriers.toMutableList()

        val survivingProjectiles = mutableListOf<Projectile>()
        for (proj in projectiles) {
            val stepDist = Vec2(proj.vx * dt, proj.vy * dt).length()
            val nx = proj.x + proj.vx * dt
            val ny = proj.y + proj.vy * dt
            val nextDist = proj.distanceLeft - stepDist
            if (nextDist <= 0f || nx < 20f || nx > worldSize - 20f || ny < 20f || ny > worldSize - 20f) continue
            if (collidesWithObstacles(Vec2(nx, ny), 3f, state.obstacles)) continue

            var blockedByBarrier = false
            for (bIdx in barriers.indices) {
                val b = barriers[bIdx]
                if (!proj.fromPlayer && Vec2(nx - b.x, ny - b.y).length() < 24f) {
                    val newHp = b.hp - proj.damage
                    if (newHp <= 0f) barriers.removeAt(bIdx) else barriers[bIdx] = b.copy(hp = newHp)
                    blockedByBarrier = true
                    break
                }
            }
            if (blockedByBarrier) continue

            if (proj.fromPlayer) {
                var hitEnemyIdx = -1
                for (eIdx in enemies.indices) {
                    val e = enemies[eIdx]
                    val hitRadius = if (e.archetype == EnemyArchetype.BOSS) 28f else 20f
                    if (Vec2(nx - e.x, ny - e.y).length() <= hitRadius) {
                        hitEnemyIdx = eIdx
                        break
                    }
                }
                if (hitEnemyIdx >= 0) {
                    val hitE = enemies[hitEnemyIdx]
                    val newHp = hitE.hp - proj.damage
                    hitMarkerAlpha = 1f
                    soundEvents += TacticalSoundEvent.HIT
                    floatingNumbers += FloatingNumber(
                        id = nextId++,
                        x = hitE.x,
                        y = hitE.y - 18f,
                        text = "-${proj.damage.toInt()}",
                        isCritical = proj.damage >= 45f
                    )
                    if (newHp <= 0f) {
                        enemies.removeAt(hitEnemyIdx)
                        kills += 1
                        if (mode == OperationMode.TRAINING) {
                            enemies += createEnemy(hitE.patrolOrigin.x, hitE.patrolOrigin.y, EnemyArchetype.TARGET_DUMMY)
                        }
                    } else {
                        enemies[hitEnemyIdx] = hitE.copy(hp = newHp, hitFlash = 0.16f)
                    }
                    continue
                }
            } else {
                if (Vec2(nx - playerPos.x, ny - playerPos.y).length() <= 18f) {
                    val currentVehicle = drivingVehicle
                    if (currentVehicle != null) {
                        val vHp = max(0f, currentVehicle.hp - proj.damage)
                        val updatedVehicle = currentVehicle.copy(hp = vHp)
                        drivingVehicle = updatedVehicle
                        vehicles = vehicles.map { if (it.id == updatedVehicle.id) updatedVehicle else it }.toMutableList()
                        if (vHp <= 0f) {
                            vehicles.removeAll { it.id == updatedVehicle.id }
                            drivingVehicle = null
                            hp -= 20f
                            damageFlashAlpha = 0.9f
                            statusBannerOverride = "VIATURA DESTRUÍDA!"
                            statusBannerTimer = 2.5f
                        }
                    } else {
                        var remDmg = proj.damage
                        if (shield > 0f) {
                            val absorbed = min(shield, remDmg * 0.65f)
                            shield -= absorbed
                            remDmg -= absorbed
                        }
                        hp -= remDmg
                        damageFlashAlpha = 0.85f
                    }
                    continue
                }
            }
            survivingProjectiles += proj.copy(x = nx, y = ny, prevX = proj.x, prevY = proj.y, distanceLeft = nextDist)
        }

        // Safe zone (Battle Royale)
        var zoneRadius = state.zoneRadius
        var nextZoneCountdown = state.nextZoneCountdown
        var inDangerGas = false
        if (mode == OperationMode.BATTLE_ROYALE) {
            zoneTimer -= dt
            if (zoneTimer <= 0f) {
                zoneStage += 1
                zoneTimer = 22f
                zoneRadius = max(180f, zoneRadius - 145f)
                soundEvents += TacticalSoundEvent.ZONE_ALERT
                statusBannerOverride = "ZONA SEGURA REDUZIDA · ESTÁGIO $zoneStage"
                statusBannerTimer = 2.8f
            }
            nextZoneCountdown = zoneTimer.toInt().coerceAtLeast(0)
            val distFromCenter = (playerPos - state.zoneCenter).length()
            if (distFromCenter > zoneRadius) {
                inDangerGas = true
                gasTickTimer += dt
                if (gasTickTimer >= 0.7f) {
                    gasTickTimer = 0f
                    hp -= (4f + zoneStage * 1.5f)
                    damageFlashAlpha = 0.5f
                }
            }
        }

        // Wave progression (Zombies / Mutants)
        var waveNumber = state.waveNumber
        var statusBanner = statusBannerOverride ?: if (statusBannerTimer > 0f) state.statusBanner else ""
        if ((mode == OperationMode.ZOMBIES || mode == OperationMode.MUTANTS) && enemies.isEmpty()) {
            if (waveNumber < state.maxWaves) {
                waveNumber += 1
                spawnWaveEnemies(waveNumber, isMutantMode = (mode == OperationMode.MUTANTS), enemies)
                shield = min(state.maxShield, shield + 20f)
                statusBanner = if (waveNumber == state.maxWaves) "ONDA FINAL · CHEFE DETECTADO!" else "ONDA $waveNumber/${state.maxWaves} INICIADA"
                statusBannerTimer = 3.0f
                soundEvents += TacticalSoundEvent.ZONE_ALERT
            }
        }

        // Campaign Hold Antenna (Phase 3)
        var antennaHoldProgress = state.antennaHoldProgress
        var antennaContested = false
        val antPos = state.antennaPos
        if (mode == OperationMode.CAMPAIGN && phase.goal == CampaignGoal.HOLD_ANTENNA && antPos != null) {
            val inPerimeter = (playerPos - antPos).length() <= 115f
            val enemyInPerimeter = enemies.any { (Vec2(it.x, it.y) - antPos).length() <= 115f }
            antennaContested = enemyInPerimeter
            if (inPerimeter && !enemyInPerimeter) antennaHoldProgress += dt
        }

        // Extraction readiness & progress
        val extractionReady = when (mode) {
            OperationMode.EXTRACTION -> intelCollected >= state.intelRequired
            OperationMode.CAMPAIGN -> when (phase.goal) {
                CampaignGoal.INTEL_EXTRACT -> intelCollected >= state.intelRequired
                CampaignGoal.ASSAULT_EXTRACT -> enemies.isEmpty()
                CampaignGoal.HOLD_ANTENNA -> false
            }
            else -> false
        }
        var extractionProgress = state.extractionProgress
        val extPos = state.extractionPos
        if (extractionReady && extPos != null) {
            if ((playerPos - extPos).length() <= 68f) {
                extractionProgress += dt / 2.2f
            } else {
                extractionProgress = max(0f, extractionProgress - dt * 0.5f)
            }
        }

        val remainingTime = state.remainingTimeSeconds?.let {
            max(0, (phase.timeLimitSeconds - totalElapsed.toInt()))
        }

        var finished = false
        var victory = false
        var finishReason = ""
        if (hp <= 0f) {
            hp = 0f
            finished = true
            victory = false
            finishReason = if (inDangerGas) "Eliminado pela zona de gás tóxico." else "Operador abatido em combate."
        } else if (remainingTime != null && remainingTime <= 0) {
            finished = true
            victory = false
            finishReason = "Tempo limite da operação esgotado."
        } else {
            when (mode) {
                OperationMode.BATTLE_ROYALE -> if (enemies.isEmpty()) {
                    finished = true; victory = true; finishReason = "Último sobrevivente na Ilha de Cinzas!"
                }
                OperationMode.EXTRACTION -> if (extractionReady && extractionProgress >= 1f) {
                    finished = true; victory = true; finishReason = "Suprimentos recuperados e extração concluída!"
                }
                OperationMode.CAMPAIGN -> when (phase.goal) {
                    CampaignGoal.HOLD_ANTENNA -> if (antennaHoldProgress >= state.antennaHoldTarget) {
                        finished = true; victory = true; finishReason = "Linha de transmissão mantida com sucesso!"
                    }
                    else -> if (extractionReady && extractionProgress >= 1f) {
                        finished = true; victory = true; finishReason = "Fase ${phase.id} (${phase.name}) concluída!"
                    }
                }
                OperationMode.ZOMBIES, OperationMode.MUTANTS -> if (waveNumber >= state.maxWaves && enemies.isEmpty()) {
                    finished = true; victory = true; finishReason = "Contenção concluída e criatura final neutralizada!"
                }
                OperationMode.TRAINING, OperationMode.INDEPENDENT -> Unit
            }
        }

        val boss = enemies.firstOrNull { it.archetype == EnemyArchetype.BOSS }
        val objectiveText = buildObjectiveText(
            intelCollected = intelCollected,
            enemiesLeft = enemies.size,
            extractionReady = extractionReady,
            waveNumber = waveNumber,
            antennaHold = antennaHoldProgress,
            activeCityJob = activeCityJob,
            cityCreditsEarned = cityCreditsEarned
        )

        state = state.copy(
            playerPos = playerPos,
            playerAngleRad = playerAngle,
            hp = hp,
            shield = shield,
            stamina = stamina,
            sprinting = canSprint,
            healingProgress = healProgress,
            isHealing = isHealing,
            isReloading = isReloading,
            reloadProgress = reloadProgress,
            medkits = medkits,
            abilityCooldown = abilityCd,
            abilityActiveRemaining = abilityActive,
            radarBoosted = abilityActive > 0f && (operatorId == "VULTURE" || operatorId == "SPECTRE"),
            weaponSlots = slots,
            kills = kills,
            aliveHostiles = enemies.size,
            elapsedSeconds = totalElapsed.toInt(),
            remainingTimeSeconds = remainingTime,
            zoneRadius = zoneRadius,
            nextZoneCountdown = nextZoneCountdown,
            inDangerGas = inDangerGas,
            waveNumber = waveNumber,
            bossUnit = boss,
            antennaHoldProgress = antennaHoldProgress,
            antennaContested = antennaContested,
            extractionReady = extractionReady,
            extractionProgress = extractionProgress,
            intelCollected = intelCollected,
            hitMarkerAlpha = hitMarkerAlpha,
            damageFlashAlpha = damageFlashAlpha,
            statusBanner = statusBanner,
            objectiveTitle = objectiveText,
            compassHeading = headingFromAngle(playerAngle),
            barriers = barriers,
            vehicles = vehicles,
            nearbyVehicleId = nearbyVehicleId,
            drivingVehicle = drivingVehicle,
            activeCityJob = activeCityJob,
            cityClockMinutes = cityMinutes,
            cityAlertLevel = cityAlertLevel,
            cityCreditsEarned = cityCreditsEarned,
            cityDeliveriesEarned = cityDeliveriesEarned,
            cityJobsEarned = cityJobsEarned,
            enemies = enemies,
            projectiles = survivingProjectiles,
            pickups = pickups,
            floatingNumbers = floatingNumbers,
            soundEvents = soundEvents,
            finished = finished,
            victory = victory,
            finishReason = finishReason
        )
        pendingSoundEvents.addAll(soundEvents)
    }

    private fun normalizeAngle(angle: Float): Float {
        var a = angle
        while (a > PI) a -= (2.0 * PI).toFloat()
        while (a < -PI) a += (2.0 * PI).toFloat()
        return a
    }

    private fun updateEnemy(
        e: EnemyUnit,
        dt: Float,
        playerPos: Vec2,
        projectiles: MutableList<Projectile>
    ): EnemyUnit {
        val nextFlash = max(0f, e.hitFlash - dt)
        if (e.archetype == EnemyArchetype.TARGET_DUMMY) {
            val phaseNext = e.patrolPhase + dt * 1.4f
            val nx = e.patrolOrigin.x + sin(phaseNext) * 48f
            return e.copy(x = nx, patrolPhase = phaseNext, hitFlash = nextFlash)
        }

        val toPlayer = Vec2(playerPos.x - e.x, playerPos.y - e.y)
        val dist = toPlayer.length()
        val aggroRange = if (e.archetype in listOf(EnemyArchetype.ZOMBIE, EnemyArchetype.MUTANT, EnemyArchetype.BOSS)) 1200f else 480f

        var nx = e.x
        var ny = e.y
        var angle = e.angleRad
        var cd = max(0f, e.fireCooldown - dt)

        if (dist < aggroRange) {
            angle = atan2(toPlayer.y, toPlayer.x)
            val isMelee = e.archetype == EnemyArchetype.ZOMBIE || e.archetype == EnemyArchetype.MUTANT
            val desiredStop = if (isMelee) 24f else e.attackRange * 0.72f
            if (dist > desiredStop) {
                val dir = toPlayer.normalized()
                val tryX = Vec2((e.x + dir.x * e.speed * dt).coerceIn(50f, worldSize - 50f), e.y)
                if (!collidesWithObstacles(tryX, 16f, state.obstacles)) nx = tryX.x
                val tryY = Vec2(nx, (e.y + dir.y * e.speed * dt).coerceIn(50f, worldSize - 50f))
                if (!collidesWithObstacles(tryY, 16f, state.obstacles)) ny = tryY.y
            }

            if (dist <= e.attackRange && cd <= 0f) {
                if (isMelee) {
                    cd = 0.85f
                    projectiles += Projectile(
                        id = nextId++, x = nx + cos(angle) * 20f, y = ny + sin(angle) * 20f,
                        prevX = nx, prevY = ny, vx = cos(angle) * 320f, vy = sin(angle) * 320f,
                        damage = e.damage, fromPlayer = false, distanceLeft = 42f
                    )
                } else {
                    cd = when (e.archetype) {
                        EnemyArchetype.BOSS -> 0.55f
                        EnemyArchetype.HEAVY -> 1.15f
                        else -> 0.9f
                    }
                    val spread = (Random.nextFloat() - 0.5f) * 0.16f
                    val shotAngle = angle + spread
                    projectiles += Projectile(
                        id = nextId++, x = nx + cos(angle) * 22f, y = ny + sin(angle) * 22f,
                        prevX = nx, prevY = ny, vx = cos(shotAngle) * 520f, vy = sin(shotAngle) * 520f,
                        damage = e.damage, fromPlayer = false, distanceLeft = e.attackRange * 1.15f
                    )
                }
            }
        } else {
            val nextPhase = e.patrolPhase + dt * 0.9f
            val tx = e.patrolOrigin.x + cos(nextPhase) * 65f
            val ty = e.patrolOrigin.y + sin(nextPhase) * 65f
            val dir = Vec2(tx - e.x, ty - e.y).normalized()
            nx = (e.x + dir.x * e.speed * 0.45f * dt).coerceIn(60f, worldSize - 60f)
            ny = (e.y + dir.y * e.speed * 0.45f * dt).coerceIn(60f, worldSize - 60f)
            angle = atan2(dir.y, dir.x)
            return e.copy(x = nx, y = ny, angleRad = angle, patrolPhase = nextPhase, fireCooldown = cd, hitFlash = nextFlash)
        }

        return e.copy(x = nx, y = ny, angleRad = angle, fireCooldown = cd, hitFlash = nextFlash)
    }

    private fun spawnWaveEnemies(wave: Int, isMutantMode: Boolean, list: MutableList<EnemyUnit>) {
        val count = 4 + wave * 2
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * 2f * PI.toFloat()
            val radius = 500f
            val x = (800f + cos(angle) * radius).coerceIn(100f, 1500f)
            val y = (800f + sin(angle) * radius).coerceIn(100f, 1500f)
            val arch = if (isMutantMode) EnemyArchetype.MUTANT else EnemyArchetype.ZOMBIE
            list += createEnemy(x, y, arch)
        }
        val finalWave = if (isMutantMode) 3 else 5
        if (wave == finalWave) {
            list += createEnemy(800f, 260f, EnemyArchetype.BOSS)
        }
    }

    private fun createEnemy(x: Float, y: Float, arch: EnemyArchetype): EnemyUnit {
        val (baseHp, spd, rng, dmg) = when (arch) {
            EnemyArchetype.SCOUT -> Quad(55f, 132f, 290f, 8f)
            EnemyArchetype.RIFLEMAN -> Quad(85f, 102f, 340f, 11f)
            EnemyArchetype.HEAVY -> Quad(145f, 76f, 360f, 15f)
            EnemyArchetype.ZOMBIE -> Quad(75f, 126f, 34f, 12f)
            EnemyArchetype.MUTANT -> Quad(115f, 148f, 36f, 16f)
            EnemyArchetype.BOSS -> Quad(460f, 118f, 400f, 20f)
            EnemyArchetype.TARGET_DUMMY -> Quad(90f, 0f, 0f, 0f)
        }
        val hpScaled = baseHp * difficulty.enemyHpMult
        return EnemyUnit(
            id = nextId++, x = x, y = y, hp = hpScaled, maxHp = hpScaled,
            speed = spd, attackRange = rng, damage = dmg * difficulty.enemyDmgMult,
            fireCooldown = Random.nextFloat() * 0.8f, archetype = arch,
            patrolOrigin = Vec2(x, y), patrolPhase = Random.nextFloat() * 6.28f
        )
    }

    private fun randomSupplyPickup(obstacles: List<ObstacleRect>): WorldPickup {
        repeat(15) {
            val px = Random.nextFloat() * 1240f + 180f
            val py = Random.nextFloat() * 1240f + 180f
            if (!collidesWithObstacles(Vec2(px, py), 24f, obstacles)) {
                val type = if (Random.nextBoolean()) PickupType.MEDKIT else PickupType.AMMO
                return WorldPickup(nextId++, px, py, type)
            }
        }
        return WorldPickup(nextId++, 800f, 920f, PickupType.MEDKIT)
    }

    private fun buildIslandObstacles(): List<ObstacleRect> {
        return listOf(
            ObstacleRect(240f, 340f, 380f, 440f, "DEPÓSITO OESTE"),
            ObstacleRect(1220f, 340f, 1360f, 440f, "POSTO LESTE"),
            ObstacleRect(680f, 220f, 920f, 300f, "COMANDO NORTE"),
            ObstacleRect(470f, 640f, 590f, 730f, "BUNKER ALFA"),
            ObstacleRect(1010f, 640f, 1130f, 730f, "BUNKER BRAVO"),
            ObstacleRect(740f, 880f, 860f, 960f, "ESTRADA CENTRAL"),
            ObstacleRect(320f, 1020f, 450f, 1120f, "TORRE SUL"),
            ObstacleRect(1150f, 1020f, 1280f, 1120f, "HANGAR SUL")
        )
    }

    private fun buildCityPois(): List<CityPoi> {
        return listOf(
            CityPoi("clinic", "CLÍNICA DA CIDADE", 360f, 560f),
            CityPoi("distribution", "CENTRO DE DISTRIBUIÇÃO", 1220f, 560f),
            CityPoi("armory", "ARSENAL URBANO", 420f, 1040f),
            CityPoi("allied", "BASE ALIADA", 1180f, 1120f)
        )
    }

    private fun collidesWithObstacles(pos: Vec2, radius: Float, obstacles: List<ObstacleRect>): Boolean {
        for (o in obstacles) {
            val closestX = pos.x.coerceIn(o.left, o.right)
            val closestY = pos.y.coerceIn(o.top, o.bottom)
            val dx = pos.x - closestX
            val dy = pos.y - closestY
            if (dx * dx + dy * dy < radius * radius) return true
        }
        return false
    }

    private fun buildObjectiveText(
        intelCollected: Int,
        enemiesLeft: Int,
        extractionReady: Boolean,
        waveNumber: Int,
        antennaHold: Float,
        activeCityJob: ActiveCityJob?,
        cityCreditsEarned: Int
    ): String {
        return when (mode) {
            OperationMode.BATTLE_ROYALE -> "Hostis restantes: $enemiesLeft"
            OperationMode.EXTRACTION -> if (extractionReady) "Vá ao ponto verde de extração" else "Arquivos: $intelCollected / ${state.intelRequired}"
            OperationMode.TRAINING -> "Alvos ativos no campo de tiro"
            OperationMode.CAMPAIGN -> when (phase.goal) {
                CampaignGoal.INTEL_EXTRACT -> if (extractionReady) "Alcance o ponto verde de extração" else "Arquivos: $intelCollected / ${state.intelRequired}"
                CampaignGoal.ASSAULT_EXTRACT -> if (extractionReady) "Base limpa! Recue ao ponto verde" else "Neutralize defensores ($enemiesLeft)"
                CampaignGoal.HOLD_ANTENNA -> "Transmita na antena: ${antennaHold.toInt()}s / ${state.antennaHoldTarget.toInt()}s"
            }
            OperationMode.ZOMBIES -> "Onda $waveNumber/${state.maxWaves} · Restam $enemiesLeft"
            OperationMode.MUTANTS -> "Rodada $waveNumber/${state.maxWaves} · Restam $enemiesLeft"
            OperationMode.INDEPENDENT -> when {
                activeCityJob == null -> "Cidade Livre · +$cityCreditsEarned créditos ganhos"
                activeCityJob.stage == CityJobStage.PICKUP -> "${activeCityJob.kind.label}: Retire em ${activeCityJob.pickupPoi.label}"
                else -> "${activeCityJob.kind.label}: Entregue em ${activeCityJob.destPoi.label}"
            }
        }
    }

    private fun headingFromAngle(angleRad: Float): String {
        val deg = ((angleRad * 180.0 / PI) + 90.0 + 360.0) % 360.0
        return when {
            deg < 22.5 || deg >= 337.5 -> "NO · N · NE"
            deg < 67.5 -> "N · NE · L"
            deg < 112.5 -> "NE · L · SE"
            deg < 157.5 -> "L · SE · S"
            deg < 202.5 -> "SE · S · SO"
            deg < 247.5 -> "S · SO · O"
            deg < 292.5 -> "SO · O · NO"
            else -> "O · NO · N"
        }
    }

    private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)
}
