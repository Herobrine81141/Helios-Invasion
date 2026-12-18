package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.HeliosRepository
import com.example.data.SettingsRepository
import com.example.game.model.CharacterRoster
import com.example.game.model.Team
import com.example.game.model.WeaponRoster
import com.example.ui.AppScreen
import com.example.ui.HeliosViewModel
import com.example.ui.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CharacterSelectDialog
import com.example.ui.screens.FpsGameScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MatchLobbyScreen
import com.example.ui.screens.ProfileDialog
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.WeaponArsenalDialog
import com.example.ui.theme.HeliosTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HeliosTheme {
                HeliosAppRoot()
            }
        }
    }
}

@Composable
private fun HeliosAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedHeliosApp(
                currentUserId = user.uid,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedHeliosApp(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val viewModel: HeliosViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HeliosViewModel(
                    repository = HeliosRepository(db),
                    settingsRepo = SettingsRepository(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val screen by viewModel.screen.collectAsState()
    val profileState by viewModel.profileState.collectAsState()
    val chatState by viewModel.chatState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val selectedTeam by viewModel.selectedTeam.collectAsState()
    val humanCharId by viewModel.selectedHumanCharId.collectAsState()
    val alienCharId by viewModel.selectedAlienCharId.collectAsState()
    val humanWeaponId by viewModel.selectedHumanWeaponId.collectAsState()
    val alienWeaponId by viewModel.selectedAlienWeaponId.collectAsState()
    val activeMatchId by viewModel.activeMatchId.collectAsState()
    val lobbyPlayers by viewModel.lobbyPlayers.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    val profile = (profileState as? UiState.Success)?.data
    val selectedChar = remember(selectedTeam, humanCharId, alienCharId) {
        if (selectedTeam == Team.HUMANS) {
            CharacterRoster.byId(humanCharId)
        } else {
            CharacterRoster.byId(alienCharId)
        }
    }
    val humanWeapon = WeaponRoster.byId(humanWeaponId)
    val alienWeapon = WeaponRoster.byId(alienWeaponId)
    val currentWeapon = if (selectedTeam == Team.HUMANS) humanWeapon else alienWeapon

    var showSettings by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }
    var showCharacters by remember { mutableStateOf(false) }
    var arsenalTeam by remember { mutableStateOf<Team?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (screen) {
            AppScreen.MENU -> {
                MainMenuScreen(
                    profile = profile,
                    chatState = chatState,
                    selectedTeam = selectedTeam,
                    selectedCharacter = selectedChar,
                    humanWeapon = humanWeapon,
                    alienWeapon = alienWeapon,
                    isBusy = isBusy,
                    region = settings.region,
                    onSelectTeam = { viewModel.selectTeam(it) },
                    onOpenCharacters = { showCharacters = true },
                    onOpenHumanArsenal = { arsenalTeam = Team.HUMANS },
                    onOpenAlienArsenal = { arsenalTeam = Team.ALIENS },
                    onOpenSettings = { showSettings = true },
                    onOpenProfile = { showProfile = true },
                    onSendChat = { viewModel.sendGlobalMessage(it) },
                    onStartMatch = { viewModel.startMatchmaking() }
                )
            }
            AppScreen.LOBBY -> {
                MatchLobbyScreen(
                    matchId = activeMatchId,
                    localDisplayName = profile?.displayName ?: "Commander",
                    selectedTeam = selectedTeam,
                    selectedCharId = selectedChar.id,
                    selectedWeaponName = currentWeapon.name,
                    remotePlayers = lobbyPlayers,
                    onOpenHumanArsenal = { arsenalTeam = Team.HUMANS },
                    onOpenAlienArsenal = { arsenalTeam = Team.ALIENS },
                    onDeployBattle = { viewModel.enterBattle() },
                    onBack = { viewModel.returnToMenu() }
                )
            }
            AppScreen.PLAYING -> {
                FpsGameScreen(
                    localDisplayName = profile?.displayName ?: "Commander",
                    team = selectedTeam,
                    characterId = selectedChar.id,
                    initialWeaponId = currentWeapon.id,
                    settings = settings,
                    onWeaponChanged = { viewModel.selectWeapon(it) },
                    onOpenSettings = { showSettings = true },
                    onSatelliteChanged = { state, site, plantTime ->
                        viewModel.onSatelliteUpdate(state, site, plantTime)
                    },
                    onMatchFinished = { won, kills, xp ->
                        viewModel.recordMatchOutcome(won, kills, xp)
                    },
                    onExitMatch = { viewModel.returnToMenu() }
                )
            }
        }

        // Dialog Overlays
        if (showSettings) {
            SettingsDialog(
                initialSettings = settings,
                onSave = { viewModel.updateSettings(it) },
                onDismiss = { showSettings = false }
            )
        }
        if (showProfile) {
            ProfileDialog(
                profile = profile,
                onChangeName = { name, cb -> viewModel.changeDisplayName(name, cb) },
                onSignedOut = onSignedOut,
                onDismiss = { showProfile = false }
            )
        }
        if (showCharacters) {
            CharacterSelectDialog(
                initialTeam = selectedTeam,
                selectedHumanId = humanCharId,
                selectedAlienId = alienCharId,
                onSelectCharacter = { viewModel.selectCharacter(it) },
                onDismiss = { showCharacters = false }
            )
        }
        arsenalTeam?.let { t ->
            WeaponArsenalDialog(
                team = t,
                selectedWeaponId = if (t == Team.HUMANS) humanWeaponId else alienWeaponId,
                onSelectWeapon = { viewModel.selectWeapon(it) },
                onDismiss = { arsenalTeam = null }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
        )
    }
}
