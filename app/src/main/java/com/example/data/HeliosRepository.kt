package com.example.data

import android.content.Context
import com.example.R
import com.example.game.model.ProgressionMath
import com.example.game.model.Team
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class HeliosRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val NAME_CHANGE_COOLDOWN_MS = 7L * 24L * 60L * 60L * 1000L
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val toLog = fe ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val user = auth.currentUser
            val rawName = (user?.displayName ?: "Soldier_${uid.take(5)}")
                .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
                .trim()
                .ifBlank { "Soldier_${uid.take(5)}" }
                .take(24)
                .let { if (it.length < 3) "${it}_01" else it }

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to rawName,
                "level" to 1L,
                "xp" to 0L,
                "wins" to 0L,
                "losses" to 0L,
                "eliminations" to 0L,
                "preferredTeam" to Team.HUMANS.id,
                "preferredCharacterId" to "vanel",
                "preferredHumanWeaponId" to "h_m4a4",
                "preferredAlienWeaponId" to "a_aegis_4",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user?.email?.takeIf { it.isNotBlank() && it.length <= 200 }?.let { payload["email"] = it }
            user?.photoUrl?.toString()?.takeIf { it.isNotBlank() && it.length <= 500 }?.let { payload["photoUrl"] = it }

            docRef.set(payload).await()

            // Mirror non-PII public profile
            db.collection("public_profiles").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to rawName,
                    "level" to 1L,
                    "preferredTeam" to Team.HUMANS.id,
                    "wins" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = rawName,
                    email = user?.email,
                    photoUrl = user?.photoUrl?.toString()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newNameRaw: String, currentProfile: UserProfile): Result<Unit> {
        val cleaned = newNameRaw.trim()
        if (cleaned.length !in 3..24) {
            return Result.failure(IllegalArgumentException("Display name must be 3 to 24 characters."))
        }
        val lastMs = currentProfile.lastNameChangeAt?.toDate()?.time
        if (lastMs != null) {
            val remainingMs = NAME_CHANGE_COOLDOWN_MS - (System.currentTimeMillis() - lastMs)
            if (remainingMs > 0L) {
                val days = remainingMs / (24L * 60L * 60L * 1000L)
                val hours = (remainingMs % (24L * 60L * 60L * 1000L)) / (60L * 60L * 1000L)
                return Result.failure(
                    IllegalStateException("Name change available in ${days}d ${hours}h (once every 7 days).")
                )
            }
        }
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleaned,
                    "lastNameChangeAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Mirror public card
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "displayName" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLoadoutPreferences(
        team: Team,
        characterId: String,
        humanWeaponId: String,
        alienWeaponId: String
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredTeam" to team.id,
                    "preferredCharacterId" to characterId.take(64),
                    "preferredHumanWeaponId" to humanWeaponId.take(64),
                    "preferredAlienWeaponId" to alienWeaponId.take(64),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "preferredTeam" to team.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        won: Boolean,
        eliminationsDelta: Int,
        xpEarned: Long,
        currentProfile: UserProfile
    ): Result<Int> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val maxCapXp = ProgressionMath.cumulativeXpForLevel(ProgressionMath.MAX_LEVEL)
            val newXp = (currentProfile.xp + xpEarned.coerceAtLeast(0L)).coerceAtMost(maxCapXp)
            val newLevel = ProgressionMath.computeLevel(newXp).coerceIn(1, ProgressionMath.MAX_LEVEL)
            val newWins = currentProfile.wins + if (won) 1L else 0L
            val newLosses = currentProfile.losses + if (won) 0L else 1L
            val newElims = currentProfile.eliminations + eliminationsDelta.coerceAtLeast(0)

            db.collection("users").document(uid).update(
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel.toLong(),
                    "wins" to newWins,
                    "losses" to newLosses,
                    "eliminations" to newElims,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "level" to newLevel.toLong(),
                    "wins" to newWins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Worldwide Global Chat ---

    fun observeGlobalChat(userId: String): Flow<List<GlobalChatMessage>> = flow {
        val path = "global_chat"
        emitAll(
            db.collection(path)
                .whereEqualTo("scope", "global")
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GlobalChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val toLog = fe ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendGlobalMessage(
        text: String,
        senderName: String,
        senderLevel: Int,
        team: Team
    ): Result<Unit> {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > 240) {
            return Result.failure(IllegalArgumentException("Message must be between 1 and 240 characters."))
        }
        val path = "global_chat"
        return try {
            val uid = requireUserId()
            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection(path).document(msgId).set(
                mapOf(
                    "scope" to "global",
                    "userId" to uid,
                    "senderName" to senderName.take(32).ifBlank { "Player" },
                    "senderLevel" to senderLevel.coerceIn(1, ProgressionMath.MAX_LEVEL).toLong(),
                    "team" to team.id,
                    "text" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Online 5v5 Match Rooms ---

    fun observePublicMatches(userId: String): Flow<List<MatchRoom>> = flow {
        val path = "matches"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicMatch", true)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "waiting" || it.status == "active" }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val toLog = fe ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchRoom(matchId: String, userId: String): Flow<MatchRoom?> = flow {
        val path = "matches/$matchId"
        emitAll(
            db.collection("matches").document(matchId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val toLog = fe ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchPlayers(matchId: String, userId: String): Flow<List<MatchPlayer>> = flow {
        val path = "matches/$matchId/players"
        emitAll(
            db.collection("matches").document(matchId).collection("players")
                .whereEqualTo("matchVisibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    val toLog = fe ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrJoinMatch(
        region: String,
        profile: UserProfile,
        team: Team,
        characterId: String,
        weaponId: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            // Look for an open waiting public room first
            val openSnap = db.collection("matches")
                .whereEqualTo("publicMatch", true)
                .limit(10)
                .get()
                .await()
            val waitingRoom = openSnap.toObjects(MatchRoom::class.java)
                .firstOrNull { it.status == "waiting" && it.memberUids.size < 10 }

            val matchId = if (waitingRoom != null && waitingRoom.id.isNotBlank()) {
                val updatedMembers = (waitingRoom.memberUids + uid).distinct().take(10)
                if (updatedMembers != waitingRoom.memberUids) {
                    db.collection("matches").document(waitingRoom.id).update(
                        mapOf(
                            "memberUids" to updatedMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                waitingRoom.id
            } else {
                val newId = "helios_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                db.collection("matches").document(newId).set(
                    mapOf(
                        "hostId" to uid,
                        "publicMatch" to true,
                        "mapName" to "Outpost Helios",
                        "status" to "waiting",
                        "satelliteState" to "none",
                        "satelliteSite" to "",
                        "satellitePlantTimeMs" to 0L,
                        "winnerTeam" to "",
                        "winReason" to "",
                        "region" to region.take(32),
                        "memberUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                newId
            }

            syncMatchPlayer(
                matchId = matchId,
                displayName = profile.displayName,
                level = profile.level.toInt(),
                team = team,
                characterId = characterId,
                weaponId = weaponId,
                hp = 100,
                maxHp = 100,
                alive = true,
                posX = if (team == Team.HUMANS) 0f else 0f,
                posY = 0f,
                posZ = if (team == Team.HUMANS) -40f else 40f,
                yaw = if (team == Team.HUMANS) 0f else 180f,
                pitch = 0f,
                abilityActive = false,
                kills = 0,
                deaths = 0
            )
            Result.success(matchId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matches")
            Result.failure(e)
        }
    }

    suspend fun syncMatchPlayer(
        matchId: String,
        displayName: String,
        level: Int,
        team: Team,
        characterId: String,
        weaponId: String,
        hp: Int,
        maxHp: Int,
        alive: Boolean,
        posX: Float,
        posY: Float,
        posZ: Float,
        yaw: Float,
        pitch: Float,
        abilityActive: Boolean,
        kills: Int,
        deaths: Int
    ): Result<Unit> {
        var path = "matches/$matchId/players"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("matches").document(matchId).collection("players").document(uid)
            path = docRef.path
            val payload = mapOf(
                "matchId" to matchId,
                "matchVisibility" to "public",
                "userId" to uid,
                "displayName" to displayName.take(32).ifBlank { "Player" },
                "level" to level.coerceIn(1, ProgressionMath.MAX_LEVEL).toLong(),
                "team" to team.id,
                "characterId" to characterId.take(64),
                "weaponId" to weaponId.take(64),
                "hp" to hp.coerceIn(0, 2000).toLong(),
                "maxHp" to maxHp.coerceIn(1, 2000).toLong(),
                "alive" to alive,
                "posX" to posX.toDouble(),
                "posY" to posY.toDouble(),
                "posZ" to posZ.toDouble(),
                "yaw" to yaw.toDouble(),
                "pitch" to pitch.toDouble(),
                "abilityActive" to abilityActive,
                "kills" to kills.coerceIn(0, 1000).toLong(),
                "deaths" to deaths.coerceIn(0, 1000).toLong(),
                "botControlled" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchState(
        matchId: String,
        status: String,
        satelliteState: String,
        satelliteSite: String,
        satellitePlantTimeMs: Long = 0L,
        winnerTeam: String = "",
        winReason: String = ""
    ): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId).update(
                mapOf(
                    "status" to status,
                    "satelliteState" to satelliteState,
                    "satelliteSite" to satelliteSite,
                    "satellitePlantTimeMs" to satellitePlantTimeMs,
                    "winnerTeam" to winnerTeam,
                    "winReason" to winReason.take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
