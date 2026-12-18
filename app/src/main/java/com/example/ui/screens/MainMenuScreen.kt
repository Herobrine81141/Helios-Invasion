package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GlobalChatMessage
import com.example.data.UserProfile
import com.example.game.model.CharacterSpec
import com.example.game.model.ProgressionMath
import com.example.game.model.Team
import com.example.game.model.WeaponSpec
import com.example.ui.UiState
import com.example.ui.theme.AlienRed
import com.example.ui.theme.BorderBright
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.HumanBlue
import com.example.ui.theme.MatchGreen
import com.example.ui.theme.MatchGreenBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    profile: UserProfile?,
    chatState: UiState<List<GlobalChatMessage>>,
    selectedTeam: Team,
    selectedCharacter: CharacterSpec,
    humanWeapon: WeaponSpec,
    alienWeapon: WeaponSpec,
    isBusy: Boolean,
    region: String,
    onSelectTeam: (Team) -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenHumanArsenal: () -> Unit,
    onOpenAlienArsenal: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onSendChat: (String) -> Unit,
    onStartMatch: () -> Unit
) {
    val totalXp = profile?.xp ?: 0L
    val level = ProgressionMath.computeLevel(totalXp).coerceIn(1, ProgressionMath.MAX_LEVEL)
    val xpFrac = ProgressionMath.progressFraction(totalXp)
    val teamAccent = if (selectedTeam == Team.HUMANS) HumanBlue else AlienRed

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // Cinematic Outpost Helios background art
        Image(
            painter = painterResource(id = R.drawable.img_outpost_helios_bg_1797623197563),
            contentDescription = "Outpost Helios desert research station",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xB8070B11),
                            Color(0x88070B11),
                            Color(0xE8070B11)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // === TOP BAR: Profile Badge + Region + Settings Icon ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = SurfaceGlass,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, BorderBright, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenProfile)
                        .testTag("profile_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .background(teamAccent.copy(alpha = 0.25f), CircleShape)
                                .border(1.5.dp, teamAccent, CircleShape)
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = "Profile", tint = teamAccent, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = profile?.displayName ?: "Commander",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = SolarGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(Icons.Filled.MilitaryTech, contentDescription = "Level", tint = SolarGold, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = "LV.$level",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = SolarGold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { xpFrac },
                                color = SolarGold,
                                trackColor = Color(0xFF1F2A3A),
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                Surface(
                    color = SurfaceGlass,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, BorderBright, RoundedCornerShape(12.dp))
                        .testTag("settings_icon_button")
                ) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // === MIDDLE: Title, Split Factions, Operative Selector & Weapon Arsenal Buttons ===
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Public, contentDescription = "Global", tint = HumanBlue, modifier = Modifier.size(14.dp))
                        Text(
                            text = "OUTPOST HELIOS • 5V5 ONLINE • $region",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "HELIOS INVASION",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                        color = TextPrimary
                    )
                }

                // Faction Split Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FactionCard(
                        title = "ARMED HUMANS",
                        subtitle = "BLUE • ${humanWeapon.name}",
                        imageRes = R.drawable.img_team_humans_1797623198218,
                        accent = HumanBlue,
                        selected = selectedTeam == Team.HUMANS,
                        onSelect = { onSelectTeam(Team.HUMANS) },
                        weaponButtonLabel = "Human Weapons (57)",
                        onWeaponClick = onOpenHumanArsenal,
                        testTag = "human_team_card",
                        weaponButtonTag = "human_weapons_button",
                        modifier = Modifier.weight(1f)
                    )
                    FactionCard(
                        title = "ALIEN INVADERS",
                        subtitle = "RED • ${alienWeapon.name}",
                        imageRes = R.drawable.img_team_aliens_1797623198933,
                        accent = AlienRed,
                        selected = selectedTeam == Team.ALIENS,
                        onSelect = { onSelectTeam(Team.ALIENS) },
                        weaponButtonLabel = "Alien Weapons (57)",
                        onWeaponClick = onOpenAlienArsenal,
                        testTag = "alien_team_card",
                        weaponButtonTag = "alien_weapons_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Selected Operative Card
                Surface(
                    color = SurfaceGlass,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, teamAccent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenCharacters)
                        .testTag("select_character_button")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .background(
                                    Color(
                                        selectedCharacter.primaryColorRgb.first,
                                        selectedCharacter.primaryColorRgb.second,
                                        selectedCharacter.primaryColorRgb.third
                                    ),
                                    CircleShape
                                )
                                .border(2.dp, teamAccent, CircleShape)
                        ) {
                            Text(
                                text = selectedCharacter.name.take(2).uppercase(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selectedCharacter.id == "qolqas") Color.Black else Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedCharacter.name} • ${selectedTeam.displayName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Bolt, contentDescription = "Ability", tint = teamAccent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${selectedCharacter.ability.title} • Tap to change operative (10)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = teamAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "CHANGE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = teamAccent
                        )
                    }
                }
            }

            // === BOTTOM-LEFT: GLOBAL CHAT BOX DIRECTLY ABOVE GREEN "Start the match" BUTTON ===
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                GlobalChatBox(
                    chatState = chatState,
                    onSend = onSendChat
                )

                // EXACT green "Start the match" button positioned in bottom-left corner
                Button(
                    onClick = onStartMatch,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MatchGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .widthIn(min = 210.dp)
                        .border(1.5.dp, MatchGreenBright, RoundedCornerShape(10.dp))
                        .testTag("start_the_match_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Start",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Start the match",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun FactionCard(
    title: String,
    subtitle: String,
    imageRes: Int,
    accent: Color,
    selected: Boolean,
    onSelect: () -> Unit,
    weaponButtonLabel: String,
    onWeaponClick: () -> Unit,
    testTag: String,
    weaponButtonTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceGlass,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else BorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onSelect)
            .testTag(testTag)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC070B11)))
                        )
                )
                if (selected) {
                    Surface(
                        color = accent,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Separate dedicated weapon selection button per team!
            Surface(
                color = accent.copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClick = onWeaponClick)
                    .testTag(weaponButtonTag)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(
                        text = weaponButtonLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalChatBox(
    chatState: UiState<List<GlobalChatMessage>>,
    onSend: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = (chatState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Surface(
        color = SurfaceGlass,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderBright, RoundedCornerShape(12.dp))
            .testTag("global_chat_box")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Icon(Icons.Filled.Public, contentDescription = "Global Chat", tint = MatchGreenBright, modifier = Modifier.size(14.dp))
                Text(
                    text = "GLOBAL CHAT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MatchGreenBright
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(Color(0x66070B11), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = when (chatState) {
                                is UiState.Loading -> "Connecting to global channel..."
                                is UiState.Error -> "Chat offline (${chatState.message})"
                                else -> "No messages yet. Say hello to players worldwide!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    items(messages, key = { it.id.ifBlank { "${it.userId}_${it.text.hashCode()}" } }) { msg ->
                        val teamColor = if (msg.team == Team.ALIENS.id) AlienRed else HumanBlue
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "[${msg.senderLevel}] ${msg.senderName}: ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = teamColor
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 240) draft = it },
                    placeholder = { Text("Message worldwide players...", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MatchGreenBright,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("global_chat_input")
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSend(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier.testTag("global_chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MatchGreenBright)
                }
            }
        }
    }
}
