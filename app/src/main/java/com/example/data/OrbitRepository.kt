package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.social.PersonalRecords
import com.example.social.PersonalRecordsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.orbitDataStore: DataStore<Preferences> by preferencesDataStore(name = "orbit_prefs")

class OrbitRepository(private val context: Context) : PersonalRecordsStore {

  private object Keys {
    val BEST_SCORE = intPreferencesKey("best_score")
    val GAMES_PLAYED = intPreferencesKey("games_played")
    val TOTAL_DOTS_ATTACHED = intPreferencesKey("total_dots_attached")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
  }

  val personalRecordsFlow: Flow<PersonalRecords> =
    context.orbitDataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        PersonalRecords(
          bestScore = prefs[Keys.BEST_SCORE] ?: 0,
          gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
          totalDotsAttached = prefs[Keys.TOTAL_DOTS_ATTACHED] ?: 0,
          soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        )
      }

  override suspend fun recordGameResult(score: Int) {
    context.orbitDataStore.edit { prefs ->
      val currentBest = prefs[Keys.BEST_SCORE] ?: 0
      if (score > currentBest) {
        prefs[Keys.BEST_SCORE] = score
      }
      prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
      prefs[Keys.TOTAL_DOTS_ATTACHED] = (prefs[Keys.TOTAL_DOTS_ATTACHED] ?: 0) + score
    }
  }

  suspend fun updateBestScoreIfHigher(score: Int) {
    context.orbitDataStore.edit { prefs ->
      val currentBest = prefs[Keys.BEST_SCORE] ?: 0
      if (score > currentBest) {
        prefs[Keys.BEST_SCORE] = score
      }
    }
  }

  override suspend fun setSoundEnabled(enabled: Boolean) {
    context.orbitDataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = enabled
    }
  }
}
