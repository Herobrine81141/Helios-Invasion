package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.model.CharacterRoster
import com.example.game.model.CharacterSpec
import com.example.game.model.Team
import com.example.ui.theme.AlienRed
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.HumanBlue
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CharacterSelectDialog(
    initialTeam: Team,
    selectedHumanId: String,
    selectedAlienId: String,
    onSelectCharacter: (CharacterSpec) -> Unit,
    onDismiss: () -> Unit
) {
    var tabTeam by remember { mutableStateOf(initialTeam) }
    val accent = if (tabTeam == Team.HUMANS) HumanBlue else AlienRed
    val roster = remember(tabTeam) { CharacterRoster.forTeam(tabTeam) }
    val selectedId = if (tabTeam == Team.HUMANS) selectedHumanId else selectedAlienId

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .testTag("character_select_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "OPERATIVE ROSTER (5v5)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_characters_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextPrimary)
                    }
                }

                TabRow(
                    selectedTabIndex = if (tabTeam == Team.HUMANS) 0 else 1,
                    containerColor = Color.Transparent,
                    indicator = { positions ->
                        Box(
                            modifier = Modifier
                                .tabIndicatorOffset(positions[if (tabTeam == Team.HUMANS) 0 else 1])
                                .height(3.dp)
                                .background(accent)
                        )
                    }
                ) {
                    Tab(
                        selected = tabTeam == Team.HUMANS,
                        onClick = { tabTeam = Team.HUMANS },
                        text = {
                            Text(
                                "HUMANS FORCE (5)",
                                color = if (tabTeam == Team.HUMANS) HumanBlue else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("tab_humans_roster")
                    )
                    Tab(
                        selected = tabTeam == Team.ALIENS,
                        onClick = { tabTeam = Team.ALIENS },
                        text = {
                            Text(
                                "ALIEN INVADERS (5)",
                                color = if (tabTeam == Team.ALIENS) AlienRed else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("tab_aliens_roster")
                    )
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(roster, key = { it.id }) { spec ->
                        val isSelected = spec.id == selectedId
                        val avatarColor = Color(
                            spec.primaryColorRgb.first,
                            spec.primaryColorRgb.second,
                            spec.primaryColorRgb.third
                        )
                        val visorColor = Color(
                            spec.accentColorRgb.first,
                            spec.accentColorRgb.second,
                            spec.accentColorRgb.third
                        )
                        Surface(
                            color = if (isSelected) accent.copy(alpha = 0.14f) else SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) accent else BorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectCharacter(spec)
                                    onDismiss()
                                }
                                .testTag("character_card_${spec.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Stylized 3D palette emblem avatar
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .background(avatarColor, CircleShape)
                                            .border(2.5.dp, visorColor, CircleShape)
                                    ) {
                                        Text(
                                            text = spec.name.take(2).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (spec.id == "qolqas") Color.Black else Color.White
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = spec.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${spec.origin} • ${spec.gender} • Age ${spec.age}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent
                                            )
                                        }
                                        Text(
                                            text = spec.physique,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = accent)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = spec.backstory,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary.copy(alpha = 0.9f)
                                )
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = "Special Ability",
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "${spec.ability.title} (${spec.ability.durationSeconds.toInt()}s • CD ${spec.ability.cooldownSeconds.toInt()}s)",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = accent
                                            )
                                            Text(
                                                text = spec.abilitySummary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
