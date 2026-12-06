package com.example.model

enum class OperationMode(
    val code: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val metaLeft: String,
    val metaRight: String,
    val recommended: Boolean = false
) {
    BATTLE_ROYALE(
        code = "01",
        title = "BATTLE ROYALE",
        subtitle = "Seja o último de pé. A zona não espera.",
        tag = "O ÚLTIMO SOBREVIVENTE",
        metaLeft = "SOLO VS. IA",
        metaRight = "ZONA SEGURA",
        recommended = true
    ),
    EXTRACTION(
        code = "02",
        title = "EXTRAÇÃO",
        subtitle = "Recupere os suprimentos. Volte com vida.",
        tag = "ENTRE. COLETE. ESCAPE.",
        metaLeft = "SOLO VS. IA",
        metaRight = "MISSÃO TÁTICA"
    ),
    CAMPAIGN(
        code = "04",
        title = "CAMPANHA",
        subtitle = "Reconheça. Avance. Defenda. Escape.",
        tag = "QUATRO FASES NA ILHA",
        metaLeft = "SOLO VS. IA",
        metaRight = "QUATRO FASES"
    ),
    TRAINING(
        code = "03",
        title = "CAMPO DE TREINO",
        subtitle = "Domine seu arsenal. Aperfeiçoe sua mira.",
        tag = "PREPARE-SE PARA A ZONA",
        metaLeft = "ALVOS DE TREINO",
        metaRight = "SEM PRESSÃO"
    ),
    ZOMBIES(
        code = "05",
        title = "ZUMBIS",
        subtitle = "Resista às ondas e enfrente a criatura final.",
        tag = "CONTENÇÃO NA ILHA",
        metaLeft = "SOLO VS. IA",
        metaRight = "5 ONDAS"
    ),
    MUTANTS(
        code = "06",
        title = "MUTANTES",
        subtitle = "Sobreviva às 3 rodadas de mutação na ilha.",
        tag = "HUMANOS E MUTANTES",
        metaLeft = "SOLO VS. IA",
        metaRight = "3 RODADAS"
    ),
    INDEPENDENT(
        code = "07",
        title = "MODO INDEPENDENTE",
        subtitle = "Cidade aberta, rotinas, trabalhos e serviços.",
        tag = "SUA ROTINA, SEU CAMINHO",
        metaLeft = "CIDADE LIVRE",
        metaRight = "SEM PRAZO"
    )
}

enum class CityJobKind(
    val label: String,
    val cargoName: String,
    val payCredits: Int
) {
    DELIVERY("ENTREGA URBANA", "Encomenda", 250),
    SUPPLY("LOGÍSTICA MILITAR", "Caixa de suprimentos", 350),
    MEDICAL("TRANSPORTE MÉDICO", "Material de atendimento", 400)
}

enum class GuildBannerColor(val label: String, val hex: Long) {
    AMBER("ÂMBAR FZ", 0xFFE7B15B),
    RADAR("VERDE RADAR", 0xFF6BC77E),
    CRIMSON("ESCARLATE", 0xFFE05A47),
    COBALT("AZUL TÁTICO", 0xFF56B4E9)
}

enum class DifficultyLevel(
    val label: String,
    val enemyHpMult: Float,
    val enemyDmgMult: Float,
    val xpMult: Float
) {
    RECRUTA("RECRUTA", 0.8f, 0.75f, 0.9f),
    REGULAR("REGULAR", 1.0f, 1.0f, 1.0f),
    VETERANO("VETERANO", 1.35f, 1.3f, 1.4f)
}

enum class CampaignGoal {
    INTEL_EXTRACT,
    ASSAULT_EXTRACT,
    HOLD_ANTENNA
}

data class CampaignPhase(
    val id: Int,
    val name: String,
    val tag: String,
    val goal: CampaignGoal,
    val timeLimitSeconds: Int,
    val holdSeconds: Int,
    val intelRequired: Int,
    val enemyCount: Int,
    val description: String
)

object FronteiraCatalog {
    val campaignPhases = listOf(
        CampaignPhase(
            id = 1,
            name = "Sinal na costa",
            tag = "RECONHECIMENTO",
            goal = CampaignGoal.INTEL_EXTRACT,
            timeLimitSeconds = 210,
            holdSeconds = 0,
            intelRequired = 2,
            enemyCount = 4,
            description = "Recupere os 2 arquivos amarelos no setor costeiro e alcance o ponto verde de extração em até 3min30s."
        ),
        CampaignPhase(
            id = 2,
            name = "Queda do comando",
            tag = "ASSALTO",
            goal = CampaignGoal.ASSAULT_EXTRACT,
            timeLimitSeconds = 240,
            holdSeconds = 0,
            intelRequired = 0,
            enemyCount = 6,
            description = "Ataque a base hostil ampliada no setor norte, neutralize seus 6 defensores e volte ao ponto verde de retirada."
        ),
        CampaignPhase(
            id = 3,
            name = "Linha de transmissão",
            tag = "DEFESA",
            goal = CampaignGoal.HOLD_ANTENNA,
            timeLimitSeconds = 180,
            holdSeconds = 45,
            intelRequired = 0,
            enemyCount = 7,
            description = "Alcance a antena azul e mantenha o perímetro livre de hostis por 45 segundos acumulados dentro de 3 minutos."
        ),
        CampaignPhase(
            id = 4,
            name = "Última rota",
            tag = "EXTRAÇÃO FINAL",
            goal = CampaignGoal.INTEL_EXTRACT,
            timeLimitSeconds = 420,
            holdSeconds = 0,
            intelRequired = 3,
            enemyCount = 9,
            description = "Recupere os 3 arquivos do depósito oeste, posto leste e estrada central e alcance a base aliada ao sul."
        )
    )

    val weapons = listOf(
        WeaponSpec(
            id = "M4A1",
            name = "M4A1",
            category = "FUZIL TÁTICO · 5.56 MM",
            caliber = "5.56 MM",
            damage = 22f,
            fireRatePerSec = 7.5f,
            range = 420f,
            magSize = 30,
            reserveMax = 180,
            reloadSeconds = 1.6f,
            spreadDeg = 3.2f,
            isAutomatic = true,
            statDamage = 0.72f,
            statFireRate = 0.78f,
            statPrecision = 0.76f,
            statRange = 0.74f,
            description = "Plataforma modular padrão da Unidade FZ. Equilíbrio letal entre cadência e precisão a média distância."
        ),
        WeaponSpec(
            id = "MP5",
            name = "MP5",
            category = "SUBMETRALHADORA · 9 MM",
            caliber = "9 MM",
            damage = 16f,
            fireRatePerSec = 10.5f,
            range = 310f,
            magSize = 30,
            reserveMax = 180,
            reloadSeconds = 1.3f,
            spreadDeg = 4.6f,
            isAutomatic = true,
            statDamage = 0.54f,
            statFireRate = 0.94f,
            statPrecision = 0.68f,
            statRange = 0.52f,
            description = "Compacta e agressiva em combates urbanos e interiores. Alta mobilidade com recarga ágil."
        ),
        WeaponSpec(
            id = "L96",
            name = "L96",
            category = "PRECISÃO · 7.62 MM",
            caliber = "7.62 MM",
            damage = 74f,
            fireRatePerSec = 1.35f,
            range = 640f,
            magSize = 5,
            reserveMax = 40,
            reloadSeconds = 2.2f,
            spreadDeg = 0.6f,
            isAutomatic = false,
            statDamage = 0.98f,
            statFireRate = 0.28f,
            statPrecision = 0.98f,
            statRange = 0.98f,
            description = "Fuzil de ferrolho com mira telescópica de longo alcance. Capaz de abater alvos blindados com um disparo preciso."
        ),
        WeaponSpec(
            id = "P226",
            name = "P226",
            category = "PISTOLA TÁTICA · 9 MM",
            caliber = "9 MM",
            damage = 24f,
            fireRatePerSec = 4.2f,
            range = 260f,
            magSize = 15,
            reserveMax = 90,
            reloadSeconds = 1.0f,
            spreadDeg = 2.4f,
            isAutomatic = false,
            statDamage = 0.58f,
            statFireRate = 0.55f,
            statPrecision = 0.80f,
            statRange = 0.45f,
            description = "Arma secundária confiável para emergências quando o carregador principal esgota sob fogo pesado."
        )
    )

    val operators = listOf(
        OperatorSpec(
            id = "VULTURE",
            callsign = "VULTURE",
            role = "ASSALTO",
            uniform = "Uniforme original · Estágio 1",
            abilityName = "Rastro do Caçador",
            abilityDescription = "Revela ameaças próximas no radar e amplia velocidade de movimento e cadência por 6s.",
            bonusHp = 0,
            bonusSpeed = 1.06f
        ),
        OperatorSpec(
            id = "SPECTRE",
            callsign = "SPECTRE",
            role = "RECONHECIMENTO",
            uniform = "Traje Sombra · Ilha de Cinzas",
            abilityName = "Pulso Radar",
            abilityDescription = "Emite varredura tática que marca todos os alvos no setor e aumenta precisão dos disparos.",
            bonusHp = 0,
            bonusSpeed = 1.03f
        ),
        OperatorSpec(
            id = "KESTREL",
            callsign = "KESTREL",
            role = "ENGENHEIRO",
            uniform = "Colete Modular · Unidade FZ",
            abilityName = "Escudo Tático",
            abilityDescription = "Regenera 35 de vida imediatamente e implanta uma barreira balística reforçada à frente.",
            bonusHp = 15,
            bonusSpeed = 1.0f
        ),
        OperatorSpec(
            id = "TITAN",
            callsign = "TITAN",
            role = "SUPORTE PESADO",
            uniform = "Blindagem Pesada · Estágio 2",
            abilityName = "Sobrecarga",
            abilityDescription = "Recarrega instantaneamente a arma equipada e aumenta o dano dos projéteis em +40% por 6s.",
            bonusHp = 25,
            bonusSpeed = 0.96f
        )
    )

    val combatRanks = listOf(
        CombatRank(id = "recruta", label = "Recruta", minLevel = 1),
        CombatRank(id = "soldado", label = "Soldado", minLevel = 3),
        CombatRank(id = "cabo", label = "Cabo", minLevel = 6),
        CombatRank(id = "sargento", label = "Sargento", minLevel = 10),
        CombatRank(id = "tenente", label = "Tenente", minLevel = 15),
        CombatRank(id = "capitao", label = "Capitão", minLevel = 22)
    )

    fun rankForLevel(level: Int): CombatRank {
        return combatRanks.lastOrNull { level >= it.minLevel } ?: combatRanks.first()
    }

    fun weaponById(id: String): WeaponSpec {
        return weapons.firstOrNull { it.id == id } ?: weapons.first()
    }

    fun operatorById(id: String): OperatorSpec {
        return operators.firstOrNull { it.id == id } ?: operators.first()
    }

    fun phaseById(id: Int): CampaignPhase {
        return campaignPhases.firstOrNull { it.id == id } ?: campaignPhases.first()
    }
}

data class WeaponSpec(
    val id: String,
    val name: String,
    val category: String,
    val caliber: String,
    val damage: Float,
    val fireRatePerSec: Float,
    val range: Float,
    val magSize: Int,
    val reserveMax: Int,
    val reloadSeconds: Float,
    val spreadDeg: Float,
    val isAutomatic: Boolean,
    val statDamage: Float,
    val statFireRate: Float,
    val statPrecision: Float,
    val statRange: Float,
    val description: String
)

data class OperatorSpec(
    val id: String,
    val callsign: String,
    val role: String,
    val uniform: String,
    val abilityName: String,
    val abilityDescription: String,
    val bonusHp: Int,
    val bonusSpeed: Float
)

data class CombatRank(
    val id: String,
    val label: String,
    val minLevel: Int
)

enum class BaseDivision(val label: String, val description: String, val bonusLabel: String) {
    INFANTARIA("INFANTARIA", "Vigilância dos acessos e patrulha da unidade.", "+10% Dano Tático"),
    LOGISTICA("LOGÍSTICA", "Transporte de materiais e reposição de suprimentos.", "+1 Kit Médico Inicial"),
    SAUDE("SAÚDE", "Atendimento seguro e apoio aos militares da unidade.", "+15 HP Máximo"),
    RECONHECIMENTO("RECONHECIMENTO", "Observação dos setores e alerta de ameaças.", "+18% Alcance Radar")
}

enum class PersonnelRole(val label: String, val division: BaseDivision) {
    RECRUTA("RECRUTA", BaseDivision.INFANTARIA),
    VIGIA("VIGIA", BaseDivision.INFANTARIA),
    PATRULHEIRO("PATRULHEIRO", BaseDivision.INFANTARIA),
    INTENDENTE("INTENDENTE", BaseDivision.LOGISTICA),
    SOCORRISTA("SOCORRISTA", BaseDivision.SAUDE),
    OBSERVADOR("OBSERVADOR", BaseDivision.RECONHECIMENTO)
}
