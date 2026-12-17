package com.example.game3d

import com.example.data.AvatarOutfit
import com.example.data.WardrobeCatalog
import kotlin.math.abs
import kotlin.math.sin

object AvatarRenderer {

    fun drawAvatar(
        rc: RenderContext,
        outfit: AvatarOutfit,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        walkPhase: Float,
        walkAmount: Float,
        time: Float,
        emoteKind: String = "none",
        emoteTimer: Float = 0f,
        throwTimer: Float = 0f,
        scaleFactor: Float = 1f,
    ) {
        val m = rc.meshes
        val skin = WardrobeCatalog.skinRgb(outfit.skin)
        val hair = WardrobeCatalog.hairRgb(outfit.hairColor)
        val top = WardrobeCatalog.topRgb(outfit.topColor)
        val bottom = WardrobeCatalog.bottomRgb(outfit.bottomColor)
        val scarf = WardrobeCatalog.scarfRgb(outfit.scarf)
        val boot = WardrobeCatalog.bootRgb(outfit.boots)

        val stride = sin(walkPhase) * walkAmount
        val bob = abs(sin(walkPhase)) * 0.08f * walkAmount + sin(time * 2.6f) * 0.015f
        val jumpOffset = if (emoteKind == "jump" && emoteTimer > 0f) {
            abs(sin(emoteTimer * 7.5f)) * 0.42f
        } else 0f

        rc.drawShadow(x, z, 0.56f * scaleFactor, 0.48f * scaleFactor, 0.34f / (1f + jumpOffset), y = y + 0.025f)

        rc.push()
        rc.translate(x, y + jumpOffset, z)
        rc.rotateY(yawDeg)
        rc.scale(scaleFactor)

        // Subtle forward lean while walking
        val lean = walkAmount * 6f

        // --- LEGS & BOOTS ---
        drawLeg(rc, -0.15f, stride * 34f, bottom, boot, outfit.boots)
        drawLeg(rc, 0.15f, -stride * 34f, bottom, boot, outfit.boots)

        // --- TORSO & HIPS ---
        rc.push()
        rc.translate(0f, 0.54f + bob, 0f)
        rc.rotateX(lean)

        // Bottom / Skirt / Overalls
        when (outfit.bottomStyle) {
            "skirt" -> {
                rc.push()
                rc.translate(0f, 0.06f, 0f)
                rc.scale(0.68f, 0.36f, 0.62f)
                rc.drawRgb(m.skirt, bottom)
                rc.pop()
                // Fluffy white trim
                rc.push()
                rc.translate(0f, -0.11f, 0f)
                rc.scale(0.76f, 0.24f, 0.70f)
                rc.draw(m.torusThick, 0.98f, 0.96f, 0.92f)
                rc.pop()
            }
            "overalls" -> {
                rc.push()
                rc.translate(0f, 0.08f, 0f)
                rc.scale(0.66f, 0.28f, 0.56f)
                rc.drawRgb(m.cylinder, bottom)
                rc.pop()
            }
            else -> {
                rc.push()
                rc.translate(0f, 0.05f, 0f)
                rc.scale(0.60f, 0.22f, 0.52f)
                rc.drawRgb(m.cylinder, bottom)
                rc.pop()
            }
        }

        // Top / Coat
        val topMat = if (outfit.topStyle == "sweater") MaterialType.KNIT else MaterialType.MATTE
        val topR = if (outfit.topStyle == "santa_coat") 0.84f else top[0]
        val topG = if (outfit.topStyle == "santa_coat") 0.16f else top[1]
        val topB = if (outfit.topStyle == "santa_coat") 0.16f else top[2]

        rc.push()
        rc.translate(0f, 0.38f, 0f)
        rc.scale(0.66f, 0.56f, 0.56f)
        rc.draw(m.cylinderTaper, topR, topG, topB, topMat, ar = 0.99f, ag = 0.94f, ab = 0.78f)
        rc.pop()

        // Rounded cozy shoulders
        rc.push()
        rc.translate(0f, 0.62f, 0f)
        rc.scale(0.32f, 0.16f, 0.26f)
        rc.draw(m.sphere, topR, topG, topB)
        rc.pop()

        if (outfit.topStyle == "puffer") {
            // Quilted puffy jacket bands
            for (bandY in floatArrayOf(0.22f, 0.38f, 0.52f)) {
                rc.push()
                rc.translate(0f, bandY, 0f)
                rc.scale(0.68f, 0.42f, 0.58f)
                rc.draw(m.torusThick, topR * 1.04f, topG * 1.04f, topB * 1.04f)
                rc.pop()
            }
        } else if (outfit.topStyle == "coat" || outfit.topStyle == "santa_coat") {
            val isSanta = outfit.topStyle == "santa_coat"
            // Fluffy fur bottom hem
            rc.push()
            rc.translate(0f, 0.11f, 0f)
            rc.scale(0.69f, 0.40f, 0.59f)
            rc.draw(m.torusThick, 0.98f, 0.97f, 0.95f)
            rc.pop()
            if (isSanta) {
                // Center vertical white fur trim
                rc.push()
                rc.translate(0f, 0.38f, 0.25f)
                rc.scale(0.11f, 0.52f, 0.08f)
                rc.draw(m.cube, 0.99f, 0.98f, 0.96f)
                rc.pop()
                // Black belt + gold buckle
                rc.push()
                rc.translate(0f, 0.26f, 0f)
                rc.scale(0.69f, 0.30f, 0.59f)
                rc.draw(m.torusThin, 0.12f, 0.12f, 0.15f)
                rc.pop()
                rc.push()
                rc.translate(0f, 0.26f, 0.27f)
                rc.scale(0.14f, 0.11f, 0.06f)
                rc.draw(m.cube, 0.96f, 0.78f, 0.22f, MaterialType.GLOSSY)
                rc.pop()
            } else {
                // Brass coat buttons
                for (by in floatArrayOf(0.26f, 0.40f, 0.53f)) {
                    rc.push()
                    rc.translate(0f, by, 0.26f)
                    rc.scale(0.042f)
                    rc.draw(m.sphereLow, 0.95f, 0.78f, 0.28f, MaterialType.GLOSSY)
                    rc.pop()
                }
            }
        } else if (outfit.topStyle == "elf_tunic") {
            // Festive belt + red collar trim
            rc.push()
            rc.translate(0f, 0.24f, 0f)
            rc.scale(0.68f, 0.30f, 0.58f)
            rc.draw(m.torusThin, 0.20f, 0.14f, 0.10f)
            rc.pop()
            rc.push()
            rc.translate(0f, 0.24f, 0.27f)
            rc.scale(0.12f, 0.09f, 0.05f)
            rc.draw(m.cube, 0.96f, 0.78f, 0.22f, MaterialType.GLOSSY)
            rc.pop()
            rc.push()
            rc.translate(0f, 0.62f, 0f)
            rc.scale(0.58f, 0.28f, 0.52f)
            rc.draw(m.torusThick, 0.85f, 0.20f, 0.20f)
            rc.pop()
        }

        if (outfit.bottomStyle == "overalls") {
            // Bib + gold buttons
            rc.push()
            rc.translate(0f, 0.34f, 0.24f)
            rc.scale(0.32f, 0.30f, 0.07f)
            rc.drawRgb(m.cube, bottom)
            rc.pop()
            for (sx in floatArrayOf(-0.11f, 0.11f)) {
                rc.push()
                rc.translate(sx, 0.45f, 0.28f)
                rc.scale(0.036f)
                rc.draw(m.sphereLow, 0.96f, 0.78f, 0.22f, MaterialType.GLOSSY)
                rc.pop()
            }
        }

        // --- ARMS ---
        val leftArmPitch: Float
        val leftArmRoll: Float
        val rightArmPitch: Float
        val rightArmRoll: Float

        if (throwTimer > 0f) {
            val t = throwTimer / 0.35f
            rightArmPitch = -110f * sin(t * Math.PI.toFloat())
            rightArmRoll = -12f
            leftArmPitch = 18f
            leftArmRoll = 12f
        } else if (emoteKind == "wave" && emoteTimer > 0f) {
            rightArmPitch = -18f
            rightArmRoll = -132f + sin(emoteTimer * 14f) * 26f
            leftArmPitch = 0f
            leftArmRoll = 16f
        } else if (emoteKind == "jump" && emoteTimer > 0f) {
            rightArmPitch = -20f
            rightArmRoll = -138f
            leftArmPitch = -20f
            leftArmRoll = 138f
        } else {
            leftArmPitch = -stride * 32f
            rightArmPitch = stride * 32f
            leftArmRoll = 14f + sin(time * 2.2f) * 2.5f
            rightArmRoll = -14f - sin(time * 2.2f) * 2.5f
        }

        drawArm(rc, -0.36f, leftArmPitch, leftArmRoll, topR, topG, topB, scarf, false, time)
        drawArm(rc, 0.36f, rightArmPitch, rightArmRoll, topR, topG, topB, scarf, outfit.accessory == "lantern", time)

        // --- SCARF ---
        if (outfit.scarf != "none") {
            rc.push()
            rc.translate(0f, 0.67f, 0f)
            rc.scale(0.56f, 0.44f, 0.52f)
            rc.drawRgb(m.torusThick, scarf, MaterialType.KNIT, 0.99f, 0.97f, 0.92f)
            rc.pop()
            // Swaying scarf tail
            rc.push()
            rc.translate(0.14f, 0.60f, 0.25f)
            rc.rotateZ(-14f + sin(time * 3.2f + walkPhase) * (4f + walkAmount * 8f))
            rc.rotateX(walkAmount * 14f)
            rc.translate(0f, -0.14f, 0f)
            rc.scale(0.13f, 0.28f, 0.06f)
            rc.drawRgb(m.cube, scarf, MaterialType.KNIT, 0.99f, 0.97f, 0.92f)
            rc.pop()
        }

        // --- BACK ACCESSORIES ---
        if (outfit.accessory == "backpack") {
            rc.push()
            rc.translate(0f, 0.40f, -0.33f)
            rc.scale(0.26f, 0.29f, 0.20f)
            rc.draw(m.sphere, 0.72f, 0.22f, 0.20f)
            rc.pop()
            rc.push()
            rc.translate(0f, 0.64f, -0.31f)
            rc.scale(0.18f, 0.14f, 0.18f)
            rc.draw(m.torusThick, 0.96f, 0.78f, 0.22f, MaterialType.GLOSSY)
            rc.pop()
        } else if (outfit.accessory == "wings") {
            val flap = sin(time * 5.2f) * 14f
            for (side in floatArrayOf(-1f, 1f)) {
                rc.push()
                rc.translate(side * 0.16f, 0.48f, -0.27f)
                rc.rotateY(side * (-28f + flap))
                rc.rotateZ(side * 22f)
                rc.translate(side * 0.28f, 0.05f, 0f)
                rc.scale(0.32f, 0.16f, 0.05f)
                rc.draw(m.sphere, 1.0f, 0.92f, 0.62f, MaterialType.GLOSSY, emissive = 0.22f)
                rc.pop()
            }
        }

        // --- HEAD ---
        rc.push()
        rc.translate(0f, 1.00f, 0f)
        rc.rotateZ(sin(walkPhase) * 2.5f * walkAmount)

        // Plump chibi-storybook head
        rc.push()
        rc.scale(0.37f, 0.35f, 0.35f)
        rc.drawRgb(m.sphere, skin)
        rc.pop()

        // Eyes + bright catchlights
        for (ex in floatArrayOf(-0.13f, 0.13f)) {
            rc.push()
            rc.translate(ex, 0.02f, 0.31f)
            rc.scale(0.044f, 0.052f, 0.030f)
            rc.draw(m.sphereLow, 0.12f, 0.10f, 0.12f, MaterialType.GLOSSY)
            rc.pop()

            rc.push()
            rc.translate(ex + 0.015f, 0.038f, 0.335f)
            rc.scale(0.015f)
            rc.draw(m.sphereLow, 1f, 1f, 1f, MaterialType.EMISSIVE, emissive = 0.7f)
            rc.pop()
        }

        // Rosy winter cheeks
        for (cx in floatArrayOf(-0.21f, 0.21f)) {
            rc.push()
            rc.translate(cx, -0.055f, 0.275f)
            rc.scale(0.062f, 0.038f, 0.025f)
            rc.draw(m.sphereLow, 0.96f, 0.56f, 0.58f)
            rc.pop()
        }

        // Cute button nose
        rc.push()
        rc.translate(0f, -0.03f, 0.345f)
        rc.scale(0.035f, 0.028f, 0.030f)
        rc.draw(m.sphereLow, skin[0] * 0.94f, skin[1] * 0.86f, skin[2] * 0.84f)
        rc.pop()

        // Happy little smile
        rc.push()
        rc.translate(0f, -0.115f, 0.315f)
        rc.scale(0.058f, 0.020f, 0.020f)
        rc.draw(m.sphereLow, 0.64f, 0.26f, 0.24f)
        rc.pop()

        // Glasses accessory
        if (outfit.accessory == "glasses") {
            for (gx in floatArrayOf(-0.13f, 0.13f)) {
                rc.push()
                rc.translate(gx, 0.02f, 0.34f)
                rc.rotateX(90f)
                rc.scale(0.16f)
                rc.draw(m.torusThin, 0.95f, 0.78f, 0.24f, MaterialType.GLOSSY)
                rc.pop()
            }
            rc.push()
            rc.translate(0f, 0.02f, 0.345f)
            rc.scale(0.10f, 0.018f, 0.018f)
            rc.draw(m.cube, 0.95f, 0.78f, 0.24f, MaterialType.GLOSSY)
            rc.pop()
        }

        // --- HAIR ---
        val hidesTopBun = outfit.hat in setOf("santa", "beanie", "elf", "top_hat")
        drawHair(rc, outfit.hairStyle, hair, hidesTopBun)

        // --- HAT ---
        drawHat(rc, outfit.hat, time)

        rc.pop() // head
        rc.pop() // torso
        rc.pop() // root
    }

    private fun drawLeg(
        rc: RenderContext,
        offsetX: Float,
        pitchDeg: Float,
        bottom: FloatArray,
        boot: FloatArray,
        bootId: String,
    ) {
        val m = rc.meshes
        rc.push()
        rc.translate(offsetX, 0.50f, 0f)
        rc.rotateX(pitchDeg)

        // Pant leg
        rc.push()
        rc.translate(0f, -0.19f, 0f)
        rc.scale(0.22f, 0.36f, 0.22f)
        rc.drawRgb(m.cylinder, bottom)
        rc.pop()

        // Boot body
        rc.push()
        rc.translate(0f, -0.40f, 0.04f)
        rc.scale(0.135f, 0.105f, 0.175f)
        rc.drawRgb(m.sphere, boot)
        rc.pop()

        if (bootId == "fur_white") {
            rc.push()
            rc.translate(0f, -0.31f, 0f)
            rc.scale(0.28f, 0.22f, 0.28f)
            rc.draw(m.torusThick, 0.99f, 0.98f, 0.96f)
            rc.pop()
        } else if (bootId == "elf_green") {
            // Tiny golden toe bell
            rc.push()
            rc.translate(0f, -0.39f, 0.22f)
            rc.scale(0.042f)
            rc.draw(m.sphereLow, 0.98f, 0.80f, 0.20f, MaterialType.GLOSSY)
            rc.pop()
        }
        rc.pop()
    }

    private fun drawArm(
        rc: RenderContext,
        offsetX: Float,
        pitchDeg: Float,
        rollDeg: Float,
        topR: Float,
        topG: Float,
        topB: Float,
        mitten: FloatArray,
        holdsLantern: Boolean,
        time: Float,
    ) {
        val m = rc.meshes
        rc.push()
        rc.translate(offsetX, 0.58f, 0f)
        rc.rotateZ(rollDeg)
        rc.rotateX(pitchDeg)

        rc.push()
        rc.translate(0f, -0.20f, 0f)
        rc.scale(0.19f, 0.38f, 0.19f)
        rc.draw(m.cylinder, topR, topG, topB)
        rc.pop()

        // Cute cozy mitten
        rc.push()
        rc.translate(0f, -0.41f, 0.02f)
        rc.scale(0.095f)
        rc.drawRgb(m.sphereLow, mitten)
        rc.pop()

        if (holdsLantern) {
            rc.push()
            rc.translate(0f, -0.52f, 0.08f)
            rc.rotateZ(sin(time * 4.5f) * 8f)
            rc.push()
            rc.scale(0.14f, 0.19f, 0.14f)
            rc.draw(m.cylinder, 1.0f, 0.82f, 0.30f, MaterialType.EMISSIVE, emissive = 0.95f)
            rc.pop()
            rc.push()
            rc.translate(0f, 0.11f, 0f)
            rc.scale(0.20f, 0.08f, 0.20f)
            rc.draw(m.cone, 0.22f, 0.16f, 0.12f)
            rc.pop()
            rc.pop()
        }
        rc.pop()
    }

    private fun drawHair(rc: RenderContext, style: String, hair: FloatArray, hidesTopBun: Boolean) {
        val m = rc.meshes
        // Hair cap
        rc.push()
        rc.translate(0f, 0.07f, -0.05f)
        rc.scale(0.39f, 0.34f, 0.37f)
        rc.drawRgb(m.sphere, hair)
        rc.pop()

        when (style) {
            "short" -> {
                if (!hidesTopBun) {
                    rc.push()
                    rc.translate(0.06f, 0.34f, 0.10f)
                    rc.rotateZ(-18f)
                    rc.scale(0.16f, 0.10f, 0.14f)
                    rc.drawRgb(m.sphereLow, hair)
                    rc.pop()
                }
            }
            "bob" -> {
                for (sx in floatArrayOf(-0.29f, 0.29f)) {
                    rc.push()
                    rc.translate(sx, -0.06f, -0.02f)
                    rc.scale(0.14f, 0.23f, 0.22f)
                    rc.drawRgb(m.sphereLow, hair)
                    rc.pop()
                }
                rc.push()
                rc.translate(0f, -0.08f, -0.22f)
                rc.scale(0.34f, 0.24f, 0.18f)
                rc.drawRgb(m.sphereLow, hair)
                rc.pop()
            }
            "bun" -> {
                if (!hidesTopBun) {
                    rc.push()
                    rc.translate(0f, 0.43f, -0.06f)
                    rc.scale(0.16f)
                    rc.drawRgb(m.sphereLow, hair)
                    rc.pop()
                    rc.push()
                    rc.translate(0f, 0.34f, -0.06f)
                    rc.scale(0.24f, 0.16f, 0.24f)
                    rc.draw(m.torusThick, 0.85f, 0.20f, 0.22f)
                    rc.pop()
                }
            }
            "pigtails" -> {
                for (sx in floatArrayOf(-1f, 1f)) {
                    rc.push()
                    rc.translate(sx * 0.40f, 0.04f, -0.08f)
                    rc.scale(0.15f, 0.20f, 0.15f)
                    rc.drawRgb(m.sphereLow, hair)
                    rc.pop()
                    rc.push()
                    rc.translate(sx * 0.34f, 0.14f, -0.06f)
                    rc.scale(0.055f)
                    rc.draw(m.sphereLow, 0.90f, 0.22f, 0.24f)
                    rc.pop()
                }
            }
            "long" -> {
                rc.push()
                rc.translate(0f, -0.20f, -0.21f)
                rc.scale(0.34f, 0.42f, 0.19f)
                rc.drawRgb(m.sphere, hair)
                rc.pop()
                for (sx in floatArrayOf(-0.28f, 0.28f)) {
                    rc.push()
                    rc.translate(sx, -0.14f, 0.02f)
                    rc.scale(0.11f, 0.30f, 0.14f)
                    rc.drawRgb(m.sphereLow, hair)
                    rc.pop()
                }
            }
        }
    }

    fun drawHat(rc: RenderContext, hat: String, time: Float) {
        val m = rc.meshes
        when (hat) {
            "santa" -> {
                rc.push()
                rc.translate(0f, 0.24f, 0f)
                rc.scale(0.76f, 0.56f, 0.72f)
                rc.draw(m.torusThick, 0.99f, 0.98f, 0.96f)
                rc.pop()

                rc.push()
                rc.translate(0f, 0.49f, -0.02f)
                rc.rotateZ(-16f)
                rc.rotateX(-12f)
                rc.scale(0.64f, 0.52f, 0.60f)
                rc.draw(m.cone, 0.86f, 0.17f, 0.17f)
                rc.pop()

                rc.push()
                rc.translate(0.12f, 0.72f, -0.10f)
                rc.scale(0.115f + sin(time * 4f) * 0.005f)
                rc.draw(m.sphereLow, 0.99f, 0.98f, 0.96f)
                rc.pop()
            }
            "beanie" -> {
                rc.push()
                rc.translate(0f, 0.23f, 0f)
                rc.scale(0.75f, 0.52f, 0.71f)
                rc.draw(m.torusThick, 0.96f, 0.82f, 0.34f, MaterialType.KNIT, 0.18f, 0.50f, 0.50f)
                rc.pop()
                rc.push()
                rc.translate(0f, 0.34f, 0f)
                rc.scale(0.35f, 0.27f, 0.33f)
                rc.draw(m.sphere, 0.18f, 0.50f, 0.50f, MaterialType.KNIT, 0.98f, 0.95f, 0.86f)
                rc.pop()
                rc.push()
                rc.translate(0f, 0.63f, 0f)
                rc.scale(0.11f)
                rc.draw(m.sphereLow, 0.98f, 0.84f, 0.36f)
                rc.pop()
            }
            "elf" -> {
                rc.push()
                rc.translate(0f, 0.24f, 0f)
                rc.scale(0.76f, 0.48f, 0.72f)
                rc.draw(m.torusThick, 0.86f, 0.19f, 0.19f)
                rc.pop()
                rc.push()
                rc.translate(0f, 0.53f, -0.04f)
                rc.rotateZ(14f)
                rc.rotateX(-16f)
                rc.scale(0.62f, 0.64f, 0.58f)
                rc.draw(m.cone, 0.18f, 0.50f, 0.30f)
                rc.pop()
                rc.push()
                rc.translate(-0.10f, 0.81f, -0.14f)
                rc.scale(0.085f)
                rc.draw(m.sphereLow, 0.98f, 0.80f, 0.20f, MaterialType.GLOSSY)
                rc.pop()
            }
            "earmuffs" -> {
                rc.push()
                rc.translate(0f, 0.16f, 0f)
                rc.rotateX(90f)
                rc.scale(0.74f, 0.16f, 0.46f)
                rc.draw(m.torusThin, 0.98f, 0.95f, 0.92f)
                rc.pop()
                for (sx in floatArrayOf(-0.38f, 0.38f)) {
                    rc.push()
                    rc.translate(sx, 0.04f, 0f)
                    rc.scale(0.11f, 0.15f, 0.15f)
                    rc.draw(m.sphereLow, 0.88f, 0.42f, 0.56f)
                    rc.pop()
                }
            }
            "reindeer" -> {
                for (sx in floatArrayOf(-1f, 1f)) {
                    rc.push()
                    rc.translate(sx * 0.16f, 0.42f, 0.02f)
                    rc.rotateZ(sx * -22f)
                    rc.scale(0.075f, 0.42f, 0.075f)
                    rc.draw(m.cylinder, 0.48f, 0.29f, 0.15f)
                    rc.pop()

                    rc.push()
                    rc.translate(sx * 0.28f, 0.52f, 0.02f)
                    rc.rotateZ(sx * -58f)
                    rc.scale(0.055f, 0.22f, 0.055f)
                    rc.draw(m.cylinder, 0.48f, 0.29f, 0.15f)
                    rc.pop()
                }
                // Red holly berries
                for (bx in floatArrayOf(-0.04f, 0.04f, 0f)) {
                    rc.push()
                    rc.translate(bx, 0.34f, 0.24f)
                    rc.scale(0.04f)
                    rc.draw(m.sphereLow, 0.90f, 0.16f, 0.18f, MaterialType.GLOSSY)
                    rc.pop()
                }
            }
            "crown" -> {
                rc.push()
                rc.translate(0f, 0.31f, 0f)
                rc.scale(0.58f, 0.36f, 0.56f)
                rc.draw(m.torusThin, 0.98f, 0.84f, 0.32f, MaterialType.GLOSSY, emissive = 0.2f)
                rc.pop()
                for (i in 0 until 5) {
                    val ang = i * 72f
                    rc.push()
                    rc.translate(0f, 0.32f, 0f)
                    rc.rotateY(ang)
                    rc.translate(0f, 0.11f, 0.27f)
                    rc.scale(0.11f, 0.24f, 0.08f)
                    rc.draw(m.cone, 0.62f, 0.88f, 0.99f, MaterialType.GLOSSY, emissive = 0.35f)
                    rc.pop()
                }
            }
            "top_hat" -> {
                rc.push()
                rc.translate(0f, 0.25f, 0f)
                rc.scale(0.84f, 0.08f, 0.84f)
                rc.draw(m.cylinder, 0.16f, 0.17f, 0.24f)
                rc.pop()
                rc.push()
                rc.translate(0f, 0.50f, 0f)
                rc.scale(0.54f, 0.48f, 0.54f)
                rc.draw(m.cylinder, 0.16f, 0.17f, 0.24f)
                rc.pop()
                rc.push()
                rc.translate(0f, 0.33f, 0f)
                rc.scale(0.57f, 0.10f, 0.57f)
                rc.draw(m.cylinder, 0.86f, 0.20f, 0.20f)
                rc.pop()
            }
            "bucket" -> {
                rc.push()
                rc.translate(0f, 0.42f, 0f)
                rc.rotateZ(-10f)
                rc.scale(0.56f, 0.44f, 0.56f)
                rc.draw(m.cylinderTaper, 0.42f, 0.58f, 0.78f, MaterialType.GLOSSY)
                rc.pop()
            }
        }
    }
}
