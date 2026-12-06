package com.example.data

import android.content.Context
import com.example.R
import com.example.data.remote.GuildDoc
import com.example.data.remote.OperationRecordDoc
import com.example.data.remote.OperationType
import com.example.data.remote.OperatorProfileDoc
import com.example.data.remote.SquadRecruitDoc
import com.example.data.remote.WeaponLoadoutDoc
import com.example.data.remote.handleFirestoreError
import com.example.model.DifficultyLevel
import com.example.model.FronteiraCatalog
import com.example.model.OperationMode
import com.example.model.PersonnelRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FronteiraCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Operador precisa estar autenticado com Google.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<OperatorProfileDoc?> = flow {
        require(userId.isNotBlank()) { "UID inválido" }
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(OperatorProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                }
        )
    }

    fun observeLoadouts(userId: String): Flow<List<WeaponLoadoutDoc>> = flow {
        require(userId.isNotBlank()) { "UID inválido" }
        val path = "users/$userId/loadouts"
        emitAll(
            userDoc(userId).collection("loadouts")
                .snapshots()
                .map { qs ->
                    qs.toObjects(WeaponLoadoutDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeRecruits(userId: String): Flow<List<SquadRecruitDoc>> = flow {
        require(userId.isNotBlank()) { "UID inválido" }
        val path = "users/$userId/recruits"
        emitAll(
            userDoc(userId).collection("recruits")
                .snapshots()
                .map { qs ->
                    qs.toObjects(SquadRecruitDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.id }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeRecords(userId: String): Flow<List<OperationRecordDoc>> = flow {
        require(userId.isNotBlank()) { "UID inválido" }
        val path = "users/$userId/records"
        emitAll(
            userDoc(userId).collection("records")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { qs ->
                    qs.toObjects(OperationRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeMyGuild(userId: String): Flow<GuildDoc?> = flow {
        require(userId.isNotBlank()) { "UID inválido" }
        val path = "guilds"
        emitAll(
            db.collection("guilds")
                .whereArrayContains("memberUids", userId)
                .limit(1)
                .snapshots()
                .map { qs ->
                    qs.documents.firstOrNull()
                        ?.toObject(GuildDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    private suspend fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
        throw error
    }

    suspend fun ensureSeeded(displayName: String?): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val safeCallsign = (displayName?.trim()?.take(20)?.takeIf { it.length >= 2 } ?: "VULTURE")
                val payload = mapOf(
                    "userId" to uid,
                    "callsign" to safeCallsign,
                    "operatorId" to "VULTURE",
                    "equippedWeaponId" to "M4A1",
                    "xp" to 0L,
                    "level" to 1L,
                    "points" to 150L,
                    "totalKills" to 0L,
                    "missionsCompleted" to 0L,
                    "unlockedCampaignPhase" to 1L,
                    "cityCredits" to 500L,
                    "cityDeliveries" to 0L,
                    "cityJobsCompleted" to 0L,
                    "guildId" to "",
                    "founderSealUnlocked" to false,
                    "soundEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }

            FronteiraCatalog.weapons.forEach { w ->
                val ref = userDoc(uid).collection("loadouts").document(w.id)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "weaponId" to w.id,
                            "opticLevel" to 0L,
                            "barrelLevel" to 0L,
                            "magazineLevel" to 0L,
                            "killsWithWeapon" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val recruitsSnap = userDoc(uid).collection("recruits").limit(1).get().await()
            if (recruitsSnap.isEmpty) {
                userDoc(uid).collection("recruits").document("recruit-1").set(
                    mapOf(
                        "fullName" to "Lucas Lima",
                        "codeId" to "FZ-RG-0104",
                        "roleName" to PersonnelRole.VIGIA.name,
                        "physicalPassed" to true,
                        "shootingPassed" to true,
                        "activityStatus" to "VIGILÂNCIA DO PERÍMETRO",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun selectOperator(operatorId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid"
        return try {
            require(operatorId in listOf("VULTURE", "SPECTRE", "KESTREL", "TITAN"))
            userDoc(uid).update(
                mapOf(
                    "operatorId" to operatorId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipWeapon(weaponId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid"
        return try {
            require(weaponId in listOf("M4A1", "MP5", "L96", "P226"))
            userDoc(uid).update(
                mapOf(
                    "equippedWeaponId" to weaponId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSound(currentSound: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid"
        return try {
            userDoc(uid).update(
                mapOf(
                    "soundEnabled" to !currentSound,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upgradeAttachment(
        profile: OperatorProfileDoc,
        loadout: WeaponLoadoutDoc,
        slot: AttachmentSlot
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid/loadouts/${loadout.weaponId}"
        return try {
            val currentTier = when (slot) {
                AttachmentSlot.OPTIC -> loadout.opticLevel.toInt()
                AttachmentSlot.BARREL -> loadout.barrelLevel.toInt()
                AttachmentSlot.MAGAZINE -> loadout.magazineLevel.toInt()
            }
            if (currentTier >= 2) return Result.success(false)
            val cost = (currentTier + 1) * 150L
            if (profile.points < cost) return Result.success(false)

            val fieldName = when (slot) {
                AttachmentSlot.OPTIC -> "opticLevel"
                AttachmentSlot.BARREL -> "barrelLevel"
                AttachmentSlot.MAGAZINE -> "magazineLevel"
            }
            val batch = db.batch()
            batch.update(
                userDoc(uid),
                mapOf(
                    "points" to (profile.points - cost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid).collection("loadouts").document(loadout.weaponId),
                mapOf(
                    fieldName to (currentTier + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recruitSoldier(currentCount: Int): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid/recruits"
        return try {
            if (currentCount >= 4) return Result.success(false)
            val candidates = listOf(
                Triple("recruit-1", "Lucas Lima", "FZ-RG-0104"),
                Triple("recruit-2", "Bruno Rocha", "FZ-RG-0218"),
                Triple("recruit-3", "Rafael Alves", "FZ-RG-0331"),
                Triple("recruit-4", "André Nunes", "FZ-RG-0447")
            )
            val next = candidates.getOrNull(currentCount) ?: return Result.success(false)
            userDoc(uid).collection("recruits").document(next.first).set(
                mapOf(
                    "fullName" to next.second,
                    "codeId" to next.third,
                    "roleName" to PersonnelRole.RECRUTA.name,
                    "physicalPassed" to false,
                    "shootingPassed" to false,
                    "activityStatus" to "AGUARDANDO TREINAMENTO",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeTraining(recruit: SquadRecruitDoc, isPhysical: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid/recruits/${recruit.id}"
        return try {
            val phys = if (isPhysical) true else recruit.physicalPassed
            val shoot = if (!isPhysical) true else recruit.shootingPassed
            val nextRole = if (phys && shoot && recruit.roleName == PersonnelRole.RECRUTA.name) {
                PersonnelRole.PATRULHEIRO.name
            } else recruit.roleName
            val nextStatus = when {
                phys && shoot && recruit.roleName == PersonnelRole.RECRUTA.name -> "PATRULHA ATIVA"
                phys && shoot -> "PRONTO PARA DESIGNAÇÃO"
                isPhysical -> "TAF CONCLUÍDO · FALTA TIRO"
                else -> "TIRO CONCLUÍDO · FALTA TAF"
            }
            userDoc(uid).collection("recruits").document(recruit.id).update(
                mapOf(
                    "physicalPassed" to phys,
                    "shootingPassed" to shoot,
                    "roleName" to nextRole,
                    "activityStatus" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignRecruitRole(recruit: SquadRecruitDoc, role: PersonnelRole): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid/recruits/${recruit.id}"
        return try {
            val status = when (role) {
                PersonnelRole.VIGIA -> "VIGILÂNCIA DOS ACESSOS"
                PersonnelRole.PATRULHEIRO -> "PATRULHA PERIMETRAL"
                PersonnelRole.INTENDENTE -> "REPOSIÇÃO DE SUPRIMENTOS"
                PersonnelRole.SOCORRISTA -> "APOIO MÉDICO DA UNIDADE"
                PersonnelRole.OBSERVADOR -> "RECONHECIMENTO DE SETOR"
                PersonnelRole.RECRUTA -> "EM FORMAÇÃO"
            }
            userDoc(uid).collection("recruits").document(recruit.id).update(
                mapOf(
                    "roleName" to role.name,
                    "activityStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordOperationResult(
        profile: OperatorProfileDoc,
        mode: OperationMode,
        difficulty: DifficultyLevel,
        phaseId: Int?,
        weaponId: String,
        victory: Boolean,
        kills: Int,
        durationSeconds: Int,
        cityCreditsEarned: Int,
        cityDeliveriesEarned: Int,
        cityJobsEarned: Int,
        summaryText: String
    ): Result<OperationOutcomeSummary> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid/records"
        return try {
            val baseXp = when {
                mode == OperationMode.TRAINING -> 40 + kills * 12
                mode == OperationMode.INDEPENDENT -> 60 + cityJobsEarned * 90
                victory -> 260 + kills * 45
                else -> 75 + kills * 28
            }
            val earnedXp = (baseXp * difficulty.xpMult).toInt().coerceAtLeast(25)
            val earnedPoints = if (mode == OperationMode.INDEPENDENT) {
                cityJobsEarned * 60
            } else if (victory) {
                180 + kills * 30
            } else {
                45 + kills * 15
            }

            var totalXp = profile.xp + earnedXp
            var newLevel = profile.level
            while (totalXp >= newLevel * 1000L) {
                totalXp -= newLevel * 1000L
                newLevel += 1L
            }

            val nextCampaignPhase = if (mode == OperationMode.CAMPAIGN && victory && phaseId != null) {
                maxOf(profile.unlockedCampaignPhase, (phaseId + 1L).coerceAtMost(4L))
            } else {
                profile.unlockedCampaignPhase
            }

            val batch = db.batch()
            batch.update(
                userDoc(uid),
                mapOf(
                    "xp" to totalXp,
                    "level" to newLevel,
                    "points" to (profile.points + earnedPoints),
                    "totalKills" to (profile.totalKills + kills),
                    "missionsCompleted" to (profile.missionsCompleted + if (victory) 1L else 0L),
                    "unlockedCampaignPhase" to nextCampaignPhase,
                    "cityCredits" to (profile.cityCredits + cityCreditsEarned),
                    "cityDeliveries" to (profile.cityDeliveries + cityDeliveriesEarned),
                    "cityJobsCompleted" to (profile.cityJobsCompleted + cityJobsEarned),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (kills > 0) {
                batch.update(
                    userDoc(uid).collection("loadouts").document(weaponId),
                    mapOf(
                        "killsWithWeapon" to FieldValue.increment(kills.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val recordRef = userDoc(uid).collection("records").document()
            batch.set(
                recordRef,
                mapOf(
                    "modeName" to mode.title,
                    "modeCode" to mode.code,
                    "difficultyName" to difficulty.label,
                    "phaseId" to (phaseId?.toLong() ?: 0L),
                    "weaponUsed" to weaponId,
                    "victory" to victory,
                    "kills" to kills.toLong(),
                    "durationSeconds" to durationSeconds.toLong(),
                    "xpEarned" to earnedXp.toLong(),
                    "summaryText" to summaryText.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                OperationOutcomeSummary(
                    victory = victory,
                    xpEarned = earnedXp,
                    pointsEarned = earnedPoints,
                    leveledUp = newLevel > profile.level,
                    newLevel = newLevel.toInt(),
                    unlockedNextPhase = nextCampaignPhase > profile.unlockedCampaignPhase
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createGuild(
        guildCode: String,
        name: String,
        tag: String,
        bannerColor: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanCode = guildCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val path = "guilds/$cleanCode"
        return try {
            require(cleanCode.length in 3..24) { "Código da guilda deve ter entre 3 e 24 caracteres." }
            require(name.trim().length in 3..40) { "Nome deve ter entre 3 e 40 caracteres." }
            require(tag.trim().length in 2..5) { "Sigla deve ter entre 2 e 5 letras." }
            require(bannerColor in listOf("AMBER", "RADAR", "CRIMSON", "COBALT"))

            val ref = db.collection("guilds").document(cleanCode)
            if (ref.get().await().exists()) {
                return Result.failure(IllegalStateException("Código de guilda já existe."))
            }

            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "name" to name.trim(),
                    "tag" to tag.trim().uppercase(),
                    "bannerColor" to bannerColor,
                    "emblemTier" to 1L,
                    "ownerUid" to uid,
                    "memberUids" to listOf(uid),
                    "totalScore" to 100L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "guildId" to cleanCode,
                    "founderSealUnlocked" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGuildByCode(guildCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val cleanCode = guildCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val path = "guilds/$cleanCode"
        return try {
            require(cleanCode.isNotBlank()) { "Informe o código da guilda." }
            val ref = db.collection("guilds").document(cleanCode)
            val snap = ref.get().await()
            val guild = snap.toObject(GuildDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Guilda '$cleanCode' não encontrada."))
            if (guild.memberUids.size >= 20 && uid !in guild.memberUids) {
                return Result.failure(IllegalStateException("Guilda atingiu o limite de 20 membros."))
            }
            val nextMembers = (guild.memberUids + uid).distinct()
            val batch = db.batch()
            batch.update(
                ref,
                mapOf(
                    "memberUids" to nextMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "guildId" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upgradeGuildEmblem(guild: GuildDoc, profile: OperatorProfileDoc): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "guilds/${guild.id}"
        return try {
            if (guild.ownerUid != uid) return Result.success(false)
            if (guild.emblemTier >= 5L) return Result.success(false)
            val cost = guild.emblemTier * 200L
            if (profile.points < cost) return Result.success(false)
            val batch = db.batch()
            batch.update(
                userDoc(uid),
                mapOf(
                    "points" to (profile.points - cost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("guilds").document(guild.id),
                mapOf(
                    "emblemTier" to (guild.emblemTier + 1L),
                    "totalScore" to (guild.totalScore + 250L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGuild(guild: GuildDoc): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "guilds/${guild.id}"
        return try {
            val remaining = guild.memberUids.filter { it != uid }
            val batch = db.batch()
            if (remaining.isEmpty() || guild.ownerUid == uid) {
                batch.delete(db.collection("guilds").document(guild.id))
            } else {
                batch.update(
                    db.collection("guilds").document(guild.id),
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userDoc(uid),
                mapOf(
                    "guildId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearHistory(userId: String): Result<Unit> {
        val path = "users/$userId/records"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docs = userDoc(uid).collection("records").get().await()
            val batch = db.batch()
            docs.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

enum class AttachmentSlot(val label: String) {
    OPTIC("MIRA"),
    BARREL("CANO"),
    MAGAZINE("CARREGADOR")
}

data class OperationOutcomeSummary(
    val victory: Boolean,
    val xpEarned: Int,
    val pointsEarned: Int,
    val leveledUp: Boolean,
    val newLevel: Int,
    val unlockedNextPhase: Boolean
)
