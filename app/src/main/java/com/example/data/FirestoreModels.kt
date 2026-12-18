package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Commander",
    val email: String? = null,
    val photoUrl: String? = null,
    val level: Long = 1L,
    val xp: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val eliminations: Long = 0L,
    val preferredTeam: String = "humans",
    val preferredCharacterId: String = "vanel",
    val preferredHumanWeaponId: String = "h_m4a4",
    val preferredAlienWeaponId: String = "a_aegis_4",
    val lastNameChangeAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Commander",
    val level: Long = 1L,
    val preferredTeam: String = "humans",
    val wins: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalChatMessage(
    @DocumentId val id: String = "",
    val scope: String = "global",
    val userId: String = "",
    val senderName: String = "Player",
    val senderLevel: Long = 1L,
    val team: String = "humans",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val publicMatch: Boolean = true,
    val mapName: String = "Outpost Helios",
    val status: String = "waiting",
    val satelliteState: String = "none",
    val satelliteSite: String = "",
    val satellitePlantTimeMs: Long = 0L,
    val winnerTeam: String = "",
    val winReason: String = "",
    val region: String = "Auto",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchPlayer(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val matchVisibility: String = "public",
    val userId: String = "",
    val displayName: String = "Player",
    val level: Long = 1L,
    val team: String = "humans",
    val characterId: String = "vanel",
    val weaponId: String = "h_m4a4",
    val hp: Long = 100L,
    val maxHp: Long = 100L,
    val alive: Boolean = true,
    val posX: Double = 0.0,
    val posY: Double = 0.0,
    val posZ: Double = 0.0,
    val yaw: Double = 0.0,
    val pitch: Double = 0.0,
    val abilityActive: Boolean = false,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val botControlled: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
