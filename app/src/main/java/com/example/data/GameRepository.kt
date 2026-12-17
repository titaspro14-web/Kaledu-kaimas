package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class VillageRoomException(val code: String, message: String) : Exception(message)

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val ROOM_CODE_REGEX = Regex("^[A-Z2-9]{6}$")
        private val VALID_THEMES = setOf("classic", "icy", "golden")
        private val VALID_EMOTE_KINDS = setOf("none", "wave", "jump", "chat")

        fun sanitizeName(raw: String, fallback: String = "Keliautojas"): String {
            val cleaned = raw.trim().replace(Regex("\\s+"), " ")
            return if (cleaned.isEmpty()) fallback else cleaned.take(24)
        }

        fun sanitizeRoomName(raw: String, fallback: String = "Žiemos pasaka"): String {
            val cleaned = raw.trim().replace(Regex("\\s+"), " ")
            return if (cleaned.isEmpty()) fallback else cleaned.take(32)
        }

        fun normalizeRoomCode(raw: String): String =
            raw.trim().uppercase().filter { it in 'A'..'Z' || it in '2'..'9' }.take(6)

        fun generateRoomCode(): String = buildString(6) {
            repeat(6) { append(CODE_ALPHABET[Random.nextInt(CODE_ALPHABET.length)]) }
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        if (userId.isBlank()) return flowOf(null)
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun ensureUserProfile(userId: String, initialDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = sanitizeName(initialDisplayName)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "stars" to 120L,
                    "treeLevel" to 3L,
                    "treeTheme" to "classic",
                    "decorationsPlaced" to 3L,
                    "giftsCollected" to 0L,
                    "bestSnowballScore" to 0L,
                    "bakeryOrdersDone" to 0L,
                    "snowmanStage" to 1L,
                    "snowmanHat" to "top_hat",
                    "snowmanScarf" to "red",
                    "outfit" to AvatarOutfit().toFirestoreMap(),
                    "unlockedItems" to WardrobeCatalog.defaultUnlockedKeys.take(100),
                    "activeRoomCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(userId: String, newName: String, activeRoomCode: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safe = sanitizeName(newName)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to safe,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (ROOM_CODE_REGEX.matches(activeRoomCode)) {
                runCatching {
                    db.collection("villages").document(activeRoomCode)
                        .collection("players").document(uid)
                        .update(
                            mapOf(
                                "displayName" to safe,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWardrobe(
        userId: String,
        outfit: AvatarOutfit,
        unlockedItems: List<String>,
        stars: Long,
        activeRoomCode: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clampedStars = stars.coerceIn(0L, 1_000_000L)
            val boundedUnlocked = unlockedItems.distinct().take(100)
            db.collection("users").document(uid).update(
                mapOf(
                    "outfit" to outfit.toFirestoreMap(),
                    "unlockedItems" to boundedUnlocked,
                    "stars" to clampedStars,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (ROOM_CODE_REGEX.matches(activeRoomCode)) {
                runCatching {
                    db.collection("villages").document(activeRoomCode)
                        .collection("players").document(uid)
                        .update(
                            mapOf(
                                "outfit" to outfit.toFirestoreMap(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProgress(
        userId: String,
        starsDelta: Long = 0L,
        newTreeLevel: Long? = null,
        newTreeTheme: String? = null,
        decorationsDelta: Long = 0L,
        giftsDelta: Long = 0L,
        newBestSnowballScore: Long? = null,
        bakeryDelta: Long = 0L,
        newSnowmanStage: Long? = null,
        newSnowmanHat: String? = null,
        newSnowmanScarf: String? = null,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val curStars = snap.getLong("stars") ?: 0L
                val curDecor = snap.getLong("decorationsPlaced") ?: 0L
                val curGifts = snap.getLong("giftsCollected") ?: 0L
                val curBakery = snap.getLong("bakeryOrdersDone") ?: 0L
                val curBest = snap.getLong("bestSnowballScore") ?: 0L

                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (starsDelta != 0L) {
                    updates["stars"] = (curStars + starsDelta).coerceIn(0L, 1_000_000L)
                }
                if (newTreeLevel != null) {
                    updates["treeLevel"] = newTreeLevel.coerceIn(0L, 24L)
                }
                if (newTreeTheme != null && newTreeTheme in VALID_THEMES) {
                    updates["treeTheme"] = newTreeTheme
                }
                if (decorationsDelta != 0L) {
                    updates["decorationsPlaced"] = (curDecor + decorationsDelta).coerceIn(0L, 10_000L)
                }
                if (giftsDelta != 0L) {
                    updates["giftsCollected"] = (curGifts + giftsDelta).coerceIn(0L, 100_000L)
                }
                if (newBestSnowballScore != null) {
                    updates["bestSnowballScore"] = maxOf(curBest, newBestSnowballScore).coerceIn(0L, 10_000L)
                }
                if (bakeryDelta != 0L) {
                    updates["bakeryOrdersDone"] = (curBakery + bakeryDelta).coerceIn(0L, 100_000L)
                }
                if (newSnowmanStage != null) {
                    updates["snowmanStage"] = newSnowmanStage.coerceIn(0L, 4L)
                }
                if (newSnowmanHat != null && newSnowmanHat.isNotBlank()) {
                    updates["snowmanHat"] = newSnowmanHat.take(32)
                }
                if (newSnowmanScarf != null && newSnowmanScarf.isNotBlank()) {
                    updates["snowmanScarf"] = newSnowmanScarf.take(32)
                }
                tx.update(ref, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setActiveRoomCode(userId: String, roomCode: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val validCode = if (roomCode.isEmpty() || ROOM_CODE_REGEX.matches(roomCode)) roomCode else ""
            db.collection("users").document(uid).update(
                mapOf(
                    "activeRoomCode" to validCode,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    fun observeMyVillages(userId: String): Flow<List<VillageRoom>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return db.collection("villages")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(VillageRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "villages")
                }
                throw error
            }
    }

    fun observeVillageRoom(roomCode: String, userId: String): Flow<VillageRoom?> {
        if (!ROOM_CODE_REGEX.matches(roomCode) || userId.isBlank()) return flowOf(null)
        val path = "villages/$roomCode"
        return db.collection("villages").document(roomCode)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(VillageRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeRemotePlayers(
        roomCode: String,
        memberUids: List<String>,
        selfUid: String,
    ): Flow<List<PlayerPresence>> {
        if (!ROOM_CODE_REGEX.matches(roomCode) || selfUid.isBlank()) return flowOf(emptyList())
        val others = memberUids.filter { it.isNotBlank() && it != selfUid }.distinct().take(7)
        if (others.isEmpty()) return flowOf(emptyList())

        val flows = others.map { memberUid ->
            val path = "villages/$roomCode/players/$memberUid"
            db.collection("villages").document(roomCode)
                .collection("players").document(memberUid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlayerPresence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == selfUid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    emit(null)
                }
        }
        return combine(flows) { arr -> arr.filterNotNull() }
    }

    suspend fun createVillageRoom(
        profile: UserProfile,
        rawName: String,
        posX: Float,
        posZ: Float,
        yaw: Float,
    ): Result<VillageRoom> {
        var docPath = "villages"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId)
            val roomName = sanitizeRoomName(rawName)
            var chosenCode = ""
            repeat(5) {
                if (chosenCode.isEmpty()) {
                    val candidate = generateRoomCode()
                    val existing = db.collection("villages").document(candidate).get().await()
                    if (!existing.exists()) chosenCode = candidate
                }
            }
            if (chosenCode.isEmpty()) {
                return Result.failure(VillageRoomException("COLLISION", "Nepavyko sugeneruoti kaimo kodo."))
            }
            docPath = "villages/$chosenCode"
            val roomPayload = mapOf(
                "roomCode" to chosenCode,
                "name" to roomName,
                "hostId" to uid,
                "memberUids" to listOf(uid),
                "treeLevel" to profile.treeLevel.coerceIn(0L, 24L),
                "treeTheme" to (profile.treeTheme.takeIf { it in VALID_THEMES } ?: "classic"),
                "snowmanStage" to profile.snowmanStage.coerceIn(0L, 4L),
                "snowmanHat" to profile.snowmanHat.take(32).ifBlank { "top_hat" },
                "snowmanScarf" to profile.snowmanScarf.take(32).ifBlank { "red" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("villages").document(chosenCode).set(roomPayload).await()
            if (ROOM_CODE_REGEX.matches(profile.activeRoomCode) && profile.activeRoomCode != chosenCode) {
                deleteOwnPresence(profile.activeRoomCode, uid)
            }
            upsertPresence(chosenCode, profile, posX, posZ, yaw).getOrThrow()
            setActiveRoomCode(uid, chosenCode).getOrThrow()
            Result.success(
                VillageRoom(
                    id = chosenCode,
                    roomCode = chosenCode,
                    name = roomName,
                    hostId = uid,
                    memberUids = listOf(uid),
                    treeLevel = profile.treeLevel,
                    treeTheme = profile.treeTheme,
                    snowmanStage = profile.snowmanStage,
                    snowmanHat = profile.snowmanHat,
                    snowmanScarf = profile.snowmanScarf,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinVillageRoom(
        profile: UserProfile,
        rawCode: String,
        posX: Float,
        posZ: Float,
        yaw: Float,
    ): Result<VillageRoom> {
        val code = normalizeRoomCode(rawCode)
        if (!ROOM_CODE_REGEX.matches(code)) {
            return Result.failure(VillageRoomException("INVALID_CODE", "Neteisingas kaimo kodas."))
        }
        val path = "villages/$code"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId)
            val ref = db.collection("villages").document(code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(VillageRoomException("NOT_FOUND", "Kaimas nerastas."))
            }
            val room = snap.toObject(VillageRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(VillageRoomException("NOT_FOUND", "Kaimas nerastas."))

            if (uid !in room.memberUids) {
                if (room.memberUids.size >= 8) {
                    return Result.failure(VillageRoomException("FULL", "Kaimas pilnas."))
                }
                ref.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            if (ROOM_CODE_REGEX.matches(profile.activeRoomCode) && profile.activeRoomCode != code) {
                deleteOwnPresence(profile.activeRoomCode, uid)
            }
            upsertPresence(code, profile, posX, posZ, yaw).getOrThrow()
            setActiveRoomCode(uid, code).getOrThrow()
            val updatedMembers = if (uid in room.memberUids) room.memberUids else room.memberUids + uid
            Result.success(room.copy(memberUids = updatedMembers))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun switchToSolo(userId: String, currentRoomCode: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (ROOM_CODE_REGEX.matches(currentRoomCode)) {
                deleteOwnPresence(currentRoomCode, uid)
            }
            setActiveRoomCode(uid, "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun leaveVillageRoom(userId: String, room: VillageRoom): Result<Unit> {
        val code = room.roomCode
        val path = "villages/$code"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (ROOM_CODE_REGEX.matches(code)) {
                deleteOwnPresence(code, uid)
                if (room.hostId != uid && uid in room.memberUids) {
                    db.collection("villages").document(code).update(
                        mapOf(
                            "memberUids" to FieldValue.arrayRemove(uid),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            setActiveRoomCode(uid, "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVillageRoom(userId: String, roomCode: String): Result<Unit> {
        val path = "villages/$roomCode"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (ROOM_CODE_REGEX.matches(roomCode)) {
                deleteOwnPresence(roomCode, uid)
                db.collection("villages").document(roomCode).delete().await()
            }
            setActiveRoomCode(uid, "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertPresence(
        roomCode: String,
        profile: UserProfile,
        posX: Float,
        posZ: Float,
        yaw: Float,
    ): Result<Unit> {
        if (!ROOM_CODE_REGEX.matches(roomCode)) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "villages/$roomCode/players/$uid"
        return try {
            val ref = db.collection("villages").document(roomCode)
                .collection("players").document(uid)
            val snap = ref.get().await()
            val cx = posX.toDouble().coerceIn(-28.0, 28.0)
            val cz = posZ.toDouble().coerceIn(-28.0, 28.0)
            val cy = yaw.toDouble().coerceIn(-99.0, 99.0)
            if (snap.exists()) {
                val oldEmoteSeq = (snap.getLong("emoteSeq") ?: 0L).coerceIn(0L, 10_000_000L)
                val oldThrowSeq = (snap.getLong("throwSeq") ?: 0L).coerceIn(0L, 10_000_000L)
                ref.update(
                    mapOf(
                        "displayName" to sanitizeName(profile.displayName),
                        "posX" to cx,
                        "posZ" to cz,
                        "yaw" to cy,
                        "outfit" to profile.parsedOutfit().toFirestoreMap(),
                        "emoteText" to "",
                        "emoteKind" to "none",
                        "emoteSeq" to oldEmoteSeq,
                        "throwSeq" to oldThrowSeq,
                        "throwX" to cx,
                        "throwZ" to cz,
                        "throwYaw" to cy,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to sanitizeName(profile.displayName),
                        "posX" to cx,
                        "posZ" to cz,
                        "yaw" to cy,
                        "outfit" to profile.parsedOutfit().toFirestoreMap(),
                        "emoteText" to "",
                        "emoteKind" to "none",
                        "emoteSeq" to 0L,
                        "throwSeq" to 0L,
                        "throwX" to cx,
                        "throwZ" to cz,
                        "throwYaw" to cy,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnPresence(roomCode: String, userId: String) {
        if (!ROOM_CODE_REGEX.matches(roomCode) || userId.isBlank()) return
        try {
            db.collection("villages").document(roomCode)
                .collection("players").document(userId)
                .delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "villages/$roomCode/players/$userId")
        }
    }

    suspend fun updatePresencePosition(
        roomCode: String,
        posX: Float,
        posZ: Float,
        yaw: Float,
    ): Result<Unit> {
        if (!ROOM_CODE_REGEX.matches(roomCode)) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "villages/$roomCode/players/$uid"
        return try {
            val wrappedYaw = ((yaw.toDouble() % (Math.PI * 2.0)) + Math.PI * 2.0) % (Math.PI * 2.0)
            db.collection("villages").document(roomCode)
                .collection("players").document(uid)
                .update(
                    mapOf(
                        "posX" to posX.toDouble().coerceIn(-28.0, 28.0),
                        "posZ" to posZ.toDouble().coerceIn(-28.0, 28.0),
                        "yaw" to wrappedYaw,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun sendEmote(
        roomCode: String,
        text: String,
        kind: String,
        seq: Long,
    ): Result<Unit> {
        if (!ROOM_CODE_REGEX.matches(roomCode)) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "villages/$roomCode/players/$uid"
        return try {
            db.collection("villages").document(roomCode)
                .collection("players").document(uid)
                .update(
                    mapOf(
                        "emoteText" to text.take(40),
                        "emoteKind" to (kind.takeIf { it in VALID_EMOTE_KINDS } ?: "chat"),
                        "emoteSeq" to seq.coerceIn(0L, 10_000_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun sendSnowballThrow(
        roomCode: String,
        seq: Long,
        x: Float,
        z: Float,
        yaw: Float,
    ): Result<Unit> {
        if (!ROOM_CODE_REGEX.matches(roomCode)) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "villages/$roomCode/players/$uid"
        return try {
            val wrappedYaw = ((yaw.toDouble() % (Math.PI * 2.0)) + Math.PI * 2.0) % (Math.PI * 2.0)
            db.collection("villages").document(roomCode)
                .collection("players").document(uid)
                .update(
                    mapOf(
                        "throwSeq" to seq.coerceIn(0L, 10_000_000L),
                        "throwX" to x.toDouble().coerceIn(-28.0, 28.0),
                        "throwZ" to z.toDouble().coerceIn(-28.0, 28.0),
                        "throwYaw" to wrappedYaw,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateVillageDecor(
        roomCode: String,
        treeLevel: Long? = null,
        treeTheme: String? = null,
        snowmanStage: Long? = null,
        snowmanHat: String? = null,
        snowmanScarf: String? = null,
    ): Result<Unit> {
        if (!ROOM_CODE_REGEX.matches(roomCode)) return Result.success(Unit)
        val path = "villages/$roomCode"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (treeLevel != null) updates["treeLevel"] = treeLevel.coerceIn(0L, 24L)
            if (treeTheme != null && treeTheme in VALID_THEMES) updates["treeTheme"] = treeTheme
            if (snowmanStage != null) updates["snowmanStage"] = snowmanStage.coerceIn(0L, 4L)
            if (snowmanHat != null && snowmanHat.isNotBlank()) updates["snowmanHat"] = snowmanHat.take(32)
            if (snowmanScarf != null && snowmanScarf.isNotBlank()) updates["snowmanScarf"] = snowmanScarf.take(32)
            db.collection("villages").document(roomCode).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeIncomingGifts(roomCode: String, userId: String): Flow<List<VillageGift>> {
        if (!ROOM_CODE_REGEX.matches(roomCode) || userId.isBlank()) return flowOf(emptyList())
        val path = "villages/$roomCode/gifts"
        return db.collection("villages").document(roomCode)
            .collection("gifts")
            .whereEqualTo("recipientId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(VillageGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                }
                emit(emptyList())
            }
    }

    suspend fun sendGift(
        roomCode: String,
        senderName: String,
        recipientId: String,
        message: String,
        starsAmount: Long = 20L,
        boxColor: String = "red",
    ): Result<Unit> {
        if (!ROOM_CODE_REGEX.matches(roomCode) || recipientId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid room or recipient"))
        }
        val path = "villages/$roomCode/gifts"
        return try {
            val uid = requireUserId()
            require(uid != recipientId) { "Cannot gift yourself" }
            val ref = db.collection("villages").document(roomCode)
                .collection("gifts").document()
            ref.set(
                mapOf(
                    "roomCode" to roomCode,
                    "senderId" to uid,
                    "senderName" to sanitizeName(senderName),
                    "recipientId" to recipientId,
                    "message" to message.trim().ifBlank { "Linksmų Kalėdų!" }.take(60),
                    "starsAmount" to starsAmount.coerceIn(5L, 50L),
                    "boxColor" to boxColor.take(20).ifBlank { "red" },
                    "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun claimGift(userId: String, gift: VillageGift): Result<Long> {
        if (!ROOM_CODE_REGEX.matches(gift.roomCode) || gift.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid gift"))
        }
        val path = "villages/${gift.roomCode}/gifts/${gift.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("villages").document(gift.roomCode)
                .collection("gifts").document(gift.id)
                .delete().await()
            val reward = gift.starsAmount.coerceIn(5L, 50L)
            updateUserProgress(userId = uid, starsDelta = reward, giftsDelta = 1L).getOrThrow()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
