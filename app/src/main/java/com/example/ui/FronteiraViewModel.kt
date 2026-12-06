package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AttachmentSlot
import com.example.data.FronteiraCloudRepository
import com.example.data.OperationOutcomeSummary
import com.example.data.remote.GuildDoc
import com.example.data.remote.OperationRecordDoc
import com.example.data.remote.OperatorProfileDoc
import com.example.data.remote.SquadRecruitDoc
import com.example.data.remote.WeaponLoadoutDoc
import com.example.model.DifficultyLevel
import com.example.model.OperationMode
import com.example.model.PersonnelRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FronteiraUiState(
    val profile: OperatorProfileDoc = OperatorProfileDoc(),
    val loadouts: List<WeaponLoadoutDoc> = emptyList(),
    val recruits: List<SquadRecruitDoc> = emptyList(),
    val records: List<OperationRecordDoc> = emptyList(),
    val myGuild: GuildDoc? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val selectedMode: OperationMode = OperationMode.BATTLE_ROYALE,
    val selectedDifficulty: DifficultyLevel = DifficultyLevel.REGULAR,
    val selectedCampaignPhase: Int = 1,
    val trainingInProgressRecruitId: String? = null,
    val lastOutcome: OperationOutcomeSummary? = null,
    val toastMessage: String? = null
)

class FronteiraViewModel(
    private val repository: FronteiraCloudRepository,
    private val currentUserId: String,
    displayName: String?
) : ViewModel() {

    private val selectedMode = MutableStateFlow(OperationMode.BATTLE_ROYALE)
    private val selectedDifficulty = MutableStateFlow(DifficultyLevel.REGULAR)
    private val selectedCampaignPhase = MutableStateFlow(1)
    private val trainingRecruitId = MutableStateFlow<String?>(null)
    private val lastOutcome = MutableStateFlow<OperationOutcomeSummary?>(null)
    private val toastMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FronteiraUiState>

    init {
        viewModelScope.launch {
            repository.ensureSeeded(displayName).onFailure { err ->
                errorMessage.value = err.localizedMessage ?: "Falha ao inicializar perfil na nuvem."
            }
        }

        val cloudFlow = combine(
            repository.observeProfile(currentUserId).unwrapFirestoreErrors(null),
            repository.observeLoadouts(currentUserId).unwrapFirestoreErrors(emptyList()),
            repository.observeRecruits(currentUserId).unwrapFirestoreErrors(emptyList()),
            repository.observeRecords(currentUserId).unwrapFirestoreErrors(emptyList()),
            repository.observeMyGuild(currentUserId).unwrapFirestoreErrors(null)
        ) { profile, loadouts, recruits, records, guild ->
            CloudBundle(
                profile = profile,
                loadouts = loadouts,
                recruits = recruits,
                records = records,
                guild = guild
            )
        }

        val selectionFlow = combine(
            selectedMode,
            selectedDifficulty,
            selectedCampaignPhase,
            trainingRecruitId,
            lastOutcome
        ) { mode, diff, phase, trainingId, outcome ->
            SelectionData(mode, diff, phase, trainingId, outcome)
        }

        uiState = combine(cloudFlow, selectionFlow, toastMessage, errorMessage) { cloud, sel, toast, err ->
            val resolvedProfile = cloud.profile ?: OperatorProfileDoc(userId = currentUserId)
            val unlocked = resolvedProfile.unlockedCampaignPhase.toInt().coerceIn(1, 4)
            FronteiraUiState(
                profile = resolvedProfile,
                loadouts = cloud.loadouts,
                recruits = cloud.recruits,
                records = cloud.records,
                myGuild = cloud.guild,
                isLoading = cloud.profile == null && err == null,
                errorMessage = err,
                selectedMode = sel.mode,
                selectedDifficulty = sel.diff,
                selectedCampaignPhase = sel.phase.coerceAtMost(unlocked),
                trainingInProgressRecruitId = sel.trainingId,
                lastOutcome = sel.outcome,
                toastMessage = toast
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FronteiraUiState()
        )
    }

    private fun <T> Flow<T>.unwrapFirestoreErrors(fallback: T): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        errorMessage.value = firestoreError?.localizedMessage
            ?: error.localizedMessage
            ?: "Erro de sincronização com o Firestore."
        emit(fallback)
    }

    fun selectMode(mode: OperationMode) {
        selectedMode.value = mode
    }

    fun selectDifficulty(difficulty: DifficultyLevel) {
        selectedDifficulty.value = difficulty
    }

    fun selectCampaignPhase(phaseId: Int) {
        val unlocked = uiState.value.profile.unlockedCampaignPhase.toInt()
        if (phaseId <= unlocked) {
            selectedCampaignPhase.value = phaseId
        } else {
            showToast("Conclua a Fase ${phaseId - 1} para liberar a Fase $phaseId.")
        }
    }

    fun selectOperator(operatorId: String) {
        viewModelScope.launch {
            repository.selectOperator(operatorId)
                .onSuccess { showToast("Operador $operatorId designado para a operação.") }
                .onFailure { showToast(it.localizedMessage ?: "Falha ao alterar operador.") }
        }
    }

    fun equipWeapon(weaponId: String) {
        viewModelScope.launch {
            repository.equipWeapon(weaponId)
                .onSuccess { showToast("Equipamento principal alterado para $weaponId.") }
                .onFailure { showToast(it.localizedMessage ?: "Falha ao equipar arma.") }
        }
    }

    fun upgradeAttachment(weaponId: String, slot: AttachmentSlot) {
        val profile = uiState.value.profile
        val loadout = uiState.value.loadouts.firstOrNull { it.weaponId == weaponId }
            ?: WeaponLoadoutDoc(weaponId = weaponId)
        viewModelScope.launch {
            repository.upgradeAttachment(profile, loadout, slot)
                .onSuccess { upgraded ->
                    if (upgraded) {
                        showToast("${slot.label} de $weaponId aprimorado!")
                    } else {
                        showToast("Créditos insuficientes ou nível máximo atingido.")
                    }
                }
                .onFailure { showToast(it.localizedMessage ?: "Erro ao aprimorar módulo.") }
        }
    }

    fun toggleSound() {
        val current = uiState.value.profile.soundEnabled
        viewModelScope.launch {
            repository.toggleSound(current)
        }
    }

    fun recruitSoldier() {
        val count = uiState.value.recruits.size
        viewModelScope.launch {
            repository.recruitSoldier(count)
                .onSuccess { recruited ->
                    if (recruited) {
                        showToast("Novo militar recrutado para a Base FZ.")
                    } else {
                        showToast("Efetivo máximo da unidade (4/4) atingido.")
                    }
                }
                .onFailure { showToast(it.localizedMessage ?: "Erro ao recrutar militar.") }
        }
    }

    fun startRecruitTraining(recruit: SquadRecruitDoc, isPhysical: Boolean) {
        if (trainingRecruitId.value != null) {
            showToast("Um treinamento já está em andamento na base.")
            return
        }
        trainingRecruitId.value = recruit.id
        viewModelScope.launch {
            delay(2_200L)
            repository.completeTraining(recruit, isPhysical)
                .onSuccess {
                    val kind = if (isPhysical) "TAF Físico" else "Treino de Tiro"
                    showToast("${recruit.fullName} concluiu o $kind!")
                }
                .onFailure { showToast(it.localizedMessage ?: "Falha no registro do treino.") }
            trainingRecruitId.value = null
        }
    }

    fun assignRecruitRole(recruit: SquadRecruitDoc, role: PersonnelRole) {
        viewModelScope.launch {
            repository.assignRecruitRole(recruit, role)
                .onSuccess { showToast("${recruit.fullName} designado como ${role.label}.") }
                .onFailure { showToast(it.localizedMessage ?: "Erro ao designar função.") }
        }
    }

    fun finishOperation(
        victory: Boolean,
        kills: Int,
        durationSeconds: Int,
        cityCreditsEarned: Int,
        cityDeliveriesEarned: Int,
        cityJobsEarned: Int,
        summaryText: String
    ) {
        val state = uiState.value
        val phaseId = if (state.selectedMode == OperationMode.CAMPAIGN) state.selectedCampaignPhase else null
        viewModelScope.launch {
            repository.recordOperationResult(
                profile = state.profile,
                mode = state.selectedMode,
                difficulty = state.selectedDifficulty,
                phaseId = phaseId,
                weaponId = state.profile.equippedWeaponId,
                victory = victory,
                kills = kills,
                durationSeconds = durationSeconds,
                cityCreditsEarned = cityCreditsEarned,
                cityDeliveriesEarned = cityDeliveriesEarned,
                cityJobsEarned = cityJobsEarned,
                summaryText = summaryText
            ).onSuccess { outcome ->
                lastOutcome.value = outcome
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Erro ao salvar operação na nuvem.")
            }
        }
    }

    fun createGuild(code: String, name: String, tag: String, bannerColor: String) {
        viewModelScope.launch {
            repository.createGuild(code, name, tag, bannerColor)
                .onSuccess { showToast("Guilda fundada! Selo de Fundador desbloqueado.") }
                .onFailure { showToast(it.localizedMessage ?: "Não foi possível criar a guilda.") }
        }
    }

    fun joinGuildByCode(code: String) {
        viewModelScope.launch {
            repository.joinGuildByCode(code)
                .onSuccess { showToast("Você ingressou na guilda!") }
                .onFailure { showToast(it.localizedMessage ?: "Não foi possível entrar na guilda.") }
        }
    }

    fun upgradeGuildEmblem() {
        val guild = uiState.value.myGuild ?: return
        val profile = uiState.value.profile
        viewModelScope.launch {
            repository.upgradeGuildEmblem(guild, profile)
                .onSuccess { upgraded ->
                    if (upgraded) {
                        showToast("Brasão da guilda aprimorado!")
                    } else {
                        showToast("Créditos FZ insuficientes ou nível máximo do brasão.")
                    }
                }
                .onFailure { showToast(it.localizedMessage ?: "Erro ao aprimorar brasão.") }
        }
    }

    fun leaveGuild() {
        val guild = uiState.value.myGuild ?: return
        viewModelScope.launch {
            repository.leaveGuild(guild)
                .onSuccess { showToast("Você saiu da guilda.") }
                .onFailure { showToast(it.localizedMessage ?: "Falha ao sair da guilda.") }
        }
    }

    fun clearOutcome() {
        lastOutcome.value = null
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory(currentUserId)
                .onSuccess { showToast("Histórico de operações limpo.") }
                .onFailure { showToast(it.localizedMessage ?: "Falha ao limpar histórico.") }
        }
    }

    fun dismissToast() {
        toastMessage.value = null
    }

    fun dismissError() {
        errorMessage.value = null
    }

    private fun showToast(msg: String) {
        toastMessage.value = msg
    }

    private data class CloudBundle(
        val profile: OperatorProfileDoc?,
        val loadouts: List<WeaponLoadoutDoc>,
        val recruits: List<SquadRecruitDoc>,
        val records: List<OperationRecordDoc>,
        val guild: GuildDoc?
    )

    private data class SelectionData(
        val mode: OperationMode,
        val diff: DifficultyLevel,
        val phase: Int,
        val trainingId: String?,
        val outcome: OperationOutcomeSummary?
    )
}
