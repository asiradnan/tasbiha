package com.asiradnan.tasbihcounter.data

import java.time.LocalDate

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    fun next(): ThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }

    companion object {
        fun fromStored(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

data class DhikrItem(
    val id: String,
    val name: String,
    val arabicText: String? = null,
    val targetCount: Int? = null,
    val isBuiltIn: Boolean = false
)

object BuiltInDhikr {
    const val GENERAL_ID = "general"
    const val SUBHANALLAH_ID = "subhanallah"
    const val ALHAMDULILLAH_ID = "alhamdulillah"
    const val ALLAHUAKBAR_ID = "allahuakbar"

    val list: List<DhikrItem> = listOf(
        DhikrItem(
            id = GENERAL_ID,
            name = "General",
            arabicText = null,
            targetCount = null,
            isBuiltIn = true
        ),
        DhikrItem(
            id = SUBHANALLAH_ID,
            name = "SubhanAllah - Glory be to Allah",
            arabicText = "سُبْحَانَ ٱللَّٰهِ",
            targetCount = 33,
            isBuiltIn = true
        ),
        DhikrItem(
            id = ALHAMDULILLAH_ID,
            name = "Alhamdulillah - Praise be to Allah",
            arabicText = "ٱلْحَمْدُ لِلَّٰهِ",
            targetCount = 33,
            isBuiltIn = true
        ),
        DhikrItem(
            id = ALLAHUAKBAR_ID,
            name = "AllahuAkbar - Allah is the Greatest",
            arabicText = "ٱللَّٰهُ أَكْبَرُ",
            targetCount = 33,
            isBuiltIn = true
        )
    )
}

data class DailyHistoryEntry(
    val dateIso: String,
    val count: Int
)

data class TasbihPreferences(
    val selectedDhikrId: String = BuiltInDhikr.GENERAL_ID,
    val customDhikrs: List<DhikrItem> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val dailyHistory: Map<String, Int> = emptyMap(),
    val lifetimeTotal: Long = 0L,
    val leftHandEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val volumeKeyCountEnabled: Boolean = false,
    val keepScreenOnEnabled: Boolean = false
) {
    val allDhikrs: List<DhikrItem>
        get() = BuiltInDhikr.list + customDhikrs

    val selectedDhikr: DhikrItem
        get() = allDhikrs.firstOrNull { it.id == selectedDhikrId } ?: BuiltInDhikr.list.first()

    fun todayTotal(todayIso: String = LocalDate.now().toString()): Int =
        dailyHistory[todayIso] ?: 0
}

/**
 * Pure-Kotlin escaped line codec (no external serialization library needed).
 */
internal object StorageCodec {
    fun escape(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '|' -> append("\\p")
                '\n' -> append("\\n")
                else -> append(ch)
            }
        }
    }

    fun unescape(value: String): String = buildString(value.length) {
        var i = 0
        while (i < value.length) {
            if (value[i] == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> append('\\')
                    'p' -> append('|')
                    'n' -> append('\n')
                    else -> append(value[i + 1])
                }
                i += 2
            } else {
                append(value[i])
                i++
            }
        }
    }

    fun encodeCustomDhikrs(items: List<DhikrItem>): String =
        items.joinToString("\n") { item ->
            listOf(
                escape(item.id),
                escape(item.name),
                escape(item.arabicText.orEmpty()),
                item.targetCount?.toString().orEmpty()
            ).joinToString("|")
        }

    fun decodeCustomDhikrs(raw: String?): List<DhikrItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 4) return@mapNotNull null
                val id = unescape(parts[0])
                val name = unescape(parts[1])
                if (id.isBlank() || name.isBlank()) return@mapNotNull null
                val arabic = unescape(parts[2]).takeIf { it.isNotBlank() }
                val target = parts[3].toIntOrNull()?.takeIf { it > 0 }
                DhikrItem(
                    id = id,
                    name = name,
                    arabicText = arabic,
                    targetCount = target,
                    isBuiltIn = false
                )
            }
            .toList()
    }

    fun encodeDailyHistory(history: Map<String, Int>): String =
        history.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.key }
            .take(30)
            .joinToString("\n") { (date, count) -> "$date|$count" }

    fun decodeDailyHistory(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, Int>()
        raw.lineSequence()
            .filter { it.isNotBlank() }
            .forEach { line ->
                val parts = line.split("|")
                if (parts.size == 2) {
                    val count = parts[1].toIntOrNull()
                    if (count != null && count > 0) {
                        result[parts[0]] = count
                    }
                }
            }
        return result
    }
}
