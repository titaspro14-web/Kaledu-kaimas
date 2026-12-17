package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AvatarOutfit
import com.example.data.CameraMode
import com.example.data.GameRepository
import com.example.data.PlayerPresence
import com.example.data.PreferencesRepository
import com.example.data.ScreenNameTag
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VillageGift
import com.example.data.VillageRoom
import com.example.data.VillageRoomException
import com.example.data.VillageStation
import com.example.data.VillageWorldSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ActiveOverlay {
    NONE,
    WARDROBE,
    ACTIVITIES,
    TREE,
    SNOWMAN,
    BAKERY,
    SNOWBALL,
    GIFTS,
    FRIENDS,
    PROFILE,
    EMOTES,
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: GameRepository,
    private val preferences: PreferencesRepository,
    val currentUserId: String,
    initialDisplayName: String,
) : ViewModel() {

    private val _overlay = MutableStateFlow(ActiveOverlay.NONE)
    val overlay: StateFlow<ActiveOverlay> = _overlay.asStateFlow()

    private val _nearbyStation = MutableStateFlow<VillageStation?>(null)
    val nearbyStation: StateFlow<VillageStation?> = _nearbyStation.asStateFlow()

    private val _nameTags = MutableStateFlow<List<ScreenNameTag>>(emptyList())
    val nameTags: StateFlow<List<ScreenNameTag>> = _nameTags.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _roundGiftsFound = MutableStateFlow(0)
    val roundGiftsFound: StateFlow<Int> = _roundGiftsFound.asStateFlow()

    private val _roomBusy = MutableStateFlow(false)
    val roomBusy: StateFlow<Boolean> = _roomBusy.asStateFlow()

    private val _roomErrorCode = MutableStateFlow<String?>(null)
    val roomErrorCode: StateFlow<String?> = _roomErrorCode.asStateFlow()

    private val _previewOutfit = MutableStateFlow<AvatarOutfit?>(null)
    val previewOutfit: StateFlow<AvatarOutfit?> = _previewOutfit.asStateFlow()

    private val _respawnSignal = MutableStateFlow(0)
    val respawnSignal: StateFlow<Int> = _respawnSignal.asStateFlow()

    private val _celebrateSignal = MutableStateFlow<Triple<Float, Float, Float>?>(null)
    val celebrateSignal: StateFlow<Triple<Float, Float, Float>?> = _celebrateSignal.asStateFlow()

    private var emoteSeq = 0L
    private var throwSeq = 0L
    private var presenceJoinedForRoom: String? = null
    private var lastToastId = 0

    val nightMode: StateFlow<Boolean> = preferences.nightMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val hintSeen: StateFlow<Boolean> = preferences.hintSeen
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val profileFlow: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Nepavyko įkelti profilio"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile>> = profileFlow

    val currentProfile: UserProfile?
        get() = (profileState.value as? UiState.Success)?.data

    private val activeRoomCodeFlow = profileState
        .map { (it as? UiState.Success)?.data?.activeRoomCode.orEmpty() }
        .distinctUntilChanged()

    val myVillages: StateFlow<List<VillageRoom>> = repository.observeMyVillages(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeRoom: StateFlow<VillageRoom?> = activeRoomCodeFlow
        .flatMapLatest { code ->
            if (GameRepository.ROOM_CODE_REGEX.matches(code)) {
                repository.observeVillageRoom(code, currentUserId)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        emit(null)
                    }
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val remotePlayers: StateFlow<List<PlayerPresence>> = activeRoom
        .flatMapLatest { room ->
            if (room != null && currentUserId in room.memberUids) {
                repository.observeRemotePlayers(room.roomCode, room.memberUids, currentUserId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingGifts: StateFlow<List<VillageGift>> = activeRoomCodeFlow
        .flatMapLatest { code ->
            if (GameRepository.ROOM_CODE_REGEX.matches(code)) {
                repository.observeIncomingGifts(code, currentUserId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val worldSnapshot: StateFlow<VillageWorldSnapshot> = combine(
        profileState,
        activeRoom,
        nightMode,
    ) { pState, room, isNight ->
        val p = (pState as? UiState.Success)?.data
        if (room != null) {
            VillageWorldSnapshot(
                treeLevel = room.treeLevel.toInt().coerceIn(0, 24),
                treeTheme = room.treeTheme,
                snowmanStage = room.snowmanStage.toInt().coerceIn(0, 4),
                snowmanHat = room.snowmanHat,
                snowmanScarf = room.snowmanScarf,
                nightMode = isNight,
            )
        } else {
            VillageWorldSnapshot(
                treeLevel = (p?.treeLevel ?: 3L).toInt().coerceIn(0, 24),
                treeTheme = p?.treeTheme ?: "classic",
                snowmanStage = (p?.snowmanStage ?: 1L).toInt().coerceIn(0, 4),
                snowmanHat = p?.snowmanHat ?: "top_hat",
                snowmanScarf = p?.snowmanScarf ?: "red",
                nightMode = isNight,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), VillageWorldSnapshot())

    val cameraMode: StateFlow<CameraMode> = overlay
        .map { ov ->
            when (ov) {
                ActiveOverlay.WARDROBE -> CameraMode.WARDROBE
                ActiveOverlay.TREE -> CameraMode.TREE_FOCUS
                ActiveOverlay.SNOWMAN -> CameraMode.SNOWMAN_FOCUS
                else -> CameraMode.VILLAGE
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CameraMode.VILLAGE)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName)
        }
        // Automatically ensure presence when reopening the app into an active shared room
        viewModelScope.launch {
            combine(profileState, activeRoom) { pState, room ->
                (pState as? UiState.Success)?.data to room
            }.collect { (profile, room) ->
                if (profile != null && room != null && currentUserId in room.memberUids) {
                    if (presenceJoinedForRoom != room.roomCode) {
                        presenceJoinedForRoom = room.roomCode
                        repository.upsertPresence(room.roomCode, profile, 0f, 4.6f, 0f)
                    }
                } else if (profile != null && profile.activeRoomCode.isNotEmpty() && room == null) {
                    // Room may still be loading; reset tracker so if it appears we upsert
                    presenceJoinedForRoom = null
                } else {
                    presenceJoinedForRoom = null
                }
            }
        }
    }

    fun showToast(message: String) {
        val id = ++lastToastId
        _toastMessage.value = message
        viewModelScope.launch {
            delay(2800L)
            if (lastToastId == id) _toastMessage.value = null
        }
    }

    fun dismissHint() {
        viewModelScope.launch { preferences.markHintSeen() }
    }

    fun toggleNightMode() {
        viewModelScope.launch { preferences.setNightMode(!nightMode.value) }
    }

    fun openOverlay(target: ActiveOverlay) {
        _roomErrorCode.value = null
        if (target == ActiveOverlay.WARDROBE) {
            _previewOutfit.value = currentProfile?.parsedOutfit() ?: AvatarOutfit()
        } else {
            _previewOutfit.value = null
        }
        _overlay.value = target
    }

    fun closeOverlay() {
        _previewOutfit.value = null
        _roomErrorCode.value = null
        _overlay.value = ActiveOverlay.NONE
    }

    fun setPreviewOutfit(outfit: AvatarOutfit) {
        _previewOutfit.value = outfit
    }

    fun updateNearbyStation(station: VillageStation?) {
        _nearbyStation.value = station
    }

    fun updateNameTags(tags: List<ScreenNameTag>) {
        if (tags.isEmpty() && _nameTags.value.isEmpty()) return
        _nameTags.value = tags
    }

    fun syncPose(x: Float, z: Float, yaw: Float) {
        val room = activeRoom.value ?: return
        if (currentUserId !in room.memberUids) return
        viewModelScope.launch {
            repository.updatePresencePosition(room.roomCode, x, z, yaw)
        }
    }

    fun broadcastEmote(text: String, kind: String) {
        val room = activeRoom.value ?: return
        val seq = ++emoteSeq
        viewModelScope.launch {
            repository.sendEmote(room.roomCode, text, kind, seq)
        }
    }

    fun broadcastSnowballThrow(x: Float, z: Float, yaw: Float) {
        val room = activeRoom.value ?: return
        val seq = ++throwSeq
        viewModelScope.launch {
            repository.sendSnowballThrow(room.roomCode, seq, x, z, yaw)
        }
    }

    fun unlockAndEquip(
        unlockKey: String,
        price: Long,
        newOutfit: AvatarOutfit,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        val p = currentProfile ?: return
        if (p.stars < price) {
            onFailure("NO_STARS")
            return
        }
        val newUnlocked = (p.unlockedItems + unlockKey).distinct().take(100)
        val newStars = (p.stars - price).coerceAtLeast(0L)
        _previewOutfit.value = newOutfit
        viewModelScope.launch {
            val res = repository.saveWardrobe(currentUserId, newOutfit, newUnlocked, newStars, p.activeRoomCode)
            if (res.isSuccess) onSuccess() else onFailure("SAVE_FAILED")
        }
    }

    fun saveCurrentOutfit(outfit: AvatarOutfit, onDone: (Boolean) -> Unit) {
        val p = currentProfile ?: return
        viewModelScope.launch {
            val res = repository.saveWardrobe(currentUserId, outfit, p.unlockedItems, p.stars, p.activeRoomCode)
            onDone(res.isSuccess)
        }
    }

    fun hangTreeOrnament(onBonusComplete: () -> Unit) {
        val p = currentProfile ?: return
        val snap = worldSnapshot.value
        if (snap.treeLevel >= 24) return
        val nextLevel = (snap.treeLevel + 1).coerceAtMost(24).toLong()
        val isComplete = nextLevel == 24L
        val reward = if (isComplete) 100L else 15L
        _celebrateSignal.value = Triple(0f, 3.2f, 0f)
        viewModelScope.launch {
            val room = activeRoom.value
            if (room != null) {
                repository.updateVillageDecor(room.roomCode, treeLevel = nextLevel)
                repository.updateUserProgress(currentUserId, starsDelta = reward, decorationsDelta = 1L)
            } else {
                repository.updateUserProgress(
                    currentUserId,
                    starsDelta = reward,
                    newTreeLevel = nextLevel,
                    decorationsDelta = 1L,
                )
            }
            if (isComplete) onBonusComplete()
        }
    }

    fun setTreeTheme(theme: String) {
        viewModelScope.launch {
            val room = activeRoom.value
            if (room != null) {
                repository.updateVillageDecor(room.roomCode, treeTheme = theme)
            } else {
                repository.updateUserProgress(currentUserId, newTreeTheme = theme)
            }
        }
    }

    fun updateSnowman(stage: Int, hat: String, scarf: String, starsReward: Long = 0L) {
        if (stage == 4) {
            _celebrateSignal.value = Triple(-9.0f, 1.8f, 7.2f)
        }
        viewModelScope.launch {
            val room = activeRoom.value
            if (room != null) {
                repository.updateVillageDecor(
                    room.roomCode,
                    snowmanStage = stage.toLong(),
                    snowmanHat = hat,
                    snowmanScarf = scarf,
                )
                if (starsReward > 0L) {
                    repository.updateUserProgress(currentUserId, starsDelta = starsReward)
                }
            } else {
                repository.updateUserProgress(
                    currentUserId,
                    starsDelta = starsReward,
                    newSnowmanStage = stage.toLong(),
                    newSnowmanHat = hat,
                    newSnowmanScarf = scarf,
                )
            }
        }
    }

    fun recordBakeryFinish(ordersDone: Int, starsEarned: Long) {
        if (ordersDone <= 0 && starsEarned <= 0L) return
        viewModelScope.launch {
            repository.updateUserProgress(
                currentUserId,
                starsDelta = starsEarned,
                bakeryDelta = ordersDone.toLong(),
            )
        }
    }

    fun recordSnowballFinish(score: Int, starsEarned: Long) {
        if (score <= 0 && starsEarned <= 0L) return
        viewModelScope.launch {
            repository.updateUserProgress(
                currentUserId,
                starsDelta = starsEarned,
                newBestSnowballScore = score.toLong(),
            )
        }
    }

    fun onCollectibleGiftPicked(onToast: (foundCount: Int, allDone: Boolean, reward: Long) -> Unit) {
        val next = (_roundGiftsFound.value + 1).coerceAtMost(5)
        _roundGiftsFound.value = next
        val allDone = next == 5
        val reward = if (allDone) 60L else 20L
        viewModelScope.launch {
            repository.updateUserProgress(currentUserId, starsDelta = reward, giftsDelta = 1L)
        }
        onToast(next, allDone, reward)
    }

    fun triggerRespawnGifts() {
        _roundGiftsFound.value = 0
        _respawnSignal.value += 1
    }

    fun consumeCelebrateSignal() {
        _celebrateSignal.value = null
    }

    fun updateDisplayName(newName: String, onDone: (Boolean) -> Unit) {
        val p = currentProfile ?: return
        viewModelScope.launch {
            val res = repository.updateDisplayName(currentUserId, newName, p.activeRoomCode)
            onDone(res.isSuccess)
        }
    }

    fun createRoom(rawName: String, posX: Float, posZ: Float, yaw: Float, onCreated: (VillageRoom) -> Unit) {
        val p = currentProfile ?: return
        if (_roomBusy.value) return
        _roomBusy.value = true
        _roomErrorCode.value = null
        viewModelScope.launch {
            val res = repository.createVillageRoom(p, rawName, posX, posZ, yaw)
            _roomBusy.value = false
            res.onSuccess { room ->
                presenceJoinedForRoom = room.roomCode
                onCreated(room)
            }.onFailure { err ->
                _roomErrorCode.value = (err as? VillageRoomException)?.code ?: "GENERIC"
            }
        }
    }

    fun joinRoom(rawCode: String, posX: Float, posZ: Float, yaw: Float, onJoined: (VillageRoom) -> Unit) {
        val p = currentProfile ?: return
        if (_roomBusy.value) return
        _roomBusy.value = true
        _roomErrorCode.value = null
        viewModelScope.launch {
            val res = repository.joinVillageRoom(p, rawCode, posX, posZ, yaw)
            _roomBusy.value = false
            res.onSuccess { room ->
                presenceJoinedForRoom = room.roomCode
                onJoined(room)
            }.onFailure { err ->
                _roomErrorCode.value = (err as? VillageRoomException)?.code ?: "GENERIC"
            }
        }
    }

    fun switchToSolo() {
        val code = activeRoom.value?.roomCode ?: currentProfile?.activeRoomCode.orEmpty()
        viewModelScope.launch {
            _roomBusy.value = true
            repository.switchToSolo(currentUserId, code)
            presenceJoinedForRoom = null
            _roomBusy.value = false
        }
    }

    fun leaveRoom(room: VillageRoom) {
        viewModelScope.launch {
            _roomBusy.value = true
            repository.leaveVillageRoom(currentUserId, room)
            presenceJoinedForRoom = null
            _roomBusy.value = false
        }
    }

    fun deleteRoom(room: VillageRoom) {
        viewModelScope.launch {
            _roomBusy.value = true
            repository.deleteVillageRoom(currentUserId, room.roomCode)
            presenceJoinedForRoom = null
            _roomBusy.value = false
        }
    }

    fun sendGiftToFriend(recipientId: String, recipientName: String, wish: String, onSent: (String) -> Unit) {
        val room = activeRoom.value ?: return
        val p = currentProfile ?: return
        viewModelScope.launch {
            val res = repository.sendGift(
                roomCode = room.roomCode,
                senderName = p.displayName,
                recipientId = recipientId,
                message = wish,
                starsAmount = 20L,
                boxColor = "gold",
            )
            if (res.isSuccess) onSent(recipientName)
        }
    }

    fun claimIncomingGift(gift: VillageGift, onClaimed: (Long) -> Unit) {
        viewModelScope.launch {
            val res = repository.claimGift(currentUserId, gift)
            res.onSuccess { amount -> onClaimed(amount) }
        }
    }

    suspend fun cleanupBeforeSignOut() {
        val code = activeRoom.value?.roomCode ?: currentProfile?.activeRoomCode.orEmpty()
        if (GameRepository.ROOM_CODE_REGEX.matches(code)) {
            repository.deleteOwnPresence(code, currentUserId)
        }
    }

    fun openStation(station: VillageStation) {
        when (station) {
            VillageStation.TREE -> openOverlay(ActiveOverlay.TREE)
            VillageStation.WARDROBE -> openOverlay(ActiveOverlay.WARDROBE)
            VillageStation.BAKERY -> openOverlay(ActiveOverlay.BAKERY)
            VillageStation.SNOWMAN -> openOverlay(ActiveOverlay.SNOWMAN)
            VillageStation.SNOWBALL -> openOverlay(ActiveOverlay.SNOWBALL)
            VillageStation.GIFTS -> openOverlay(ActiveOverlay.GIFTS)
        }
    }

    companion object {
        fun factory(currentUserId: String, initialDisplayName: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val dbId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    GameViewModel(
                        repository = GameRepository(db),
                        preferences = PreferencesRepository(app),
                        currentUserId = currentUserId,
                        initialDisplayName = initialDisplayName,
                    )
                }
            }
    }
}
