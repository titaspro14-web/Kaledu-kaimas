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
    val displayName: String = "Keliautojas",
    val stars: Long = 120L,
    val treeLevel: Long = 3L,
    val treeTheme: String = "classic",
    val decorationsPlaced: Long = 3L,
    val giftsCollected: Long = 0L,
    val bestSnowballScore: Long = 0L,
    val bakeryOrdersDone: Long = 0L,
    val snowmanStage: Long = 1L,
    val snowmanHat: String = "top_hat",
    val snowmanScarf: String = "red",
    val outfit: Map<String, String> = AvatarOutfit().toFirestoreMap(),
    val unlockedItems: List<String> = WardrobeCatalog.defaultUnlockedKeys,
    val activeRoomCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedOutfit(): AvatarOutfit = AvatarOutfit.fromMap(outfit)
}

@Keep
@IgnoreExtraProperties
data class VillageRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val name: String = "Žiemos pasaka",
    val hostId: String = "",
    val memberUids: List<String> = emptyList(),
    val treeLevel: Long = 3L,
    val treeTheme: String = "classic",
    val snowmanStage: Long = 1L,
    val snowmanHat: String = "top_hat",
    val snowmanScarf: String = "red",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlayerPresence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Keliautojas",
    val posX: Double = 0.0,
    val posZ: Double = 5.0,
    val yaw: Double = 0.0,
    val outfit: Map<String, String> = AvatarOutfit().toFirestoreMap(),
    val emoteText: String = "",
    val emoteKind: String = "none",
    val emoteSeq: Long = 0L,
    val throwSeq: Long = 0L,
    val throwX: Double = 0.0,
    val throwZ: Double = 0.0,
    val throwYaw: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedOutfit(): AvatarOutfit = AvatarOutfit.fromMap(outfit)
}

@Keep
@IgnoreExtraProperties
data class VillageGift(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val message: String = "",
    val starsAmount: Long = 15L,
    val boxColor: String = "red",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class VillageStation(
    val x: Float,
    val z: Float,
    val spawnX: Float,
    val spawnZ: Float,
    val radius: Float,
) {
    TREE(0f, 0f, 0f, 4.0f, 4.6f),
    WARDROBE(-9.2f, -6.8f, -6.8f, -3.5f, 4.3f),
    BAKERY(9.2f, -6.8f, 6.8f, -3.5f, 4.3f),
    SNOWMAN(-9.0f, 7.2f, -6.6f, 7.2f, 3.8f),
    SNOWBALL(9.2f, 7.2f, 6.0f, 6.2f, 4.4f),
    GIFTS(0f, -12.6f, 0f, -9.2f, 4.3f),
}

enum class CameraMode {
    VILLAGE,
    WARDROBE,
    TREE_FOCUS,
    SNOWMAN_FOCUS,
}

data class ScreenNameTag(
    val userId: String,
    val label: String,
    val emoteText: String,
    val normX: Float,
    val normY: Float,
    val isLocal: Boolean,
)

data class VillageWorldSnapshot(
    val treeLevel: Int = 3,
    val treeTheme: String = "classic",
    val snowmanStage: Int = 1,
    val snowmanHat: String = "top_hat",
    val snowmanScarf: String = "red",
    val nightMode: Boolean = false,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
