package com.example.data

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

enum class WardrobeCategory {
    HAT,
    TOP,
    BOTTOM,
    SCARF,
    BOOTS,
    ACCESSORY,
    HAIR,
    SKIN,
}

data class SwatchOption(
    val id: String,
    val label: String,
    val r: Float,
    val g: Float,
    val b: Float,
) {
    val composeColor: Color get() = Color(r, g, b, 1f)
}

data class StyleOption(
    val id: String,
    val unlockKey: String,
    val label: String,
    val price: Long,
    val previewColor: Color,
    val accentColor: Color = Color.White,
)

data class AvatarOutfit(
    val skin: String = "warm_light",
    val hairStyle: String = "short",
    val hairColor: String = "chestnut",
    val hat: String = "santa",
    val topStyle: String = "sweater",
    val topColor: String = "cranberry",
    val bottomStyle: String = "pants",
    val bottomColor: String = "denim",
    val scarf: String = "gold",
    val boots: String = "brown",
    val accessory: String = "none",
) {
    fun toFirestoreMap(): Map<String, String> = mapOf(
        "skin" to skin,
        "hairStyle" to hairStyle,
        "hairColor" to hairColor,
        "hat" to hat,
        "topStyle" to topStyle,
        "topColor" to topColor,
        "bottomStyle" to bottomStyle,
        "bottomColor" to bottomColor,
        "scarf" to scarf,
        "boots" to boots,
        "accessory" to accessory,
    )

    companion object {
        fun fromMap(map: Map<String, Any?>?): AvatarOutfit {
            if (map == null) return AvatarOutfit()
            fun str(key: String, def: String): String =
                (map[key] as? String)?.takeIf { it.isNotBlank() && it.length <= 32 } ?: def
            return AvatarOutfit(
                skin = str("skin", "warm_light"),
                hairStyle = str("hairStyle", "short"),
                hairColor = str("hairColor", "chestnut"),
                hat = str("hat", "santa"),
                topStyle = str("topStyle", "sweater"),
                topColor = str("topColor", "cranberry"),
                bottomStyle = str("bottomStyle", "pants"),
                bottomColor = str("bottomColor", "denim"),
                scarf = str("scarf", "gold"),
                boots = str("boots", "brown"),
                accessory = str("accessory", "none"),
            )
        }
    }
}

object WardrobeCatalog {

    val skinTones = listOf(
        SwatchOption("porcelain", "Šviesi", 0.99f, 0.87f, 0.78f),
        SwatchOption("warm_light", "Šilta šviesi", 0.96f, 0.79f, 0.65f),
        SwatchOption("peach", "Persikinė", 0.91f, 0.70f, 0.54f),
        SwatchOption("honey", "Medaus", 0.79f, 0.56f, 0.39f),
        SwatchOption("caramel", "Karamelinė", 0.60f, 0.39f, 0.25f),
        SwatchOption("cocoa", "Kakavos", 0.41f, 0.25f, 0.16f),
    )

    val hairColors = listOf(
        SwatchOption("blonde", "Šviesi", 0.95f, 0.79f, 0.38f),
        SwatchOption("ginger", "Rausva", 0.82f, 0.38f, 0.17f),
        SwatchOption("chestnut", "Kaštoninė", 0.48f, 0.27f, 0.15f),
        SwatchOption("espresso", "Tamsiai ruda", 0.24f, 0.14f, 0.09f),
        SwatchOption("midnight", "Juoda", 0.12f, 0.12f, 0.15f),
        SwatchOption("frost", "Sniego balta", 0.90f, 0.93f, 0.98f),
    )

    val hairStyles = listOf(
        StyleOption("short", "hair_short", "Trumpi", 0, Color(0xFF7B4828)),
        StyleOption("bob", "hair_bob", "Kare", 0, Color(0xFF8C5330)),
        StyleOption("bun", "hair_bun", "Kuodukas", 0, Color(0xFF6B3C20)),
        StyleOption("pigtails", "hair_pigtails", "Kasytės", 25, Color(0xFF9C5E36)),
        StyleOption("long", "hair_long", "Ilgi", 25, Color(0xFF5D341B)),
    )

    val hats = listOf(
        StyleOption("none", "hat_none", "Be kepurės", 0, Color(0xFFE6DDD0)),
        StyleOption("santa", "hat_santa", "Senelio", 0, Color(0xFFC83A32), Color(0xFFFFFCF7)),
        StyleOption("beanie", "hat_beanie", "Megzta", 0, Color(0xFF2C7A7B), Color(0xFFF6D55C)),
        StyleOption("elf", "hat_elf", "Nykštuko", 40, Color(0xFF2C6E49), Color(0xFFE8A317)),
        StyleOption("earmuffs", "hat_earmuffs", "Ausinės", 45, Color(0xFFD96B8A), Color(0xFFFFF7F0)),
        StyleOption("reindeer", "hat_reindeer", "Elnio ragai", 65, Color(0xFF7A4B2A), Color(0xFFC83A32)),
        StyleOption("crown", "hat_crown", "Sniego karūna", 90, Color(0xFF7EC8E3), Color(0xFFFFE57F)),
        StyleOption("top_hat", "hat_top_hat", "Cilindras", 55, Color(0xFF2B2D42), Color(0xFFC83A32)),
    )

    val topStyles = listOf(
        StyleOption("sweater", "top_sweater", "Megztinis", 0, Color(0xFFC83A32), Color(0xFFFFF3D6)),
        StyleOption("puffer", "top_puffer", "Striukė", 0, Color(0xFF2F6F9F), Color(0xFFEAF4FB)),
        StyleOption("coat", "top_coat", "Šiltas paltas", 35, Color(0xFF2C6E49), Color(0xFFFFF3D6)),
        StyleOption("santa_coat", "top_santa_coat", "Senelio švarkas", 60, Color(0xFFC83A32), Color(0xFFE8A317)),
        StyleOption("elf_tunic", "top_elf_tunic", "Nykštuko tunika", 50, Color(0xFF3A8659), Color(0xFFC83A32)),
    )

    val topColors = listOf(
        SwatchOption("cranberry", "Spanguolių", 0.80f, 0.21f, 0.19f),
        SwatchOption("spruce", "Eglės", 0.17f, 0.45f, 0.30f),
        SwatchOption("frost_blue", "Žiemos mėlyna", 0.22f, 0.52f, 0.78f),
        SwatchOption("honey", "Auksinė", 0.90f, 0.65f, 0.16f),
        SwatchOption("cream", "Kreminė", 0.95f, 0.91f, 0.84f),
        SwatchOption("berry", "Avietinė", 0.78f, 0.28f, 0.52f),
        SwatchOption("gingerbread", "Meduolių", 0.69f, 0.42f, 0.22f),
        SwatchOption("plum", "Slyvų", 0.42f, 0.26f, 0.56f),
    )

    val bottomStyles = listOf(
        StyleOption("pants", "bot_pants", "Kelnės", 0, Color(0xFF3B5978)),
        StyleOption("skirt", "bot_skirt", "Sijonas", 0, Color(0xFFC83A32)),
        StyleOption("overalls", "bot_overalls", "Kombinezonas", 30, Color(0xFF2F5275)),
    )

    val bottomColors = listOf(
        SwatchOption("denim", "Džinsinė", 0.23f, 0.37f, 0.54f),
        SwatchOption("charcoal", "Grafito", 0.22f, 0.24f, 0.28f),
        SwatchOption("cranberry", "Raudona", 0.75f, 0.19f, 0.18f),
        SwatchOption("spruce", "Žalia", 0.15f, 0.40f, 0.27f),
        SwatchOption("warm_brown", "Ruda", 0.46f, 0.30f, 0.19f),
        SwatchOption("snow_white", "Balta", 0.92f, 0.94f, 0.97f),
    )

    val scarves = listOf(
        StyleOption("none", "scarf_none", "Be šaliko", 0, Color(0xFFE6DDD0)),
        StyleOption("gold", "scarf_gold", "Auksinis", 0, Color(0xFFE8A317)),
        StyleOption("red", "scarf_red", "Raudonas", 0, Color(0xFFC83A32)),
        StyleOption("green", "scarf_green", "Eglės", 20, Color(0xFF2C6E49)),
        StyleOption("ice", "scarf_ice", "Ledinis", 25, Color(0xFF56B4D3)),
        StyleOption("berry", "scarf_berry", "Avietinis", 30, Color(0xFFD96B8A)),
    )

    val boots = listOf(
        StyleOption("brown", "boot_brown", "Rudi", 0, Color(0xFF6B3E26)),
        StyleOption("black", "boot_black", "Juodi Senelio", 0, Color(0xFF23252C)),
        StyleOption("fur_white", "boot_fur_white", "Kailiniai", 30, Color(0xFFF0E9DF)),
        StyleOption("elf_green", "boot_elf_green", "Nykštuko", 35, Color(0xFF2C6E49)),
        StyleOption("red_festive", "boot_red", "Raudoni", 30, Color(0xFFB52B27)),
    )

    val accessories = listOf(
        StyleOption("none", "acc_none", "Be priedo", 0, Color(0xFFE6DDD0)),
        StyleOption("glasses", "acc_glasses", "Akiniai", 0, Color(0xFFE8A317)),
        StyleOption("backpack", "acc_backpack", "Dovanų maišas", 50, Color(0xFF8C3B2B), Color(0xFFE8A317)),
        StyleOption("lantern", "acc_lantern", "Žibintas", 55, Color(0xFFFFC857), Color(0xFF4A3525)),
        StyleOption("wings", "acc_wings", "Aukso sparnai", 110, Color(0xFFFFE57F), Color(0xFFFFFFFF)),
    )

    val snowmanHats = listOf(
        StyleOption("top_hat", "sm_top", "Cilindras", 0, Color(0xFF2B2D42)),
        StyleOption("santa", "sm_santa", "Senelio", 0, Color(0xFFC83A32)),
        StyleOption("beanie", "sm_beanie", "Megzta", 0, Color(0xFF2C7A7B)),
        StyleOption("bucket", "sm_bucket", "Kibirėlis", 0, Color(0xFF6C8EBF)),
    )

    val snowmanScarves = listOf(
        StyleOption("red", "sms_red", "Raudonas", 0, Color(0xFFC83A32)),
        StyleOption("green", "sms_green", "Žalias", 0, Color(0xFF2C6E49)),
        StyleOption("gold", "sms_gold", "Auksinis", 0, Color(0xFFE8A317)),
        StyleOption("ice", "sms_ice", "Mėlynas", 0, Color(0xFF56B4D3)),
    )

    val defaultUnlockedKeys: List<String> = buildList {
        (hairStyles + hats + topStyles + bottomStyles + scarves + boots + accessories)
            .filter { it.price == 0L }
            .forEach { add(it.unlockKey) }
    }

    fun skinRgb(id: String): FloatArray = findRgb(skinTones, id, 0.96f, 0.79f, 0.65f)
    fun hairRgb(id: String): FloatArray = findRgb(hairColors, id, 0.48f, 0.27f, 0.15f)
    fun topRgb(id: String): FloatArray = findRgb(topColors, id, 0.80f, 0.21f, 0.19f)
    fun bottomRgb(id: String): FloatArray = findRgb(bottomColors, id, 0.23f, 0.37f, 0.54f)

    fun scarfRgb(id: String): FloatArray = when (id) {
        "red" -> floatArrayOf(0.84f, 0.20f, 0.19f)
        "green" -> floatArrayOf(0.18f, 0.50f, 0.32f)
        "ice" -> floatArrayOf(0.36f, 0.74f, 0.88f)
        "berry" -> floatArrayOf(0.86f, 0.40f, 0.56f)
        else -> floatArrayOf(0.95f, 0.70f, 0.16f)
    }

    fun bootRgb(id: String): FloatArray = when (id) {
        "black" -> floatArrayOf(0.14f, 0.15f, 0.18f)
        "fur_white" -> floatArrayOf(0.92f, 0.89f, 0.84f)
        "elf_green" -> floatArrayOf(0.18f, 0.48f, 0.30f)
        "red_festive" -> floatArrayOf(0.76f, 0.17f, 0.16f)
        else -> floatArrayOf(0.45f, 0.26f, 0.15f)
    }

    private fun findRgb(
        list: List<SwatchOption>,
        id: String,
        dr: Float,
        dg: Float,
        db: Float,
    ): FloatArray {
        val hit = list.firstOrNull { it.id == id }
        return if (hit != null) floatArrayOf(hit.r, hit.g, hit.b) else floatArrayOf(dr, dg, db)
    }

    fun isUnlocked(option: StyleOption, unlocked: Collection<String>): Boolean =
        option.price == 0L || option.unlockKey in unlocked

    fun randomizeUnlocked(unlocked: Collection<String>, current: AvatarOutfit): AvatarOutfit {
        fun pickStyle(list: List<StyleOption>, fallback: String): String {
            val allowed = list.filter { isUnlocked(it, unlocked) }
            return if (allowed.isNotEmpty()) allowed[Random.nextInt(allowed.size)].id else fallback
        }
        return current.copy(
            hairStyle = pickStyle(hairStyles, current.hairStyle),
            hairColor = hairColors[Random.nextInt(hairColors.size)].id,
            hat = pickStyle(hats, current.hat),
            topStyle = pickStyle(topStyles, current.topStyle),
            topColor = topColors[Random.nextInt(topColors.size)].id,
            bottomStyle = pickStyle(bottomStyles, current.bottomStyle),
            bottomColor = bottomColors[Random.nextInt(bottomColors.size)].id,
            scarf = pickStyle(scarves, current.scarf),
            boots = pickStyle(boots, current.boots),
            accessory = pickStyle(accessories, current.accessory),
        )
    }
}
