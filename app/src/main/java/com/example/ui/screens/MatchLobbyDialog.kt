package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MatchPlayer
import com.example.game.model.CharacterRoster
import com.example.game.model.InvasionSite
import com.example.game.model.Team
import com.example.ui.theme.AlienRed
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.HumanBlue
import com.example.ui.theme.MatchGreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MatchLobbyScreen(
    matchId: String?,
    localDisplayName: String,
    selectedTeam: Team,
    selectedCharId: String,
    selectedWeaponName: String,
    remotePlayers: List<MatchPlayer>,
    onOpenHumanArsenal: () -> Unit,
    onOpenAlienArsenal: () -> Unit,
    onDeployBattle: () -> Unit,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Image(
            painter = painterResource(R.drawable.img_site_solar_array_1797623199183),
            contentDescription = "Outpost Helios Solar Array",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xBB070B11), Color(0xDD070B11), Color(0xF2070B11)))
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lobby_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("OUTPOST HELIOS • 5v5 LOBBY", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(
                        text = if (matchId != null) "Online Room: $matchId (${remotePlayers.size} synced)" else "Global 5v5 Combat Match",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // 5v5 Roster Preview
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SquadColumn(
                    title = "HUMANS FORCE",
                    color = HumanBlue,
                    members = CharacterRoster.humans.map { spec ->
                        val isYou = selectedTeam == Team.HUMANS && selectedCharId == spec.id
                        Triple(spec.name, spec.ability.shortLabel, if (isYou) "$localDisplayName (YOU)" else "Tactical AI / Open")
                    },
                    modifier = Modifier.weight(1f)
                )
                SquadColumn(
                    title = "ALIEN INVADERS",
                    color = AlienRed,
                    members = CharacterRoster.aliens.map { spec ->
                        val isYou = selectedTeam == Team.ALIENS && selectedCharId == spec.id
                        Triple(spec.name, spec.ability.shortLabel, if (isYou) "$localDisplayName (YOU)" else "Hive AI / Open")
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Invasion Sites Overview
            Surface(
                color = SurfaceGlass,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("INVASION SITES", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    InvasionSite.entries.forEach { site ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = site.code, tint = AlienRed, modifier = Modifier.size(16.dp))
                            Column {
                                Text(site.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                Text(site.objectiveTitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Dedicated Weapon Arsenal buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenHumanArsenal,
                    colors = ButtonDefaults.buttonColors(containerColor = HumanBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f).border(1.dp, HumanBlue, RoundedCornerShape(10.dp))
                ) {
                    Text("Human Weapons (57)", color = HumanBlue, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenAlienArsenal,
                    colors = ButtonDefaults.buttonColors(containerColor = AlienRed.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f).border(1.dp, AlienRed, RoundedCornerShape(10.dp))
                ) {
                    Text("Alien Weapons (57)", color = AlienRed, style = MaterialTheme.typography.labelMedium)
                }
            }

            Text(
                text = "Equipped Loadout: $selectedWeaponName (${selectedTeam.displayName})",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onDeployBattle,
                colors = ButtonDefaults.buttonColors(containerColor = MatchGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("deploy_battle_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Deploy", tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(
                    "DEPLOY TO OUTPOST HELIOS",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun SquadColumn(
    title: String,
    color: Color,
    members: List<Triple<String, String, String>>,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceGlass,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
            members.forEach { (charName, ability, player) ->
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(charName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text(ability, style = MaterialTheme.typography.labelSmall, color = color)
                        }
                        Text(player, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
