package com.example.social

/**
 * Modular extension contracts for future viral and retention features
 * (Daily Challenges, Global Leaderboard, Personal Best Records, Shareable Score Cards,
 * and Achievement System). Kept decoupled from the core offline gameplay loop.
 */
data class PersonalRecords(
  val bestScore: Int = 0,
  val gamesPlayed: Int = 0,
  val totalDotsAttached: Int = 0,
  val soundEnabled: Boolean = true,
)

data class DailyChallenge(
  val id: String,
  val dateIso: String,
  val targetScore: Int,
  val baseSpeedMultiplier: Float,
  val isCompleted: Boolean = false,
)

data class LeaderboardEntry(
  val rank: Int,
  val playerHandle: String,
  val score: Int,
  val isCurrentUser: Boolean = false,
)

data class OrbitAchievement(
  val id: String,
  val title: String,
  val thresholdScore: Int,
  val unlocked: Boolean,
)

interface PersonalRecordsStore {
  suspend fun recordGameResult(score: Int)
  suspend fun setSoundEnabled(enabled: Boolean)
}

interface DailyChallengeProvider {
  suspend fun getTodayChallenge(): DailyChallenge?
}

interface LeaderboardProvider {
  suspend fun submitScore(score: Int)
  suspend fun fetchTopScores(limit: Int = 25): List<LeaderboardEntry>
}

interface AchievementTracker {
  suspend fun evaluateMilestones(score: Int, totalDots: Int): List<OrbitAchievement>
}

interface ScoreCardGenerator {
  fun buildShareText(score: Int, bestScore: Int): String
}
