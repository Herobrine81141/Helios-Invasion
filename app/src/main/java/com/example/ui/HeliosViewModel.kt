package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GlobalChatMessage
import com.example.data.HeliosRepository
import com.example.data.MatchPlayer
import com.example.data.MatchRoom
import com.example.data.SettingsRepository
import com.example.data.UserProfile
import com.example.game.model.CharacterRoster
import com.example.game.model.CharacterSpec
import com.example.game.model.GameSettings
import com.example.game.model.ProgressionMath
import com.example.game.model.Team
import com.example.game.model.WeaponRoster
import com.example.game.model.WeaponSpec
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppScreen {
    MENU,
    LOBBY,
    PLAYING
}

class HeliosViewModel(
    private val repository: HeliosRepository,
    private val settingsRepo: SettingsRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _screen = MutableStateFlow(AppScreen.MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _selectedTeam = MutableStateFlow(Team.HUMANS)
    val selectedTeam: StateFlow<Team> = _selectedTeam.asStateFlow()

    private val _selectedHumanCharId = MutableStateFlow("vanel")
    val selectedHumanCharId: StateFlow<String> = _selectedHumanCharId.asStateFlow()

    private val _selectedAlienCharId = MutableStateFlow("nanos")
    val selectedAlienCharId: StateFlow<String> = _selectedAlienCharId.asStateFlow()

    private val _selectedHumanWeaponId = MutableStateFlow(WeaponRoster.defaultPrimaryFor(Team.HUMANS).id)
    val selectedHumanWeaponId: StateFlow<String> = _selectedHumanWeaponId.asStateFlow()

    private val _selectedAlienWeaponId = MutableStateFlow(WeaponRoster.defaultPrimaryFor(Team.ALIENS).id)
    val selectedAlienWeaponId: StateFlow<String> = _selectedAlienWeaponId.asStateFlow()

    private val _activeMatchId = MutableStateFlow<String?>(null)
    val activeMatchId: StateFlow<String?> = _activeMatchId.asStateFlow()

    private val _lobbyPlayers = MutableStateFlow<List<MatchPlayer>>(emptyList())
    val lobbyPlayers: StateFlow<List<MatchPlayer>> = _lobbyPlayers.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    // Two-tier CancellationException unwrapping for profile stream
    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            val root = fe ?: error
            Log.w(TAG, "Profile stream error", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatState: StateFlow<UiState<List<GlobalChatMessage>>> = repository.observeGlobalChat(currentUserId)
        .map<List<GlobalChatMessage>, UiState<List<GlobalChatMessage>>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            val root = fe ?: error
            Log.w(TAG, "Global chat stream error", root)
            emit(UiState.Error(root.message ?: "Failed to connect to global chat"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val matchesState: StateFlow<UiState<List<MatchRoom>>> = repository.observePublicMatches(currentUserId)
        .map<List<MatchRoom>, UiState<List<MatchRoom>>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            val root = fe ?: error
            Log.w(TAG, "Matches stream error", root)
            emit(UiState.Error(root.message ?: "Failed to load global matches"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile()
            res.onSuccess { p ->
                val team = Team.fromId(p.preferredTeam)
                _selectedTeam.value = team
                if (p.preferredCharacterId.isNotBlank()) {
                    val c = CharacterRoster.byId(p.preferredCharacterId)
                    if (c.team == Team.HUMANS) _selectedHumanCharId.value = c.id else _selectedAlienCharId.value = c.id
                }
                if (p.preferredHumanWeaponId.isNotBlank()) _selectedHumanWeaponId.value = p.preferredHumanWeaponId
                if (p.preferredAlienWeaponId.isNotBlank()) _selectedAlienWeaponId.value = p.preferredAlienWeaponId
            }.onFailure { err ->
                Log.w(TAG, "ensureUserProfile failed: ${err.message}")
            }
        }
    }

    val currentCharacter: CharacterSpec
        get() = if (_selectedTeam.value == Team.HUMANS) {
            CharacterRoster.byId(_selectedHumanCharId.value)
        } else {
            CharacterRoster.byId(_selectedAlienCharId.value)
        }

    val currentWeapon: WeaponSpec
        get() = if (_selectedTeam.value == Team.HUMANS) {
            WeaponRoster.byId(_selectedHumanWeaponId.value)
        } else {
            WeaponRoster.byId(_selectedAlienWeaponId.value)
        }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectTeam(team: Team) {
        _selectedTeam.value = team
        saveLoadoutAsync()
    }

    fun selectCharacter(character: CharacterSpec) {
        _selectedTeam.value = character.team
        if (character.team == Team.HUMANS) {
            _selectedHumanCharId.value = character.id
        } else {
            _selectedAlienCharId.value = character.id
        }
        saveLoadoutAsync()
    }

    fun selectWeapon(weapon: WeaponSpec) {
        if (weapon.team == Team.HUMANS) {
            _selectedHumanWeaponId.value = weapon.id
        } else {
            _selectedAlienWeaponId.value = weapon.id
        }
        _toastMessage.value = "Equipped ${weapon.name} (${weapon.team.displayName})"
        saveLoadoutAsync()
    }

    private fun saveLoadoutAsync() {
        viewModelScope.launch {
            repository.updateLoadoutPreferences(
                team = _selectedTeam.value,
                characterId = currentCharacter.id,
                humanWeaponId = _selectedHumanWeaponId.value,
                alienWeaponId = _selectedAlienWeaponId.value
            )
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        viewModelScope.launch {
            settingsRepo.save(newSettings)
        }
    }

    fun sendGlobalMessage(text: String) {
        val profile = (profileState.value as? UiState.Success)?.data
        val sender = profile?.displayName ?: "Soldier"
        val level = profile?.level?.toInt() ?: 1
        viewModelScope.launch {
            val res = repository.sendGlobalMessage(text, sender, level, _selectedTeam.value)
            res.onFailure { err ->
                _toastMessage.value = err.message ?: "Could not send message"
            }
        }
    }

    fun changeDisplayName(newName: String, onComplete: (Boolean, String) -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data
        if (profile == null) {
            onComplete(false, "Profile still loading")
            return
        }
        viewModelScope.launch {
            val res = repository.updateDisplayName(newName, profile)
            res.onSuccess {
                onComplete(true, "Display name updated! Next change in 7 days.")
            }.onFailure { err ->
                onComplete(false, err.message ?: "Name change rejected")
            }
        }
    }

    fun startMatchmaking() {
        val profile = (profileState.value as? UiState.Success)?.data ?: UserProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = "Commander",
            level = 1L
        )
        _isBusy.value = true
        viewModelScope.launch {
            val res = repository.createOrJoinMatch(
                region = settings.value.region,
                profile = profile,
                team = _selectedTeam.value,
                characterId = currentCharacter.id,
                weaponId = currentWeapon.id
            )
            _isBusy.value = false
            res.onSuccess { matchId ->
                _activeMatchId.value = matchId
                _screen.value = AppScreen.LOBBY
                observeLobby(matchId)
            }.onFailure { err ->
                Log.w(TAG, "Matchmaking offline fallback: ${err.message}")
                _toastMessage.value = "Starting Outpost Helios match (local sync active)"
                _activeMatchId.value = null
                _screen.value = AppScreen.LOBBY
            }
        }
    }

    private fun observeLobby(matchId: String) {
        viewModelScope.launch {
            repository.observeMatchPlayers(matchId, currentUserId)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    Log.w(TAG, "Lobby player stream error", fe ?: error)
                }
                .collect { players ->
                    _lobbyPlayers.value = players
                }
        }
    }

    fun enterBattle() {
        val matchId = _activeMatchId.value
        if (matchId != null) {
            viewModelScope.launch {
                repository.updateMatchState(
                    matchId = matchId,
                    status = "active",
                    satelliteState = "none",
                    satelliteSite = ""
                )
            }
        }
        _screen.value = AppScreen.PLAYING
    }

    fun returnToMenu() {
        _screen.value = AppScreen.MENU
    }

    fun onSatelliteUpdate(state: String, siteCode: String, plantTimeMs: Long) {
        val matchId = _activeMatchId.value ?: return
        val status = when (state) {
            "detonated" -> "aliens_win"
            "destroyed" -> "humans_win"
            else -> "active"
        }
        val winner = when (state) {
            "detonated" -> "aliens"
            "destroyed" -> "humans"
            else -> ""
        }
        val reason = when (state) {
            "detonated" -> "Aliens INVADED!"
            "destroyed" -> "Humans Win!"
            else -> ""
        }
        viewModelScope.launch {
            repository.updateMatchState(matchId, status, state, siteCode, plantTimeMs, winner, reason)
        }
    }

    fun recordMatchOutcome(won: Boolean, kills: Int, xpEarned: Long) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val oldLevel = profile.level.toInt()
        viewModelScope.launch {
            val res = repository.recordMatchResult(won, kills, xpEarned, profile)
            res.onSuccess { newLevel ->
                val msg = if (newLevel > oldLevel) {
                    "LEVEL UP! Lv. $newLevel / ${ProgressionMath.MAX_LEVEL} (+$xpEarned XP)"
                } else {
                    "+$xpEarned XP earned • ${if (won) "Victory" else "Defeat"}"
                }
                _toastMessage.value = msg
            }
        }
    }

    private companion object {
        const val TAG = "HeliosVM"
    }
}
