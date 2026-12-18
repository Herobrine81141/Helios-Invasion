package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.model.Team
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponRoster
import com.example.game.model.WeaponSpec
import com.example.ui.theme.AlienRed
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.HumanBlue
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WeaponArsenalDialog(
    team: Team,
    selectedWeaponId: String,
    onSelectWeapon: (WeaponSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (team == Team.HUMANS) HumanBlue else AlienRed
    val weapons = remember(team) { WeaponRoster.forTeam(team) }
    var selectedCategory by remember { mutableStateOf<WeaponCategory?>(null) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(weapons, selectedCategory, query) {
        weapons.filter { w ->
            val catOk = selectedCategory == null || w.category == selectedCategory
            val qOk = query.isBlank() ||
                w.name.contains(query, ignoreCase = true) ||
                w.counterpartName.contains(query, ignoreCase = true) ||
                w.category.label.contains(query, ignoreCase = true)
            catOk && qOk
        }
    }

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
                .testTag("weapon_arsenal_dialog_${team.id}")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (team == Team.HUMANS) {
                                "ARMED HUMANS FORCE ARSENAL"
                            } else {
                                "ALIEN INVADERS TECH ARSENAL"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${weapons.size} Weapons • ${if (team == Team.ALIENS) "Alien bio-tech models & levitating core reloads" else "Standard military firearms & blades"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_arsenal_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Arsenal", tint = TextPrimary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search ${weapons.size} weapons...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = accent) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weapon_search_input")
                )

                Spacer(Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${weapons.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.25f),
                                selectedLabelColor = accent
                            )
                        )
                    }
                    items(WeaponCategory.entries) { cat ->
                        val count = weapons.count { it.category == cat }
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text("${if (team == Team.ALIENS) cat.alienLabel else cat.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.25f),
                                selectedLabelColor = accent
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { weapon ->
                        val isSelected = weapon.id == selectedWeaponId
                        WeaponRowCard(
                            weapon = weapon,
                            accent = accent,
                            isSelected = isSelected,
                            onClick = {
                                onSelectWeapon(weapon)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponRowCard(
    weapon: WeaponSpec,
    accent: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) accent.copy(alpha = 0.16f) else SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accent else BorderSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .testTag("weapon_card_${weapon.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "#${weapon.index}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Text(
                            text = weapon.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (weapon.team == Team.ALIENS) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Alien Tech",
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "${if (weapon.team == Team.ALIENS) weapon.category.alienLabel else weapon.category.label} • Counterpart: ${weapon.counterpartName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Equipped",
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = "EQUIP",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatBar("DMG", "${weapon.damage * weapon.pellets}", (weapon.damage * weapon.pellets / 140f).coerceIn(0f, 1f), accent, Modifier.weight(1f))
                MiniStatBar("RPM", "${weapon.fireRateRpm}", (weapon.fireRateRpm / 900f).coerceIn(0f, 1f), accent, Modifier.weight(1f))
                MiniStatBar("MAG", "${weapon.magazineSize}", (weapon.magazineSize / 150f).coerceIn(0f, 1f), accent, Modifier.weight(1f))
                MiniStatBar("RNG", "${weapon.rangeMeters.toInt()}m", (weapon.rangeMeters / 160f).coerceIn(0f, 1f), accent, Modifier.weight(1f))
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Reload: ${weapon.reloadStyleDescription}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun MiniStatBar(
    label: String,
    value: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = Color(0xFF1F2A3A),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        )
    }
}
