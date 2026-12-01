package com.charlietaff.mytalkingtaff.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.charlietaff.mytalkingtaff.game.PlayerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.taffDataStore: DataStore<Preferences> by preferencesDataStore(name = "taff_save")

/**
 * Offline save game. Coins, unlocks, settings, meters and every stat counter
 * survive restarts. Stats are stored as individual int keys prefixed with "stat_",
 * so adding a new counter never needs a migration.
 */
class GameStore(context: Context) {
    private val store = context.applicationContext.taffDataStore

    val state: Flow<PlayerState> = store.data
        .catch { e -> if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e }
        .map { it.toState() }

    /**
     * Atomically read-modify-write the save. Returns (before, after).
     */
    suspend fun update(transform: (PlayerState) -> PlayerState): Pair<PlayerState, PlayerState> {
        var before = PlayerState()
        var after = PlayerState()
        store.edit { prefs ->
            before = prefs.toState()
            after = transform(before)
            prefs.write(after)
        }
        return before to after
    }

    private fun Preferences.toState(): PlayerState {
        val d = PlayerState()
        val stats = HashMap<String, Int>()
        for ((k, v) in asMap()) {
            if (k.name.startsWith(STAT_PREFIX) && v is Int) stats[k.name.removePrefix(STAT_PREFIX)] = v
        }
        return PlayerState(
            loaded = true,
            coins = this[COINS] ?: d.coins,
            owned = this[OWNED] ?: d.owned,
            room = this[ROOM] ?: d.room,
            filter = this[FILTER] ?: d.filter,
            accessories = this[ACCESSORIES] ?: d.accessories,
            achievements = this[ACHIEVEMENTS] ?: d.achievements,
            stats = stats,
            muted = this[MUTED] ?: d.muted,
            haptics = this[HAPTICS] ?: d.haptics,
            voiceEcho = this[VOICE_ECHO] ?: d.voiceEcho,
            subtitles = this[SUBTITLES] ?: d.subtitles,
            ttsPitch = this[TTS_PITCH] ?: d.ttsPitch,
            ttsRate = this[TTS_RATE] ?: d.ttsRate,
            lastCheckInDay = this[LAST_CHECKIN] ?: d.lastCheckInDay,
            checkInStreak = this[CHECKIN_STREAK] ?: d.checkInStreak,
            hype = this[HYPE] ?: d.hype,
            uptime = this[UPTIME] ?: d.uptime,
            banter = this[BANTER] ?: d.banter,
            metersAt = this[METERS_AT] ?: d.metersAt,
            sfxVolume = this[SFX_VOL] ?: d.sfxVolume,
            voiceVolume = this[VOICE_VOL] ?: d.voiceVolume,
            ambienceVolume = this[AMB_VOL] ?: d.ambienceVolume,
            sfxOn = this[SFX_ON] ?: d.sfxOn,
            voiceOn = this[VOICE_ON] ?: d.voiceOn,
            ambienceOn = this[AMB_ON] ?: d.ambienceOn,
            letterbox = this[LETTERBOX] ?: d.letterbox,
            filmGrain = this[GRAIN] ?: d.filmGrain,
            parallax = this[PARALLAX] ?: d.parallax,
            likedLines = this[LIKED_LINES] ?: d.likedLines,
        )
    }

    private fun MutablePreferences.write(s: PlayerState) {
        this[COINS] = s.coins
        this[OWNED] = s.owned
        this[ROOM] = s.room
        this[FILTER] = s.filter
        this[ACCESSORIES] = s.accessories
        this[ACHIEVEMENTS] = s.achievements
        this[MUTED] = s.muted
        this[HAPTICS] = s.haptics
        this[VOICE_ECHO] = s.voiceEcho
        this[SUBTITLES] = s.subtitles
        this[TTS_PITCH] = s.ttsPitch
        this[TTS_RATE] = s.ttsRate
        this[LAST_CHECKIN] = s.lastCheckInDay
        this[CHECKIN_STREAK] = s.checkInStreak
        this[HYPE] = s.hype
        this[UPTIME] = s.uptime
        this[BANTER] = s.banter
        this[METERS_AT] = s.metersAt
        this[SFX_VOL] = s.sfxVolume
        this[VOICE_VOL] = s.voiceVolume
        this[AMB_VOL] = s.ambienceVolume
        this[SFX_ON] = s.sfxOn
        this[VOICE_ON] = s.voiceOn
        this[AMB_ON] = s.ambienceOn
        this[LETTERBOX] = s.letterbox
        this[GRAIN] = s.filmGrain
        this[PARALLAX] = s.parallax
        this[LIKED_LINES] = s.likedLines
        for ((k, v) in s.stats) this[intPreferencesKey(STAT_PREFIX + k)] = v
    }

    private companion object {
        const val STAT_PREFIX = "stat_"
        val COINS = intPreferencesKey("coins")
        val OWNED = stringSetPreferencesKey("owned")
        val ROOM = stringPreferencesKey("room")
        val FILTER = stringPreferencesKey("filter")
        val ACCESSORIES = stringSetPreferencesKey("accessories")
        val ACHIEVEMENTS = stringSetPreferencesKey("achievements")
        val MUTED = booleanPreferencesKey("muted")
        val HAPTICS = booleanPreferencesKey("haptics")
        val VOICE_ECHO = booleanPreferencesKey("voice_echo")
        val SUBTITLES = booleanPreferencesKey("subtitles")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val LAST_CHECKIN = longPreferencesKey("last_checkin_day")
        val CHECKIN_STREAK = intPreferencesKey("checkin_streak")
        val HYPE = floatPreferencesKey("meter_hype")
        val UPTIME = floatPreferencesKey("meter_uptime")
        val BANTER = floatPreferencesKey("meter_banter")
        val METERS_AT = longPreferencesKey("meters_at")
        val SFX_VOL = floatPreferencesKey("mix_sfx_vol")
        val VOICE_VOL = floatPreferencesKey("mix_voice_vol")
        val AMB_VOL = floatPreferencesKey("mix_amb_vol")
        val SFX_ON = booleanPreferencesKey("mix_sfx_on")
        val VOICE_ON = booleanPreferencesKey("mix_voice_on")
        val AMB_ON = booleanPreferencesKey("mix_amb_on")
        val LETTERBOX = booleanPreferencesKey("cinema_letterbox")
        val GRAIN = booleanPreferencesKey("cinema_grain")
        val PARALLAX = booleanPreferencesKey("parallax")
        val LIKED_LINES = stringSetPreferencesKey("liked_lines")
    }
}
