package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import com.example.data.HeliosRepository
import com.example.data.UserProfile
import com.example.data.signOutUser
import com.example.game.model.ProgressionMath
import com.example.ui.theme.AlienRed
import com.example.ui.theme.BorderBright
import com.example.ui.theme.HumanBlue
import com.example.ui.theme.MatchGreenBright
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileDialog(
    profile: UserProfile?,
    onChangeName: (String, (Boolean, String) -> Unit) -> Unit,
    onSignedOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val totalXp = profile?.xp ?: 0L
    val level = ProgressionMath.computeLevel(totalXp).coerceIn(1, ProgressionMath.MAX_LEVEL)
    val xpIntoLevel = ProgressionMath.xpIntoCurrentLevel(totalXp)
    val xpNeeded = ProgressionMath.xpRequiredForLevel(level)
    val fraction = ProgressionMath.progressFraction(totalXp)

    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val lastChangeMs = profile?.lastNameChangeAt?.toDate()?.time
    val remainingCooldownMs = if (lastChangeMs != null) {
        (HeliosRepository.NAME_CHANGE_COOLDOWN_MS - (System.currentTimeMillis() - lastChangeMs)).coerceAtLeast(0L)
    } else 0L
    val canChangeName = remainingCooldownMs == 0L
    val cooldownLabel = if (!canChangeName) {
        val d = remainingCooldownMs / (24L * 60L * 60L * 1000L)
        val h = (remainingCooldownMs % (24L * 60L * 60L * 1000L)) / (60L * 60L * 1000L)
        "Cooldown active: ${d}d ${h}h remaining"
    } else {
        "Available (1 change every 7 days)"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, BorderBright, RoundedCornerShape(16.dp))
                .testTag("profile_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("PLAYER PROFILE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextPrimary)
                    }
                }

                // Identity header
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .background(HumanBlue.copy(alpha = 0.25f), CircleShape)
                            .border(2.dp, HumanBlue, CircleShape)
                    ) {
                        Text(
                            text = (profile?.displayName ?: "C").take(1).uppercase(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = HumanBlue
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "Commander",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = profile?.email ?: "Signed in with Google",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                // Level 80 Progression Card
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.MilitaryTech, contentDescription = "Level", tint = SolarGold, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "LEVEL $level / ${ProgressionMath.MAX_LEVEL}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SolarGold
                                )
                            }
                            Text(
                                text = if (level >= ProgressionMath.MAX_LEVEL) "MAX LEVEL" else "$xpIntoLevel / $xpNeeded XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = SolarGold,
                            trackColor = Color(0xFF202A38),
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Text(
                            text = "Every level requires progressively more XP. Max cap is Level 80.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Stats row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("WINS", "${profile?.wins ?: 0}", MatchGreenBright, Modifier.weight(1f))
                    StatTile("LOSSES", "${profile?.losses ?: 0}", AlienRed, Modifier.weight(1f))
                    StatTile("ELIMS", "${profile?.eliminations ?: 0}", HumanBlue, Modifier.weight(1f))
                }

                // Display Name Change (7-day restriction)
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Name", tint = HumanBlue, modifier = Modifier.size(16.dp))
                            Text("Display Name", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Schedule, contentDescription = "Cooldown", tint = if (canChangeName) MatchGreenBright else SolarGold, modifier = Modifier.size(14.dp))
                            Text(cooldownLabel, style = MaterialTheme.typography.labelSmall, color = if (canChangeName) MatchGreenBright else SolarGold)
                        }
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { if (it.length <= 24) nameInput = it },
                            singleLine = true,
                            enabled = canChangeName,
                            label = { Text("3–24 characters") },
                            modifier = Modifier.fillMaxWidth().testTag("display_name_input")
                        )
                        Button(
                            onClick = {
                                onChangeName(nameInput) { ok, msg ->
                                    feedback = ok to msg
                                }
                            },
                            enabled = canChangeName && nameInput.trim().length in 3..24 && nameInput.trim() != profile?.displayName,
                            colors = ButtonDefaults.buttonColors(containerColor = HumanBlue),
                            modifier = Modifier.fillMaxWidth().testTag("save_display_name_button")
                        ) {
                            Text("Update Display Name")
                        }
                        feedback?.let { (ok, msg) ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ok) MatchGreenBright else AlienRed
                            )
                        }
                    }
                }

                // Sign Out button
                OutlinedButton(
                    onClick = {
                        signOutUser(credentialManager, scope) {
                            onDismiss()
                            onSignedOut()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = AlienRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = AlienRed)
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(color = SurfaceElevated, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
