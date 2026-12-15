package com.gargagusu.hexbridge.model

import kotlin.math.max

enum class MatchOutcome(val labelTr: String) {
    VICTORY("ZAFER"),
    DEFEAT("BOZGUN"),
}

/**
 * LoL istemcisinin `lol-end-of-game` ve `lol-match-history` LCU katılımcı şemasına uygun veri modeli.
 */
data class EndOfGameParticipant(
    val participantId: Int,
    val side: DraftSide,
    val summonerName: String,
    val tagLine: String,
    val championId: String,
    val championNameTr: String,
    val role: ChampionRole,
    val isLocalPlayer: Boolean = false,
    val kills: Int,
    val deaths: Int,
    val assists: Int,
    val damageToChampions: Int,
    val damageTaken: Int,
    val cs: Int,
    val goldEarned: Int,
    val visionScore: Int,
    val objectiveDamage: Int,
    val itemIds: List<Int>,
) {
    val kdaText: String
        get() = "$kills / $deaths / $assists"

    val kdaRatio: Double
        get() = (kills + assists).toDouble() / max(1, deaths).toDouble()
}

/**
 * Tek bir tamamlanmış maçın LCU Oyun Sonu / Maç Geçmişi kaydı (10 oyuncu).
 */
data class PostGameMatchRecord(
    val matchId: String,
    val gameModeLabelTr: String,
    val durationSeconds: Int,
    val outcome: MatchOutcome,
    val playedAtLabelTr: String,
    val blueTeamObjectivesTr: String,
    val redTeamObjectivesTr: String,
    val participants: List<EndOfGameParticipant>,
) {
    val localPlayer: EndOfGameParticipant
        get() = participants.firstOrNull { it.isLocalPlayer } ?: participants.first()

    val blueTeam: List<EndOfGameParticipant>
        get() = participants.filter { it.side == DraftSide.BLUE }

    val redTeam: List<EndOfGameParticipant>
        get() = participants.filter { it.side == DraftSide.RED }

    val formattedDuration: String
        get() {
            val mins = durationSeconds / 60
            val secs = durationSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }

    val durationMinutes: Double
        get() = max(1, durationSeconds) / 60.0

    val maxDamageToChampions: Int
        get() = participants.maxOfOrNull { it.damageToChampions }?.coerceAtLeast(1) ?: 1

    val localTeamTotalDamage: Int
        get() = participants
            .filter { it.side == localPlayer.side }
            .sumOf { it.damageToChampions }
            .coerceAtLeast(1)

    val localDamageSharePercent: Double
        get() = (localPlayer.damageToChampions.toDouble() / localTeamTotalDamage.toDouble()) * 100.0

    val localCsPerMinute: Double
        get() = localPlayer.cs.toDouble() / durationMinutes
}

data class AiCoachAnalysis(
    val headlineTr: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val nextMatchTip: String,
    val modelUsed: String,
    val rawTextFallback: String? = null,
)

sealed interface CoachAnalysisUiState {
    data object Idle : CoachAnalysisUiState
    data object Loading : CoachAnalysisUiState
    data class MissingApiKey(val message: String) : CoachAnalysisUiState
    data class WaitingForLcuData(val message: String) : CoachAnalysisUiState
    data class Success(val analysis: AiCoachAnalysis) : CoachAnalysisUiState
    data class Error(val message: String) : CoachAnalysisUiState
}

data class CoachQaMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
)

sealed interface CoachQaUiState {
    data object Idle : CoachQaUiState
    data object Loading : CoachQaUiState
    data class Streaming(val partialText: String) : CoachQaUiState
    data class Error(val message: String) : CoachQaUiState
}

sealed interface LiveCoachUiState {
    data object Idle : LiveCoachUiState
    data class Loading(val phaseLabelTr: String) : LiveCoachUiState
    data class MissingApiKey(val message: String) : LiveCoachUiState
    data class WaitingForLcuData(val message: String) : LiveCoachUiState
    data class Success(
        val phaseLabelTr: String,
        val responseText: String,
        val modelUsed: String,
    ) : LiveCoachUiState
    data class Error(val message: String) : LiveCoachUiState
}
