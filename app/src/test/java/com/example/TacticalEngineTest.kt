package com.example

import com.example.game.TacticalEngine
import com.example.game.TacticalSoundEvent
import com.example.game.Vec2
import com.example.model.CityJobKind
import com.example.model.DifficultyLevel
import com.example.model.OperationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalEngineTest {

    @Test
    fun battleRoyale_spawnsEnemiesAndAllowsWeaponSwitchAndBarrier() {
        val engine = TacticalEngine(
            mode = OperationMode.BATTLE_ROYALE,
            difficulty = DifficultyLevel.REGULAR,
            campaignPhaseId = 1,
            operatorId = "VULTURE",
            primaryWeaponId = "M4A1",
            loadouts = emptyList(),
            recruits = emptyList()
        )
        val initial = engine.snapshot()
        assertEquals(10, initial.aliveHostiles)
        assertEquals("M4A1", initial.weaponSlots[initial.activeSlotIndex].spec.name)

        engine.switchWeapon(1)
        assertEquals("MP5", engine.snapshot().weaponSlots[engine.snapshot().activeSlotIndex].spec.name)

        engine.deployBarrier()
        assertEquals(1, engine.snapshot().barriers.size)
        assertEquals(1, engine.snapshot().barriersRemaining)
    }

    @Test
    fun campaignPhase1_requiresTwoIntelAndExtraction() {
        val engine = TacticalEngine(
            mode = OperationMode.CAMPAIGN,
            difficulty = DifficultyLevel.RECRUTA,
            campaignPhaseId = 1,
            operatorId = "SPECTRE",
            primaryWeaponId = "L96",
            loadouts = emptyList(),
            recruits = emptyList()
        )
        val initial = engine.snapshot()
        assertEquals(2, initial.intelRequired)
        assertFalse(initial.extractionReady)
        assertTrue(initial.extractionPos != null)

        val before = initial.playerPos
        engine.step(0.03f, Vec2(1f, 0f), Vec2(0f, 0f), firing = false, sprintingWanted = false)
        assertTrue(engine.snapshot().playerPos.x > before.x)
    }

    @Test
    fun trainingVehicle_boardsDrivesAcceleratesAndExitsCleanly() {
        val engine = TacticalEngine(
            mode = OperationMode.TRAINING,
            difficulty = DifficultyLevel.REGULAR,
            campaignPhaseId = 1,
            operatorId = "VULTURE",
            primaryWeaponId = "M4A1",
            loadouts = emptyList(),
            recruits = emptyList()
        )
        val initial = engine.snapshot()
        val vehicle = initial.vehicles.first()

        // Move left toward the vehicle parked at (620, 1140) from spawn (800, 1140)
        repeat(28) {
            engine.step(0.03f, Vec2(-1f, 0f), Vec2(0f, 0f), firing = false, sprintingWanted = false)
        }
        assertNotNull(engine.snapshot().nearbyVehicleId)

        engine.boardOrExitVehicle()
        val driving = engine.snapshot().drivingVehicle
        assertNotNull(driving)
        assertTrue(engine.drainSoundEvents().contains(TacticalSoundEvent.VEHICLE_ENTER))

        // Accelerate forward
        repeat(10) {
            engine.step(0.03f, Vec2(0f, -1f), Vec2(0f, 0f), firing = false, sprintingWanted = false)
        }
        assertTrue((engine.snapshot().drivingVehicle?.speed ?: 0f) > 20f)

        engine.toggleVehicleZoom()
        assertTrue(engine.snapshot().vehicleZoomWide)

        engine.boardOrExitVehicle()
        assertNull(engine.snapshot().drivingVehicle)
    }

    @Test
    fun independentMode_spawnsCityPoisAcceptsJobAndRaisesAlertOnShot() {
        val engine = TacticalEngine(
            mode = OperationMode.INDEPENDENT,
            difficulty = DifficultyLevel.REGULAR,
            campaignPhaseId = 1,
            operatorId = "KESTREL",
            primaryWeaponId = "MP5",
            loadouts = emptyList(),
            recruits = emptyList()
        )
        val initial = engine.snapshot()
        assertEquals(4, initial.cityPois.size)
        assertEquals(0, initial.cityAlertLevel)

        engine.startCityJob(CityJobKind.DELIVERY)
        assertNotNull(engine.snapshot().activeCityJob)

        engine.step(0.03f, Vec2(0f, 0f), Vec2(1f, 0f), firing = true, sprintingWanted = false)
        assertEquals(1, engine.snapshot().cityAlertLevel)
        assertTrue(engine.drainSoundEvents().contains(TacticalSoundEvent.SHOT_MP5))

        engine.finishTrainingOrCityEarly()
        assertTrue(engine.snapshot().finished)
        assertTrue(engine.snapshot().victory)
    }
}
