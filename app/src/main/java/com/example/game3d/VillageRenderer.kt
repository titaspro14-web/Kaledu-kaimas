package com.example.game3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.AvatarOutfit
import com.example.data.CameraMode
import com.example.data.PlayerPresence
import com.example.data.ScreenNameTag
import com.example.data.VillageStation
import com.example.data.VillageWorldSnapshot
import com.example.data.WardrobeCatalog
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class VillageRenderer(
    private val onPlayerPoseSync: (x: Float, z: Float, yawRad: Float) -> Unit,
    private val onNearbyStationChanged: (VillageStation?) -> Unit,
    private val onCollectiblePicked: (index: Int) -> Unit,
    private val onNameTagsUpdated: (List<ScreenNameTag>) -> Unit,
) : GLSurfaceView.Renderer {

    private lateinit var shader: WorldShader
    private lateinit var skyShader: SkyShader
    private lateinit var meshes: MeshLibrary
    private lateinit var rc: RenderContext

    private var viewportW = 1
    private var viewportH = 1
    private var lastFrameNs = 0L
    private var elapsed = 0f
    private var nightBlend = 0f

    // Shared inputs (volatile / synchronized for GL <-> UI safety)
    private val stateLock = Any()
    private var joyX = 0f
    private var joyY = 0f
    private var cameraYaw = 0.0f // radians around player (0 = looking toward -Z)
    private var cameraZoom = 1.0f // 0.72..1.45
    private var wardrobeSpin = 0.35f // radians facing viewer
    private var wardrobeCloseUp = false
    private var cameraMode = CameraMode.VILLAGE
    private var localOutfit = AvatarOutfit()
    private var localName = ""
    private var worldSnap = VillageWorldSnapshot()
    private var pendingAutoTarget: Pair<Float, Float>? = null

    // Local avatar simulation state
    @Volatile var playerX = 0.0f; private set
    @Volatile var playerZ = 4.6f; private set
    @Volatile var playerYaw = 0.0f; private set // radians, 0 = facing +Z
    private var velX = 0f
    private var velZ = 0f
    private var walkPhase = 0f
    private var localEmoteText = ""
    private var localEmoteKind = "none"
    private var localEmoteTimer = 0f
    private var localThrowTimer = 0f

    // Smooth camera state
    private var camEyeX = 0f; private var camEyeY = 9f; private var camEyeZ = 14f
    private var camLookX = 0f; private var camLookY = 1.2f; private var camLookZ = 4f
    private var camInitialized = false

    // Callback throttling
    private var lastPoseSyncMs = 0L
    private var lastSyncedX = 999f
    private var lastSyncedZ = 999f
    private var lastSyncedYaw = 999f
    private var lastReportedStation: VillageStation? = null
    private var lastTagEmitMs = 0L

    // Remote multiplayer players with smooth interpolation
    private class RemoteActor(
        val userId: String,
        var displayName: String,
        var outfit: AvatarOutfit,
        var targetX: Float,
        var targetZ: Float,
        var targetYaw: Float,
        var curX: Float,
        var curZ: Float,
        var curYaw: Float,
        var walkPhase: Float = 0f,
        var walkAmount: Float = 0f,
        var lastEmoteSeq: Long = 0L,
        var emoteText: String = "",
        var emoteKind: String = "none",
        var emoteTimer: Float = 0f,
        var lastThrowSeq: Long = 0L,
        var throwTimer: Float = 0f,
    )
    private val remoteActors = LinkedHashMap<String, RemoteActor>()

    // Collectible 3D gift boxes (5 per round)
    private class CollectibleGift(
        val index: Int,
        var x: Float,
        var z: Float,
        val colorIdx: Int,
        var active: Boolean = true,
    )
    private val giftSpots = listOf(
        -5.8f to 0.5f,
        6.0f to -0.8f,
        -3.5f to 11.2f,
        13.2f to 1.8f,
        -13.5f to 1.5f,
        4.6f to -11.5f,
        -4.8f to -11.2f,
        12.4f to 11.8f,
        -12.6f to 12.0f,
        1.8f to 13.4f,
    )
    private val collectibles = ArrayList<CollectibleGift>()

    // Flying snowballs & sparkle particles
    private class Snowball(
        var x: Float, var y: Float, var z: Float,
        val vx: Float, var vy: Float, val vz: Float,
        var life: Float = 1.6f,
    )
    private val snowballs = ArrayList<Snowball>()

    private class Particle(
        var x: Float, var y: Float, var z: Float,
        val vx: Float, var vy: Float, val vz: Float,
        val r: Float, val g: Float, val b: Float,
        var size: Float,
        var life: Float,
        val maxLife: Float,
        val gravity: Float = 5.5f,
    )
    private val particles = ArrayList<Particle>(128)

    // Ambient snow & static scenery
    private class Flake(var x: Float, var y: Float, var z: Float, val speed: Float, val drift: Float, val size: Float)
    private val flakes = List(90) {
        Flake(
            (Random.nextFloat() - 0.5f) * 34f,
            Random.nextFloat() * 14f,
            (Random.nextFloat() - 0.5f) * 34f,
            0.9f + Random.nextFloat() * 1.1f,
            Random.nextFloat() * 6.28f,
            0.045f + Random.nextFloat() * 0.045f,
        )
    }

    private data class PineSpec(val x: Float, val z: Float, val scale: Float, val tint: Float)
    private val perimeterPines: List<PineSpec> = buildList {
        val rng = Random(202612)
        for (i in 0 until 28) {
            val ang = i.toFloat() / 28f * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.14f
            val dist = 20.6f + rng.nextFloat() * 7.5f
            add(PineSpec(cos(ang) * dist, sin(ang) * dist, 0.85f + rng.nextFloat() * 0.85f, rng.nextFloat() * 0.12f))
        }
        // A few extra inner scenic pines
        add(PineSpec(-14.6f, -12.0f, 1.15f, 0.05f))
        add(PineSpec(14.8f, -12.2f, 1.2f, 0.08f))
        add(PineSpec(-14.8f, 13.0f, 1.05f, 0.03f))
        add(PineSpec(15.2f, 13.2f, 1.1f, 0.10f))
        add(PineSpec(-5.0f, -15.6f, 0.95f, 0.06f))
        add(PineSpec(5.2f, -15.6f, 1.05f, 0.04f))
    }

    private data class Collider(val x: Float, val z: Float, val r: Float)
    private val colliders = listOf(
        Collider(0f, 0f, 2.35f),         // Grand Christmas tree
        Collider(-9.2f, -6.8f, 2.55f),   // Boutique cottage
        Collider(9.2f, -6.8f, 2.55f),    // Bakery cottage
        Collider(0f, -12.6f, 2.25f),     // Santa's sleigh
        Collider(-9.0f, 7.2f, 1.15f),    // Snowman
    )

    private var smokeTimer = 0f
    private var skateSparkTimer = 0f
    private val projTmp = FloatArray(2)

    init {
        respawnCollectibles()
    }

    // --- Public API from UI Thread ---
    fun setJoystick(x: Float, y: Float) = synchronized(stateLock) {
        joyX = x.coerceIn(-1f, 1f)
        joyY = y.coerceIn(-1f, 1f)
        if (x * x + y * y > 0.04f) pendingAutoTarget = null
    }

    fun onDragHorizontal(deltaPx: Float) = synchronized(stateLock) {
        if (cameraMode == CameraMode.WARDROBE) {
            wardrobeSpin += deltaPx * 0.011f
        } else if (cameraMode == CameraMode.VILLAGE) {
            cameraYaw -= deltaPx * 0.0055f
        }
    }

    fun cycleZoom() = synchronized(stateLock) {
        cameraZoom = when {
            cameraZoom < 0.88f -> 1.05f
            cameraZoom < 1.22f -> 1.38f
            else -> 0.78f
        }
    }

    fun setCameraMode(mode: CameraMode, closeUp: Boolean = false) = synchronized(stateLock) {
        if (mode == CameraMode.WARDROBE && cameraMode != CameraMode.WARDROBE) {
            wardrobeSpin = 0.25f
        }
        cameraMode = mode
        wardrobeCloseUp = closeUp
    }

    fun setWardrobeCloseUp(closeUp: Boolean) = synchronized(stateLock) {
        wardrobeCloseUp = closeUp
    }

    fun setLocalOutfit(outfit: AvatarOutfit) = synchronized(stateLock) {
        localOutfit = outfit
    }

    fun setLocalName(name: String) = synchronized(stateLock) {
        localName = name
    }

    fun setWorldSnapshot(snapshot: VillageWorldSnapshot) = synchronized(stateLock) {
        worldSnap = snapshot
    }

    fun walkToStation(station: VillageStation) = synchronized(stateLock) {
        pendingAutoTarget = station.spawnX to station.spawnZ
    }

    fun triggerLocalEmote(text: String, kind: String) = synchronized(stateLock) {
        localEmoteText = text
        localEmoteKind = kind
        localEmoteTimer = 3.6f
        if (kind == "jump") {
            spawnBurst(playerX, 1.4f, playerZ, 16, 1.0f, 0.84f, 0.26f)
        }
    }

    fun triggerLocalSnowball(): Triple<Float, Float, Float> = synchronized(stateLock) {
        localThrowTimer = 0.35f
        spawnSnowball(playerX, playerZ, playerYaw)
        Triple(playerX, playerZ, playerYaw)
    }

    fun triggerCelebrationBurstAt(x: Float, y: Float, z: Float) = synchronized(stateLock) {
        spawnBurst(x, y, z, 22, 1.0f, 0.86f, 0.30f)
        spawnBurst(x, y + 0.3f, z, 12, 0.94f, 0.28f, 0.30f)
    }

    fun respawnCollectibles() = synchronized(stateLock) {
        collectibles.clear()
        val chosen = giftSpots.shuffled().take(5)
        chosen.forEachIndexed { idx, (gx, gz) ->
            collectibles.add(CollectibleGift(idx, gx, gz, idx % 4, active = true))
        }
    }

    fun setRemotePlayers(players: List<PlayerPresence>) = synchronized(stateLock) {
        val activeIds = players.map { it.userId }.toSet()
        remoteActors.keys.retainAll(activeIds)
        for (p in players) {
            val existing = remoteActors[p.userId]
            if (existing == null) {
                remoteActors[p.userId] = RemoteActor(
                    userId = p.userId,
                    displayName = p.displayName,
                    outfit = p.parsedOutfit(),
                    targetX = p.posX.toFloat(),
                    targetZ = p.posZ.toFloat(),
                    targetYaw = p.yaw.toFloat(),
                    curX = p.posX.toFloat(),
                    curZ = p.posZ.toFloat(),
                    curYaw = p.yaw.toFloat(),
                    lastEmoteSeq = p.emoteSeq,
                    lastThrowSeq = p.throwSeq,
                )
            } else {
                existing.displayName = p.displayName
                existing.outfit = p.parsedOutfit()
                existing.targetX = p.posX.toFloat()
                existing.targetZ = p.posZ.toFloat()
                existing.targetYaw = p.yaw.toFloat()
                if (p.emoteSeq > existing.lastEmoteSeq) {
                    existing.lastEmoteSeq = p.emoteSeq
                    existing.emoteText = p.emoteText
                    existing.emoteKind = p.emoteKind
                    existing.emoteTimer = 3.6f
                }
                if (p.throwSeq > existing.lastThrowSeq) {
                    existing.lastThrowSeq = p.throwSeq
                    existing.throwTimer = 0.35f
                    spawnSnowball(p.throwX.toFloat(), p.throwZ.toFloat(), p.throwYaw.toFloat())
                }
            }
        }
    }

    private fun spawnSnowball(x: Float, z: Float, yawRad: Float) {
        val speed = 10.5f
        val dirX = sin(yawRad)
        val dirZ = cos(yawRad)
        snowballs.add(
            Snowball(
                x = x + dirX * 0.45f,
                y = 1.25f,
                z = z + dirZ * 0.45f,
                vx = dirX * speed,
                vy = 3.6f,
                vz = dirZ * speed,
            )
        )
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        repeat(count) {
            if (particles.size > 180) return
            val ang = Random.nextFloat() * 6.283f
            val spd = 1.0f + Random.nextFloat() * 3.0f
            val life = 0.45f + Random.nextFloat() * 0.55f
            particles.add(
                Particle(
                    x = x, y = y, z = z,
                    vx = cos(ang) * spd,
                    vy = 1.6f + Random.nextFloat() * 3.4f,
                    vz = sin(ang) * spd,
                    r = r, g = g, b = b,
                    size = 0.07f + Random.nextFloat() * 0.08f,
                    life = life,
                    maxLife = life,
                )
            )
        }
    }

    // --- GLSurfaceView.Renderer ---
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.68f, 0.88f, 0.96f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        shader = WorldShader()
        skyShader = SkyShader()
        meshes = MeshLibrary()
        rc = RenderContext(shader, meshes)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(rc.projMatrix, 0, 44f, aspect, 0.4f, 110f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        elapsed += dt

        val snap: VillageWorldSnapshot
        val outfit: AvatarOutfit
        val mode: CameraMode
        val closeUp: Boolean
        val spin: Float
        val jx: Float
        val jy: Float
        val cYaw: Float
        val cZoom: Float
        val myName: String

        synchronized(stateLock) {
            snap = worldSnap
            outfit = localOutfit
            mode = cameraMode
            closeUp = wardrobeCloseUp
            spin = wardrobeSpin
            jx = joyX
            jy = joyY
            cYaw = cameraYaw
            cZoom = cameraZoom
            myName = localName
        }

        val targetNight = if (snap.nightMode) 1f else 0f
        nightBlend += (targetNight - nightBlend) * (dt * 2.8f).coerceAtMost(1f)

        stepSimulation(dt, mode, jx, jy, cYaw)
        updateCamera(dt, mode, cYaw, cZoom, closeUp)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Sky gradient backdrop
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyShader.program)
        GLES20.glUniform1f(skyShader.uNight, nightBlend)
        GLES20.glUniform1f(skyShader.uTime, elapsed)
        meshes.fullScreenQuad.draw(skyShader.aPos, -1, skyShader.aUv)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)

        // 2. 3D World pass
        GLES20.glUseProgram(shader.program)
        rc.updateVp()
        GLES20.glUniform1f(shader.uTime, elapsed)
        GLES20.glUniform1f(shader.uNight, nightBlend)
        GLES20.glUniform3f(shader.uLightDir, 0.48f, 0.78f, 0.42f)
        GLES20.glUniform3f(shader.uCameraPos, camEyeX, camEyeY, camEyeZ)
        rc.resetModel()

        drawTerrainAndPaths()
        drawSkyClouds()
        drawStationRings()
        drawGrandChristmasTree(snap.treeLevel, snap.treeTheme)
        drawBoutiqueCottage()
        drawBakeryCottage()
        drawSantasSleigh()
        drawSnowman(snap.snowmanStage, snap.snowmanHat, snap.snowmanScarf)
        drawFrozenPondAndBridge()
        drawVillageProps()
        drawCollectibles()

        // Wardrobe turntable spotlight pad beneath player
        if (mode == CameraMode.WARDROBE) {
            rc.push()
            rc.translate(playerX, 0.04f, playerZ)
            rc.scale(2.15f, 0.08f, 2.15f)
            rc.draw(meshes.cylinder, 0.62f, 0.39f, 0.22f, MaterialType.WOOD)
            rc.pop()
            rc.push()
            rc.translate(playerX, 0.09f, playerZ)
            rc.scale(1.90f, 0.05f, 1.90f)
            rc.draw(meshes.cylinder, 0.96f, 0.98f, 1.0f, MaterialType.SNOW)
            rc.pop()
            rc.push()
            rc.translate(playerX, 0.08f, playerZ)
            rc.scale(2.22f, 0.14f, 2.22f)
            rc.draw(meshes.torusThin, 0.98f, 0.80f, 0.24f, MaterialType.EMISSIVE, emissive = 0.55f)
            rc.pop()
        }

        // Local avatar
        val localSpeed = sqrt(velX * velX + velZ * velZ)
        val displayYawDeg = if (mode == CameraMode.WARDROBE) {
            Math.toDegrees((cYaw + spin).toDouble()).toFloat()
        } else {
            Math.toDegrees(playerYaw.toDouble()).toFloat()
        }
        val pedY = if (mode == CameraMode.WARDROBE) 0.11f else 0f
        AvatarRenderer.drawAvatar(
            rc = rc,
            outfit = outfit,
            x = playerX,
            y = pedY,
            z = playerZ,
            yawDeg = displayYawDeg,
            walkPhase = walkPhase,
            walkAmount = if (mode == CameraMode.WARDROBE) 0f else (localSpeed / 5.2f).coerceIn(0f, 1f),
            time = elapsed,
            emoteKind = localEmoteKind,
            emoteTimer = localEmoteTimer,
            throwTimer = localThrowTimer,
        )

        // Remote multiplayer avatars (hide while in wardrobe turntable for clean focus)
        if (mode != CameraMode.WARDROBE) {
            synchronized(stateLock) {
                for (actor in remoteActors.values) {
                    AvatarRenderer.drawAvatar(
                        rc = rc,
                        outfit = actor.outfit,
                        x = actor.curX,
                        y = 0f,
                        z = actor.curZ,
                        yawDeg = Math.toDegrees(actor.curYaw.toDouble()).toFloat(),
                        walkPhase = actor.walkPhase,
                        walkAmount = actor.walkAmount,
                        time = elapsed + actor.userId.hashCode() * 0.1f,
                        emoteKind = actor.emoteKind,
                        emoteTimer = actor.emoteTimer,
                        throwTimer = actor.throwTimer,
                    )
                }
            }
        }

        drawSnowballsAndParticles()
        drawFallingSnow()
        emitProjectedNameTags(mode, myName)
    }

    private fun stepSimulation(dt: Float, mode: CameraMode, jx: Float, jy: Float, cYaw: Float) {
        if (localEmoteTimer > 0f) {
            localEmoteTimer = (localEmoteTimer - dt).coerceAtLeast(0f)
            if (localEmoteTimer == 0f) {
                localEmoteText = ""
                localEmoteKind = "none"
            }
        }
        if (localThrowTimer > 0f) {
            localThrowTimer = (localThrowTimer - dt).coerceAtLeast(0f)
        }

        val onIce = isOnFrozenPond(playerX, playerZ)
        var moveWorldX = 0f
        var moveWorldZ = 0f

        if (mode == CameraMode.VILLAGE) {
            val mag = sqrt(jx * jx + jy * jy)
            if (mag > 0.08f) {
                val clamped = mag.coerceAtMost(1f)
                val nx = jx / mag * clamped
                val ny = jy / mag * clamped // positive = screen down (toward camera)
                val cosY = cos(cYaw)
                val sinY = sin(cYaw)
                moveWorldX = nx * cosY + ny * sinY
                moveWorldZ = -nx * sinY + ny * cosY
            } else {
                val auto = synchronized(stateLock) { pendingAutoTarget }
                if (auto != null) {
                    val dx = auto.first - playerX
                    val dz = auto.second - playerZ
                    val dist = sqrt(dx * dx + dz * dz)
                    if (dist < 0.55f) {
                        synchronized(stateLock) { pendingAutoTarget = null }
                    } else {
                        moveWorldX = dx / dist
                        moveWorldZ = dz / dist
                    }
                }
            }
        }

        val maxSpeed = if (onIce) 6.6f else 5.2f
        val accel = if (onIce) 3.8f else 13.0f
        velX += (moveWorldX * maxSpeed - velX) * (dt * accel).coerceAtMost(1f)
        velZ += (moveWorldZ * maxSpeed - velZ) * (dt * accel).coerceAtMost(1f)

        playerX += velX * dt
        playerZ += velZ * dt

        // Resolve collisions & outer fence boundary
        val playerRadius = 0.52f
        for (col in colliders) {
            val dx = playerX - col.x
            val dz = playerZ - col.z
            val minD = col.r + playerRadius
            val d2 = dx * dx + dz * dz
            if (d2 < minD * minD && d2 > 0.00001f) {
                val d = sqrt(d2)
                playerX = col.x + dx / d * minD
                playerZ = col.z + dz / d * minD
            }
        }
        val distOrigin = sqrt(playerX * playerX + playerZ * playerZ)
        val maxBound = 18.8f
        if (distOrigin > maxBound) {
            playerX = playerX / distOrigin * maxBound
            playerZ = playerZ / distOrigin * maxBound
        }

        val speed = sqrt(velX * velX + velZ * velZ)
        if (speed > 0.2f) {
            val targetYaw = atan2(velX, velZ)
            playerYaw = lerpAngle(playerYaw, targetYaw, (dt * 12f).coerceAtMost(1f))
            walkPhase += dt * (if (onIce) 5.5f else 10.5f) * (speed / maxSpeed).coerceIn(0.4f, 1.2f)
            if (onIce) {
                skateSparkTimer += dt
                if (skateSparkTimer > 0.09f) {
                    skateSparkTimer = 0f
                    synchronized(stateLock) {
                        spawnBurst(playerX, 0.12f, playerZ, 2, 0.85f, 0.96f, 1.0f)
                    }
                }
            }
        }

        // Check nearby interactive station
        var nearest: VillageStation? = null
        var nearestD2 = Float.MAX_VALUE
        for (st in VillageStation.entries) {
            val dx = playerX - st.x
            val dz = playerZ - st.z
            val d2 = dx * dx + dz * dz
            if (d2 <= st.radius * st.radius && d2 < nearestD2) {
                nearestD2 = d2
                nearest = st
            }
        }
        if (nearest != lastReportedStation) {
            lastReportedStation = nearest
            onNearbyStationChanged(nearest)
        }

        // Check collectible 3D gifts
        var pickedIdx = -1
        synchronized(stateLock) {
            for (g in collectibles) {
                if (!g.active) continue
                val dx = playerX - g.x
                val dz = playerZ - g.z
                if (dx * dx + dz * dz < 2.15f * 2.15f) {
                    g.active = false
                    pickedIdx = g.index
                    spawnBurst(g.x, 0.7f, g.z, 18, 1.0f, 0.85f, 0.26f)
                    spawnBurst(g.x, 0.8f, g.z, 10, 0.95f, 0.30f, 0.30f)
                    break
                }
            }
        }
        if (pickedIdx >= 0) {
            onCollectiblePicked(pickedIdx)
        }

        // Sync pose to Firestore (throttled ~280ms when moved)
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastPoseSyncMs >= 280L) {
            val moved = (playerX - lastSyncedX) * (playerX - lastSyncedX) +
                (playerZ - lastSyncedZ) * (playerZ - lastSyncedZ) > 0.01f
            val turned = kotlin.math.abs(shortAngleDiff(lastSyncedYaw, playerYaw)) > 0.09f
            if (moved || turned) {
                lastPoseSyncMs = nowMs
                lastSyncedX = playerX
                lastSyncedZ = playerZ
                lastSyncedYaw = playerYaw
                onPlayerPoseSync(playerX, playerZ, playerYaw)
            }
        }

        // Interpolate remote players
        synchronized(stateLock) {
            for (a in remoteActors.values) {
                val dx = a.targetX - a.curX
                val dz = a.targetZ - a.curZ
                val lerpF = (dt * 7.5f).coerceAtMost(1f)
                a.curX += dx * lerpF
                a.curZ += dz * lerpF
                a.curYaw = lerpAngle(a.curYaw, a.targetYaw, lerpF)
                val stepDist = sqrt(dx * dx + dz * dz)
                val targetWalk = (stepDist * 1.9f).coerceIn(0f, 1f)
                a.walkAmount += (targetWalk - a.walkAmount) * (dt * 8f).coerceAtMost(1f)
                a.walkPhase += dt * 10f * a.walkAmount
                if (a.emoteTimer > 0f) {
                    a.emoteTimer = (a.emoteTimer - dt).coerceAtLeast(0f)
                    if (a.emoteTimer == 0f) {
                        a.emoteText = ""
                        a.emoteKind = "none"
                    }
                }
                if (a.throwTimer > 0f) a.throwTimer = (a.throwTimer - dt).coerceAtLeast(0f)
            }

            // Chimney smoke puffs
            smokeTimer += dt
            if (smokeTimer > 0.42f && particles.size < 160) {
                smokeTimer = 0f
                val chimneys = arrayOf(-10.4f to -6.6f, 8.6f to -7.9f)
                for ((cx, cz) in chimneys) {
                    particles.add(
                        Particle(
                            x = cx, y = 4.65f, z = cz,
                            vx = 0.25f + Random.nextFloat() * 0.2f,
                            vy = 0.9f + Random.nextFloat() * 0.35f,
                            vz = -0.15f + Random.nextFloat() * 0.2f,
                            r = 0.97f, g = 0.98f, b = 1.0f,
                            size = 0.22f,
                            life = 2.1f,
                            maxLife = 2.1f,
                            gravity = -0.15f,
                        )
                    )
                }
            }

            // Step snowballs
            val sbIt = snowballs.iterator()
            while (sbIt.hasNext()) {
                val sb = sbIt.next()
                sb.life -= dt
                sb.vy -= 9.5f * dt
                sb.x += sb.vx * dt
                sb.y += sb.vy * dt
                sb.z += sb.vz * dt
                if (sb.y <= 0.14f || sb.life <= 0f) {
                    spawnBurst(sb.x, 0.22f, sb.z, 10, 0.95f, 0.98f, 1.0f)
                    sbIt.remove()
                }
            }

            // Step particles
            val pIt = particles.iterator()
            while (pIt.hasNext()) {
                val p = pIt.next()
                p.life -= dt
                if (p.life <= 0f) {
                    pIt.remove()
                } else {
                    p.vy -= p.gravity * dt
                    p.x += p.vx * dt
                    p.y = (p.y + p.vy * dt).coerceAtLeast(0.05f)
                    p.z += p.vz * dt
                }
            }
        }

        // Falling snow around camera target
        for (f in flakes) {
            f.y -= f.speed * dt
            f.x += sin(elapsed * 1.1f + f.drift) * 0.45f * dt
            if (f.y < 0.05f) {
                f.y = 13.5f
                f.x = playerX + (Random.nextFloat() - 0.5f) * 34f
                f.z = playerZ + (Random.nextFloat() - 0.5f) * 34f
            }
        }
    }

    private fun updateCamera(dt: Float, mode: CameraMode, cYaw: Float, cZoom: Float, closeUp: Boolean) {
        val targetEyeX: Float
        val targetEyeY: Float
        val targetEyeZ: Float
        val targetLookX: Float
        val targetLookY: Float
        val targetLookZ: Float

        when (mode) {
            CameraMode.WARDROBE -> {
                val dist = if (closeUp) 2.55f else 3.95f
                val eyeH = if (closeUp) 1.72f else 1.55f
                val lookH = if (closeUp) 1.48f else 0.72f // offsets character up into top half above bottom sheet
                targetEyeX = playerX + sin(cYaw) * dist
                targetEyeY = eyeH
                targetEyeZ = playerZ + cos(cYaw) * dist
                targetLookX = playerX
                targetLookY = lookH
                targetLookZ = playerZ
            }
            CameraMode.TREE_FOCUS -> {
                targetEyeX = 0.0f
                targetEyeY = 4.6f
                targetEyeZ = 10.2f
                targetLookX = 0.0f
                targetLookY = 2.0f
                targetLookZ = 0.0f
            }
            CameraMode.SNOWMAN_FOCUS -> {
                targetEyeX = -4.2f
                targetEyeY = 2.4f
                targetEyeZ = 9.8f
                targetLookX = -9.0f
                targetLookY = 0.75f
                targetLookZ = 7.2f
            }
            CameraMode.VILLAGE -> {
                val dist = 11.4f * cZoom
                val height = 7.4f * cZoom
                targetEyeX = playerX + sin(cYaw) * dist
                targetEyeY = height
                targetEyeZ = playerZ + cos(cYaw) * dist
                targetLookX = playerX
                targetLookY = 1.25f
                targetLookZ = playerZ
            }
        }

        if (!camInitialized) {
            camEyeX = targetEyeX; camEyeY = targetEyeY; camEyeZ = targetEyeZ
            camLookX = targetLookX; camLookY = targetLookY; camLookZ = targetLookZ
            camInitialized = true
        } else {
            val s = (dt * 6.5f).coerceAtMost(1f)
            camEyeX += (targetEyeX - camEyeX) * s
            camEyeY += (targetEyeY - camEyeY) * s
            camEyeZ += (targetEyeZ - camEyeZ) * s
            camLookX += (targetLookX - camLookX) * s
            camLookY += (targetLookY - camLookY) * s
            camLookZ += (targetLookZ - camLookZ) * s
        }

        Matrix.setLookAtM(
            rc.viewMatrix, 0,
            camEyeX, camEyeY, camEyeZ,
            camLookX, camLookY, camLookZ,
            0f, 1f, 0f,
        )
    }

    private fun isOnFrozenPond(x: Float, z: Float): Boolean {
        val dx = (x - 9.2f) / 3.8f
        val dz = (z - 7.2f) / 2.9f
        return dx * dx + dz * dz <= 1f
    }

    // --- World Scenery Drawing ---
    private fun drawTerrainAndPaths() {
        // Expansive sparkling snow ground
        rc.push()
        rc.scale(64f, 1f, 64f)
        rc.draw(meshes.disc, 0.96f, 0.98f, 1.0f, MaterialType.SNOW)
        rc.pop()

        // Soft rolling snowy background hills (Hay Day valley frame)
        val hills = arrayOf(
            floatArrayOf(-30f, -26f, 18f, 6.2f, 15f),
            floatArrayOf(0f, -36f, 22f, 8.2f, 16f),
            floatArrayOf(30f, -25f, 19f, 6.8f, 15f),
            floatArrayOf(-34f, 6f, 17f, 5.2f, 16f),
            floatArrayOf(34f, 8f, 17f, 5.5f, 16f),
            floatArrayOf(-24f, 31f, 18f, 5.0f, 15f),
            floatArrayOf(24f, 31f, 18f, 5.2f, 15f),
        )
        for (h in hills) {
            rc.push()
            rc.translate(h[0], -1.2f, h[1])
            rc.scale(h[2], h[3], h[4])
            rc.draw(meshes.sphere, 0.93f, 0.96f, 1.0f, MaterialType.SNOW)
            rc.pop()
        }

        // Central cobblestone plaza
        rc.push()
        rc.translate(0f, 0.015f, 0f)
        rc.scale(5.4f, 1f, 5.4f)
        rc.draw(meshes.disc, 0.62f, 0.67f, 0.72f, MaterialType.COBBLE)
        rc.pop()

        // Radial cobblestone walkways
        drawPath(0f, 0f, -8.2f, -5.8f, 1.35f)
        drawPath(0f, 0f, 8.2f, -5.8f, 1.35f)
        drawPath(0f, 0f, -7.8f, 6.4f, 1.25f)
        drawPath(0f, 0f, 6.6f, 5.6f, 1.25f)
        drawPath(0f, 0f, 0f, -10.8f, 1.35f)
    }

    private fun drawPath(x0: Float, z0: Float, x1: Float, z1: Float, width: Float) {
        val dx = x1 - x0
        val dz = z1 - z0
        val len = sqrt(dx * dx + dz * dz)
        val ang = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        rc.push()
        rc.translate((x0 + x1) * 0.5f, 0.012f, (z0 + z1) * 0.5f)
        rc.rotateY(ang)
        rc.scale(width, 0.02f, len)
        rc.draw(meshes.cube, 0.65f, 0.70f, 0.74f, MaterialType.COBBLE)
        rc.pop()
    }

    private fun drawSkyClouds() {
        val cCol = 1.0f - nightBlend * 0.45f
        val cBlue = 1.0f - nightBlend * 0.20f
        for (i in 0 until 6) {
            val ang = i * 1.05f + elapsed * 0.015f
            val r = 28f + (i % 2) * 8f
            val cx = cos(ang) * r
            val cz = sin(ang) * r
            val cy = 15.5f + (i % 3) * 1.8f
            rc.push()
            rc.translate(cx, cy, cz)
            rc.scale(1.6f)
            rc.draw(meshes.sphereLow, cCol, cCol * 0.98f, cBlue)
            rc.push(); rc.translate(-1.05f, -0.2f, 0f); rc.scale(0.75f); rc.draw(meshes.sphereLow, cCol, cCol * 0.98f, cBlue); rc.pop()
            rc.push(); rc.translate(1.05f, -0.15f, 0.1f); rc.scale(0.8f); rc.draw(meshes.sphereLow, cCol, cCol * 0.98f, cBlue); rc.pop()
            rc.pop()
        }
    }

    private fun drawStationRings() {
        val pulse = 0.94f + 0.08f * sin(elapsed * 3.0f)
        for (st in VillageStation.entries) {
            val near = st == lastReportedStation
            val r = if (near) 1.0f else 0.95f
            val g = if (near) 0.85f else 0.76f
            val b = if (near) 0.22f else 0.30f
            val ringScale = when (st) {
                VillageStation.TREE -> 5.5f
                VillageStation.SNOWMAN -> 2.8f
                else -> 3.4f
            } * (if (near) pulse else 1f)
            rc.push()
            rc.translate(st.x, 0.045f, st.z)
            rc.scale(ringScale, 0.22f, ringScale)
            rc.draw(meshes.torusThin, r, g, b, MaterialType.EMISSIVE, emissive = if (near) 0.85f else 0.30f)
            rc.pop()
        }
    }

    private fun drawGrandChristmasTree(treeLevel: Int, theme: String) {
        rc.drawShadow(0f, 0f, 3.0f, 2.8f, 0.38f)

        // Trunk
        rc.push()
        rc.translate(0f, 0.75f, 0f)
        rc.scale(0.95f, 1.5f, 0.95f)
        rc.draw(meshes.cylinder, 0.42f, 0.25f, 0.13f, MaterialType.WOOD)
        rc.pop()

        // 5 lush overlapping evergreen spruce tiers with subtle snow rim
        val tiers = arrayOf(
            floatArrayOf(1.75f, 4.7f, 2.0f),
            floatArrayOf(2.85f, 3.9f, 1.85f),
            floatArrayOf(3.85f, 3.1f, 1.7f),
            floatArrayOf(4.75f, 2.25f, 1.5f),
            floatArrayOf(5.55f, 1.38f, 1.25f),
        )
        tiers.forEachIndexed { idx, t ->
            val gShade = 0.40f + idx * 0.03f
            rc.push()
            rc.translate(0f, t[0], 0f)
            rc.scale(t[1], t[2], t[1])
            rc.draw(meshes.cone, 0.13f, gShade, 0.24f)
            rc.pop()

            // Soft snow dusting collar near tip
            rc.push()
            rc.translate(0f, t[0] + t[2] * 0.26f, 0f)
            rc.scale(t[1] * 0.48f, t[2] * 0.44f, t[1] * 0.48f)
            rc.draw(meshes.cone, 0.94f, 0.97f, 1.0f, MaterialType.SNOW)
            rc.pop()
        }

        // Theme palette for ornaments
        val palette = when (theme) {
            "icy" -> arrayOf(
                floatArrayOf(0.45f, 0.84f, 1.0f),
                floatArrayOf(0.92f, 0.96f, 1.0f),
                floatArrayOf(0.32f, 0.56f, 0.95f),
                floatArrayOf(0.75f, 0.92f, 0.98f),
            )
            "golden" -> arrayOf(
                floatArrayOf(1.0f, 0.82f, 0.22f),
                floatArrayOf(1.0f, 0.94f, 0.68f),
                floatArrayOf(0.95f, 0.62f, 0.18f),
                floatArrayOf(0.98f, 0.96f, 0.90f),
            )
            else -> arrayOf(
                floatArrayOf(0.94f, 0.20f, 0.22f),
                floatArrayOf(1.0f, 0.82f, 0.22f),
                floatArrayOf(0.28f, 0.72f, 0.96f),
                floatArrayOf(0.96f, 0.46f, 0.64f),
            )
        }

        // Warm spiral fairy lights
        val lightCount = 14 + treeLevel.coerceAtMost(24)
        for (i in 0 until lightCount) {
            val frac = i.toFloat() / lightCount
            val y = 1.15f + frac * 4.5f
            val r = (1f - frac) * 2.15f + 0.30f
            val ang = i * 1.45f
            val twinkle = 0.55f + 0.45f * sin(elapsed * 4.2f + i * 0.9f)
            rc.push()
            rc.translate(cos(ang) * r, y, sin(ang) * r)
            rc.scale(0.068f)
            rc.draw(meshes.sphereLow, 1.0f, 0.91f, 0.52f, MaterialType.EMISSIVE, emissive = (0.5f + nightBlend * 0.7f) * twinkle)
            rc.pop()
        }

        // Placed glowing glossy 3D baubles (up to 24)
        val clampedLevel = treeLevel.coerceIn(0, 24)
        for (i in 0 until clampedLevel) {
            val frac = (i + 0.5f) / 24f
            val y = 1.25f + frac * 4.3f
            val r = (1f - frac) * 2.12f + 0.34f
            val ang = i * 2.39996f // golden angle for lush even distribution
            val col = palette[i % palette.size]
            rc.push()
            rc.translate(cos(ang) * r, y, sin(ang) * r)
            rc.scale(0.165f)
            rc.drawRgb(meshes.sphereLow, col, MaterialType.GLOSSY, emissive = 0.25f + nightBlend * 0.45f)
            rc.pop()
        }

        // Spinning glowing 3D Golden Star on top
        val starScale = if (clampedLevel >= 24) 0.62f else if (clampedLevel >= 12) 0.48f else 0.34f
        val starGlow = if (clampedLevel >= 24) 1.1f else if (clampedLevel >= 12) 0.75f else 0.35f
        rc.push()
        rc.translate(0f, 6.45f + sin(elapsed * 2.5f) * 0.06f, 0f)
        rc.rotateY(elapsed * 42f)
        rc.scale(starScale)
        rc.draw(meshes.star, 1.0f, 0.86f, 0.24f, MaterialType.EMISSIVE, emissive = starGlow)
        rc.pop()

        // Festive wrapped gifts tucked under the tree (grow with treeLevel)
        val underGifts = 2 + (clampedLevel / 4)
        for (i in 0 until underGifts.coerceAtMost(8)) {
            val ang = i * 0.88f + 0.3f
            val dist = 1.55f + (i % 2) * 0.48f
            drawGiftBox(cos(ang) * dist, sin(ang) * dist, 0.56f + (i % 3) * 0.14f, i % 4, ang * 40f)
        }
    }

    private fun drawBoutiqueCottage() {
        rc.push()
        rc.translate(-9.2f, 0f, -6.8f)
        rc.rotateY(36f)
        drawCottage(
            wallR = 0.82f, wallG = 0.23f, wallB = 0.20f,
            trimR = 0.96f, trimG = 0.92f, trimB = 0.85f,
            awningR = 0.18f, awningG = 0.48f, awningB = 0.34f,
            hasWreath = true,
        )
        rc.pop()
        rc.drawShadow(-9.2f, -6.8f, 2.9f, 2.6f, 0.34f)
    }

    private fun drawBakeryCottage() {
        rc.push()
        rc.translate(9.2f, 0f, -6.8f)
        rc.rotateY(-36f)
        drawCottage(
            wallR = 0.94f, wallG = 0.86f, wallB = 0.74f,
            trimR = 0.54f, trimG = 0.31f, trimB = 0.16f,
            awningR = 0.84f, awningG = 0.21f, awningB = 0.20f,
            hasWreath = false,
        )
        // Giant cozy steaming cocoa mug sculpture on the bakery counter
        rc.push()
        rc.translate(0.95f, 0.95f, 2.05f)
        rc.scale(0.55f, 0.55f, 0.55f)
        rc.draw(meshes.cylinder, 0.86f, 0.20f, 0.20f, MaterialType.GLOSSY)
        rc.pop()
        rc.push()
        rc.translate(0.95f, 1.24f, 2.05f)
        rc.scale(0.46f, 0.08f, 0.46f)
        rc.draw(meshes.cylinder, 0.42f, 0.22f, 0.12f)
        rc.pop()
        // Tiny marshmallow
        rc.push()
        rc.translate(0.92f, 1.32f, 2.08f)
        rc.scale(0.11f)
        rc.draw(meshes.sphereLow, 0.99f, 0.97f, 0.95f)
        rc.pop()
        // Wooden counter
        rc.push()
        rc.translate(0.95f, 0.35f, 2.05f)
        rc.scale(1.1f, 0.7f, 0.65f)
        rc.draw(meshes.cube, 0.58f, 0.35f, 0.19f, MaterialType.WOOD)
        rc.pop()
        rc.pop()
        rc.drawShadow(9.2f, -6.8f, 2.9f, 2.6f, 0.34f)
    }

    private fun drawCottage(
        wallR: Float, wallG: Float, wallB: Float,
        trimR: Float, trimG: Float, trimB: Float,
        awningR: Float, awningG: Float, awningB: Float,
        hasWreath: Boolean,
    ) {
        // Main wooden walls
        rc.push()
        rc.translate(0f, 1.25f, 0f)
        rc.scale(3.6f, 2.5f, 3.0f)
        rc.draw(meshes.cube, wallR, wallG, wallB, MaterialType.WOOD)
        rc.pop()

        // Corner timber beams
        for (bx in floatArrayOf(-1.76f, 1.76f)) {
            for (bz in floatArrayOf(-1.46f, 1.46f)) {
                rc.push()
                rc.translate(bx, 1.25f, bz)
                rc.scale(0.22f, 2.55f, 0.22f)
                rc.draw(meshes.cube, trimR, trimG, trimB)
                rc.pop()
            }
        }

        // Cozy gabled roof base
        rc.push()
        rc.translate(0f, 3.25f, 0f)
        rc.scale(4.2f, 1.8f, 3.55f)
        rc.draw(meshes.roof, 0.46f, 0.27f, 0.15f)
        rc.pop()

        // Thick fluffy snow blanket on roof
        rc.push()
        rc.translate(0f, 3.45f, 0f)
        rc.scale(4.35f, 1.75f, 3.68f)
        rc.draw(meshes.roof, 0.96f, 0.98f, 1.0f, MaterialType.SNOW)
        rc.pop()

        // Puffy snow ridge
        rc.push()
        rc.translate(0f, 4.30f, 0f)
        rc.scale(0.26f, 0.22f, 1.86f)
        rc.draw(meshes.sphere, 0.98f, 0.99f, 1.0f, MaterialType.SNOW)
        rc.pop()

        // Chimney
        rc.push()
        rc.translate(-1.1f, 4.05f, -0.55f)
        rc.scale(0.55f, 1.25f, 0.55f)
        rc.draw(meshes.cube, 0.68f, 0.28f, 0.24f)
        rc.pop()
        rc.push()
        rc.translate(-1.1f, 4.68f, -0.55f)
        rc.scale(0.68f, 0.20f, 0.68f)
        rc.draw(meshes.cube, 0.97f, 0.98f, 1.0f, MaterialType.SNOW)
        rc.pop()

        // Front door
        rc.push()
        rc.translate(-0.55f, 0.78f, 1.52f)
        rc.scale(0.88f, 1.56f, 0.10f)
        rc.draw(meshes.cube, 0.44f, 0.25f, 0.13f, MaterialType.WOOD)
        rc.pop()
        // Gold doorknob
        rc.push()
        rc.translate(-0.24f, 0.76f, 1.60f)
        rc.scale(0.06f)
        rc.draw(meshes.sphereLow, 0.98f, 0.80f, 0.22f, MaterialType.GLOSSY)
        rc.pop()

        if (hasWreath) {
            rc.push()
            rc.translate(-0.55f, 1.05f, 1.60f)
            rc.rotateX(90f)
            rc.scale(0.42f)
            rc.draw(meshes.torusThick, 0.16f, 0.48f, 0.26f)
            rc.pop()
            rc.push()
            rc.translate(-0.55f, 0.84f, 1.64f)
            rc.scale(0.075f)
            rc.draw(meshes.sphereLow, 0.92f, 0.18f, 0.18f)
            rc.pop()
        }

        // Glowing warm golden windows
        drawWindow(0.85f, 1.32f, 1.52f, 0f, trimR, trimG, trimB)
        drawWindow(0.0f, 3.05f, 1.87f, 0f, trimR, trimG, trimB, 0.65f)
        drawWindow(-1.82f, 1.32f, 0f, -90f, trimR, trimG, trimB)
        drawWindow(1.82f, 1.32f, 0f, 90f, trimR, trimG, trimB)

        // Festive striped awning
        rc.push()
        rc.translate(0.15f, 1.92f, 1.88f)
        rc.rotateX(22f)
        rc.scale(2.85f, 0.12f, 0.88f)
        rc.draw(meshes.cube, awningR, awningG, awningB, MaterialType.STRIPE, 0.99f, 0.96f, 0.90f)
        rc.pop()
    }

    private fun drawWindow(x: Float, y: Float, z: Float, rotY: Float, tr: Float, tg: Float, tb: Float, s: Float = 0.82f) {
        rc.push()
        rc.translate(x, y, z)
        rc.rotateY(rotY)
        rc.scale(s)
        // Frame
        rc.push()
        rc.scale(1.06f, 1.06f, 0.08f)
        rc.draw(meshes.cube, tr, tg, tb)
        rc.pop()
        // Warm glowing amber glass
        rc.push()
        rc.translate(0f, 0f, 0.04f)
        rc.scale(0.86f, 0.86f, 0.05f)
        rc.draw(meshes.cube, 1.0f, 0.84f, 0.36f, MaterialType.EMISSIVE, emissive = 0.85f)
        rc.pop()
        // Mullions
        rc.push(); rc.translate(0f, 0f, 0.07f); rc.scale(0.08f, 0.88f, 0.03f); rc.draw(meshes.cube, tr, tg, tb); rc.pop()
        rc.push(); rc.translate(0f, 0f, 0.07f); rc.scale(0.88f, 0.08f, 0.03f); rc.draw(meshes.cube, tr, tg, tb); rc.pop()
        rc.pop()
    }

    private fun drawSantasSleigh() {
        rc.drawShadow(0f, -12.6f, 2.5f, 1.6f, 0.32f)
        rc.push()
        rc.translate(0f, 0f, -12.6f)
        rc.rotateY(12f)

        // Golden sleigh runners
        for (sz in floatArrayOf(-0.82f, 0.82f)) {
            rc.push()
            rc.translate(0f, 0.14f, sz)
            rc.scale(3.4f, 0.12f, 0.12f)
            rc.draw(meshes.cube, 0.96f, 0.78f, 0.22f, MaterialType.GLOSSY)
            rc.pop()
            // Curled front tip
            rc.push()
            rc.translate(1.7f, 0.42f, sz)
            rc.rotateZ(42f)
            rc.scale(0.12f, 0.68f, 0.12f)
            rc.draw(meshes.cube, 0.96f, 0.78f, 0.22f, MaterialType.GLOSSY)
            rc.pop()
        }

        // Red sleigh body
        rc.push()
        rc.translate(0f, 0.72f, 0f)
        rc.scale(2.6f, 0.88f, 1.65f)
        rc.draw(meshes.cube, 0.86f, 0.16f, 0.16f, MaterialType.GLOSSY)
        rc.pop()
        // High backrest
        rc.push()
        rc.translate(-1.22f, 1.25f, 0f)
        rc.rotateZ(12f)
        rc.scale(0.26f, 0.95f, 1.68f)
        rc.draw(meshes.cube, 0.86f, 0.16f, 0.16f, MaterialType.GLOSSY)
        rc.pop()
        // Gold rim trim
        rc.push()
        rc.translate(0f, 1.18f, 0f)
        rc.scale(2.7f, 0.10f, 1.72f)
        rc.draw(meshes.cube, 0.98f, 0.82f, 0.24f, MaterialType.GLOSSY)
        rc.pop()

        // Pile of colorful wrapped gifts inside the sleigh
        rc.push(); rc.translate(-0.45f, 1.16f, 0.25f); drawGiftBox(0f, 0f, 0.68f, 1, 15f); rc.pop()
        rc.push(); rc.translate(0.35f, 1.16f, -0.18f); drawGiftBox(0f, 0f, 0.62f, 2, -22f); rc.pop()
        rc.push(); rc.translate(-0.08f, 1.68f, 0.05f); drawGiftBox(0f, 0f, 0.52f, 0, 32f); rc.pop()

        rc.pop()
    }

    private fun drawSnowman(stage: Int, hat: String, scarfId: String) {
        val sx = -9.0f
        val sz = 7.2f
        // Snowy mound base
        rc.push()
        rc.translate(sx, 0.02f, sz)
        rc.scale(1.85f, 1f, 1.85f)
        rc.draw(meshes.disc, 0.88f, 0.94f, 0.99f, MaterialType.SNOW)
        rc.pop()
        if (stage <= 0) return

        rc.drawShadow(sx, sz, 1.05f, 0.95f, 0.30f)
        rc.push()
        rc.translate(sx, 0f, sz)
        rc.rotateY(45f)

        // Stage 1: Base sphere
        rc.push()
        rc.translate(0f, 0.68f, 0f)
        rc.scale(0.84f, 0.72f, 0.84f)
        rc.draw(meshes.sphere, 0.97f, 0.99f, 1.0f, MaterialType.SNOW)
        rc.pop()

        if (stage >= 2) {
            // Stage 2: Middle torso + coal buttons
            rc.push()
            rc.translate(0f, 1.52f, 0f)
            rc.scale(0.62f, 0.55f, 0.62f)
            rc.draw(meshes.sphere, 0.97f, 0.99f, 1.0f, MaterialType.SNOW)
            rc.pop()
            for (by in floatArrayOf(1.36f, 1.56f, 1.74f)) {
                rc.push()
                rc.translate(0f, by, 0.58f)
                rc.scale(0.06f)
                rc.draw(meshes.sphereLow, 0.14f, 0.14f, 0.18f)
                rc.pop()
            }
        }

        if (stage >= 3) {
            // Stage 3: Head + carrot nose + eyes
            rc.push()
            rc.translate(0f, 2.22f, 0f)
            rc.scale(0.42f, 0.39f, 0.42f)
            rc.draw(meshes.sphere, 0.98f, 0.99f, 1.0f, MaterialType.SNOW)
            rc.pop()
            // Carrot nose
            rc.push()
            rc.translate(0f, 2.20f, 0.50f)
            rc.rotateX(90f)
            rc.scale(0.14f, 0.42f, 0.14f)
            rc.draw(meshes.cone, 0.98f, 0.48f, 0.12f)
            rc.pop()
            // Eyes
            for (ex in floatArrayOf(-0.14f, 0.14f)) {
                rc.push()
                rc.translate(ex, 2.30f, 0.37f)
                rc.scale(0.048f)
                rc.draw(meshes.sphereLow, 0.12f, 0.12f, 0.15f)
                rc.pop()
            }
        }

        if (stage >= 4) {
            // Stick arms
            for (side in floatArrayOf(-1f, 1f)) {
                rc.push()
                rc.translate(side * 0.72f, 1.62f, 0f)
                rc.rotateZ(side * -55f + sin(elapsed * 2f) * 3f)
                rc.scale(0.07f, 0.85f, 0.07f)
                rc.draw(meshes.cylinder, 0.40f, 0.24f, 0.13f)
                rc.pop()
            }
            // Scarf
            val sc = WardrobeCatalog.scarfRgb(scarfId)
            rc.push()
            rc.translate(0f, 1.92f, 0f)
            rc.scale(0.84f, 0.48f, 0.84f)
            rc.drawRgb(meshes.torusThick, sc, MaterialType.KNIT, 0.99f, 0.97f, 0.92f)
            rc.pop()
            rc.push()
            rc.translate(0.24f, 1.68f, 0.38f)
            rc.rotateZ(-15f)
            rc.scale(0.16f, 0.38f, 0.08f)
            rc.drawRgb(meshes.cube, sc, MaterialType.KNIT)
            rc.pop()
            // Hat
            rc.push()
            rc.translate(0f, 2.26f, 0f)
            rc.scale(1.12f)
            AvatarRenderer.drawHat(rc, hat, elapsed)
            rc.pop()
        }
        rc.pop()
    }

    private fun drawFrozenPondAndBridge() {
        val px = 9.2f
        val pz = 7.2f
        // Snowy raised border
        rc.push()
        rc.translate(px, 0.01f, pz)
        rc.scale(4.25f, 1f, 3.35f)
        rc.draw(meshes.disc, 0.86f, 0.93f, 0.99f, MaterialType.SNOW)
        rc.pop()
        // Glossy ice pond surface
        rc.push()
        rc.translate(px, 0.022f, pz)
        rc.scale(3.8f, 1f, 2.9f)
        rc.draw(meshes.disc, 0.46f, 0.78f, 0.92f, MaterialType.ICE, 0.78f, 0.94f, 1.0f)
        rc.pop()
        // Festive stone accents around pond
        for (i in 0 until 10) {
            val ang = i * 0.628f
            val rx = px + cos(ang) * 3.95f
            val rz = pz + sin(ang) * 3.05f
            rc.push()
            rc.translate(rx, 0.16f, rz)
            rc.scale(0.38f + (i % 2) * 0.14f, 0.22f, 0.32f)
            rc.draw(meshes.sphereLow, 0.58f, 0.64f, 0.70f)
            rc.pop()
        }
        // Cute festive target board next to pond
        rc.push()
        rc.translate(12.2f, 0f, 5.2f)
        rc.rotateY(-45f)
        rc.push(); rc.translate(0f, 0.7f, 0f); rc.scale(0.14f, 1.4f, 0.14f); rc.draw(meshes.cylinder, 0.46f, 0.28f, 0.15f); rc.pop()
        rc.push(); rc.translate(0f, 1.45f, 0.08f); rc.rotateX(90f); rc.scale(0.62f, 0.1f, 0.62f); rc.draw(meshes.cylinder, 0.90f, 0.20f, 0.20f); rc.pop()
        rc.push(); rc.translate(0f, 1.45f, 0.14f); rc.rotateX(90f); rc.scale(0.38f, 0.1f, 0.38f); rc.draw(meshes.cylinder, 0.99f, 0.98f, 0.96f); rc.pop()
        rc.push(); rc.translate(0f, 1.45f, 0.19f); rc.rotateX(90f); rc.scale(0.16f, 0.1f, 0.16f); rc.draw(meshes.cylinder, 0.98f, 0.80f, 0.20f, MaterialType.GLOSSY); rc.pop()
        rc.pop()
    }

    private fun drawVillageProps() {
        // 4 warm glowing plaza street lanterns
        val lanterns = arrayOf(-4.2f to -4.2f, 4.2f to -4.2f, -4.2f to 4.2f, 4.2f to 4.2f)
        for ((lx, lz) in lanterns) {
            rc.push()
            rc.translate(lx, 0f, lz)
            rc.push(); rc.translate(0f, 1.4f, 0f); rc.scale(0.14f, 2.8f, 0.14f); rc.draw(meshes.cylinder, 0.18f, 0.20f, 0.24f); rc.pop()
            rc.push(); rc.translate(0f, 2.85f, 0f); rc.scale(0.42f, 0.44f, 0.42f); rc.draw(meshes.cube, 1.0f, 0.86f, 0.38f, MaterialType.EMISSIVE, emissive = 0.95f); rc.pop()
            rc.push(); rc.translate(0f, 3.22f, 0f); rc.scale(0.64f, 0.30f, 0.64f); rc.draw(meshes.cone, 0.18f, 0.20f, 0.24f); rc.pop()
            rc.push(); rc.translate(0f, 2.52f, 0f); rc.scale(0.32f); rc.draw(meshes.torusThick, 0.86f, 0.20f, 0.20f); rc.pop()
            rc.pop()
        }

        // 2 cozy wooden benches near plaza
        drawBench(-5.4f, 0f, 90f)
        drawBench(5.4f, 0f, -90f)

        // Striped festive candy canes
        val canes = arrayOf(-2.8f to -11.0f, 2.8f to -11.0f, -6.2f to -5.2f, 6.2f to -5.2f, -7.2f to 5.4f, 6.0f to 8.8f)
        for ((cx, cz) in canes) {
            rc.push()
            rc.translate(cx, 0f, cz)
            rc.push(); rc.translate(0f, 0.72f, 0f); rc.scale(0.16f, 1.44f, 0.16f); rc.draw(meshes.cylinder, 0.96f, 0.18f, 0.20f, MaterialType.STRIPE, 1f, 0.98f, 0.96f); rc.pop()
            rc.push(); rc.translate(0.16f, 1.46f, 0f); rc.rotateZ(-45f); rc.scale(0.16f, 0.42f, 0.16f); rc.draw(meshes.cylinder, 0.99f, 0.98f, 0.96f); rc.pop()
            rc.pop()
        }

        // Rustic perimeter fence ring
        val posts = 24
        val fenceR = 19.3f
        for (i in 0 until posts) {
            val a0 = i.toFloat() / posts * (2f * PI.toFloat())
            val a1 = (i + 1).toFloat() / posts * (2f * PI.toFloat())
            val px = cos(a0) * fenceR
            val pz = sin(a0) * fenceR
            rc.push()
            rc.translate(px, 0.48f, pz)
            rc.scale(0.20f, 0.96f, 0.20f)
            rc.draw(meshes.cylinder, 0.56f, 0.34f, 0.18f, MaterialType.WOOD)
            rc.pop()
            // Top snow cap on fence post
            rc.push()
            rc.translate(px, 0.98f, pz)
            rc.scale(0.13f, 0.08f, 0.13f)
            rc.draw(meshes.sphereLow, 0.97f, 0.98f, 1.0f, MaterialType.SNOW)
            rc.pop()

            val nx = cos(a1) * fenceR
            val nz = sin(a1) * fenceR
            val mx = (px + nx) * 0.5f
            val mz = (pz + nz) * 0.5f
            val segLen = sqrt((nx - px) * (nx - px) + (nz - pz) * (nz - pz))
            val ang = Math.toDegrees(atan2((nx - px).toDouble(), (nz - pz).toDouble())).toFloat()
            rc.push()
            rc.translate(mx, 0.62f, mz)
            rc.rotateY(ang)
            rc.scale(0.10f, 0.12f, segLen)
            rc.draw(meshes.cube, 0.62f, 0.39f, 0.21f, MaterialType.WOOD)
            rc.pop()
        }

        // Lush ring of snow-dusted pine trees
        for (p in perimeterPines) {
            drawPineTree(p.x, p.z, p.scale, p.tint)
        }
    }

    private fun drawBench(x: Float, z: Float, rotY: Float) {
        rc.push()
        rc.translate(x, 0f, z)
        rc.rotateY(rotY)
        rc.push(); rc.translate(0f, 0.42f, 0f); rc.scale(1.65f, 0.12f, 0.55f); rc.draw(meshes.cube, 0.58f, 0.35f, 0.18f, MaterialType.WOOD); rc.pop()
        rc.push(); rc.translate(0f, 0.78f, -0.22f); rc.rotateX(-10f); rc.scale(1.65f, 0.38f, 0.10f); rc.draw(meshes.cube, 0.58f, 0.35f, 0.18f, MaterialType.WOOD); rc.pop()
        for (lx in floatArrayOf(-0.62f, 0.62f)) {
            rc.push(); rc.translate(lx, 0.22f, 0f); rc.scale(0.12f, 0.44f, 0.46f); rc.draw(meshes.cube, 0.20f, 0.22f, 0.26f); rc.pop()
        }
        rc.pop()
    }

    private fun drawPineTree(x: Float, z: Float, s: Float, tint: Float) {
        rc.push()
        rc.translate(x, 0f, z)
        rc.scale(s)
        rc.push(); rc.translate(0f, 0.55f, 0f); rc.scale(0.48f, 1.1f, 0.48f); rc.draw(meshes.cylinder, 0.42f, 0.25f, 0.13f); rc.pop()
        rc.push(); rc.translate(0f, 1.65f, 0f); rc.scale(2.35f, 1.85f, 2.35f); rc.draw(meshes.cone, 0.14f, 0.39f + tint, 0.26f); rc.pop()
        rc.push(); rc.translate(0f, 2.75f, 0f); rc.scale(1.85f, 1.65f, 1.85f); rc.draw(meshes.cone, 0.16f, 0.44f + tint, 0.28f); rc.pop()
        rc.push(); rc.translate(0f, 3.70f, 0f); rc.scale(1.25f, 1.35f, 1.25f); rc.draw(meshes.cone, 0.18f, 0.49f + tint, 0.30f); rc.pop()
        rc.push(); rc.translate(0f, 4.02f, 0f); rc.scale(0.72f, 0.72f, 0.72f); rc.draw(meshes.cone, 0.95f, 0.98f, 1.0f, MaterialType.SNOW); rc.pop()
        rc.pop()
    }

    private fun drawGiftBox(x: Float, z: Float, size: Float, colorIdx: Int, rotY: Float, y: Float = 0f, glow: Float = 0f) {
        val (r, g, b, rr, rg, rb) = when (colorIdx) {
            0 -> floatArrayOf(0.88f, 0.19f, 0.20f, 1.0f, 0.84f, 0.24f)
            1 -> floatArrayOf(0.18f, 0.56f, 0.36f, 0.96f, 0.24f, 0.24f)
            2 -> floatArrayOf(0.24f, 0.62f, 0.88f, 1.0f, 0.92f, 0.52f)
            else -> floatArrayOf(0.92f, 0.68f, 0.18f, 0.86f, 0.20f, 0.24f)
        }
        rc.push()
        rc.translate(x, y + size * 0.5f, z)
        rc.rotateY(rotY)
        rc.push(); rc.scale(size); rc.draw(meshes.cube, r, g, b, MaterialType.GLOSSY, emissive = glow); rc.pop()
        rc.push(); rc.scale(size * 1.06f, size * 1.06f, size * 0.22f); rc.draw(meshes.cube, rr, rg, rb, MaterialType.GLOSSY, emissive = glow); rc.pop()
        rc.push(); rc.scale(size * 0.22f, size * 1.06f, size * 1.06f); rc.draw(meshes.cube, rr, rg, rb, MaterialType.GLOSSY, emissive = glow); rc.pop()
        rc.push(); rc.translate(0f, size * 0.58f, 0f); rc.scale(size * 0.20f); rc.draw(meshes.sphereLow, rr, rg, rb, MaterialType.GLOSSY, emissive = glow); rc.pop()
        rc.pop()
    }

    private fun drawCollectibles() {
        synchronized(stateLock) {
            for (g in collectibles) {
                if (!g.active) continue
                val bob = 0.22f + sin(elapsed * 3.4f + g.index * 1.2f) * 0.16f
                rc.drawShadow(g.x, g.z, 0.65f, 0.65f, 0.26f)
                // Glowing beacon halo on snow
                rc.push()
                rc.translate(g.x, 0.06f, g.z)
                rc.scale(1.45f, 0.18f, 1.45f)
                rc.draw(meshes.torusThin, 1.0f, 0.86f, 0.24f, MaterialType.EMISSIVE, emissive = 0.78f)
                rc.pop()
                drawGiftBox(g.x, g.z, 0.78f, g.colorIdx, elapsed * 75f + g.index * 60f, y = bob, glow = 0.22f)
            }
        }
    }

    private fun drawSnowballsAndParticles() {
        synchronized(stateLock) {
            for (sb in snowballs) {
                rc.push()
                rc.translate(sb.x, sb.y, sb.z)
                rc.scale(0.18f)
                rc.draw(meshes.sphereLow, 0.96f, 0.99f, 1.0f, MaterialType.EMISSIVE, emissive = 0.25f)
                rc.pop()
            }
            for (p in particles) {
                val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                val sz = if (p.gravity < 0f) p.size * (1f + (1f - frac) * 1.6f) else p.size * frac
                rc.push()
                rc.translate(p.x, p.y, p.z)
                rc.scale(sz)
                rc.draw(meshes.sphereLow, p.r, p.g, p.b, MaterialType.MATTE, alpha = frac * 0.85f, emissive = 0.2f)
                rc.pop()
            }
        }
    }

    private fun drawFallingSnow() {
        GLES20.glDepthMask(false)
        for (f in flakes) {
            rc.push()
            rc.translate(f.x, f.y, f.z)
            rc.scale(f.size)
            rc.draw(meshes.sphereLow, 0.98f, 0.99f, 1.0f, MaterialType.EMISSIVE, alpha = 0.82f, emissive = 0.45f)
            rc.pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun emitProjectedNameTags(mode: CameraMode, myName: String) {
        if (mode != CameraMode.VILLAGE) return
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastTagEmitMs < 55L) return
        lastTagEmitMs = nowMs

        val out = ArrayList<ScreenNameTag>()
        if (localEmoteText.isNotBlank()) {
            if (rc.projectToScreen(playerX, 2.48f, playerZ, projTmp)) {
                out.add(ScreenNameTag("local", myName, localEmoteText, projTmp[0], projTmp[1], isLocal = true))
            }
        }
        synchronized(stateLock) {
            for (a in remoteActors.values) {
                if (rc.projectToScreen(a.curX, 2.48f, a.curZ, projTmp)) {
                    out.add(ScreenNameTag(a.userId, a.displayName, a.emoteText, projTmp[0], projTmp[1], isLocal = false))
                }
            }
        }
        onNameTagsUpdated(out)
    }

    private fun shortAngleDiff(from: Float, to: Float): Float {
        var diff = (to - from) % (2f * PI.toFloat())
        if (diff > PI) diff -= (2f * PI.toFloat())
        if (diff < -PI) diff += (2f * PI.toFloat())
        return diff
    }

    private fun lerpAngle(from: Float, to: Float, t: Float): Float = from + shortAngleDiff(from, to) * t

    private operator fun FloatArray.component6(): Float = this[5]
}
