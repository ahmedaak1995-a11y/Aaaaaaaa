package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DhikrCategory(val arabicLabel: String) {
    ISTIGHFAR("الاستغفار"),
    ZAHRA("تسبيحة الزهراء"),
    SALAWAT("الصلوات"),
    ZIARA("الأدعية والزيارات"),
    CUSTOM("أذكاري الخاصة");

    companion object {
        fun fromRaw(raw: String?): DhikrCategory {
            return entries.firstOrNull { it.name == raw } ?: CUSTOM
        }
    }
}

enum class BeadSoundProfile(val key: String, val arabicLabel: String, val subtitle: String) {
    FEROZA("feroza", "فيروز نجفي", "نقرة حجر الفيروز الأصلي"),
    WOOD("wood", "خشب العود", "صوت خشبي دافئ وهادئ"),
    SILENT("silent", "صامت (اهتزاز فقط)", "تسبيح صامت مع نبض خفيف");

    companion object {
        fun fromKey(key: String?): BeadSoundProfile {
            return entries.firstOrNull { it.key == key } ?: FEROZA
        }
    }
}

enum class BeadMaterialStyle(val key: String, val arabicLabel: String) {
    FEROZA_TURQUOISE("feroza", "فيروز نجفي"),
    AMBER_KAHRAMAN("kahraman", "كهرمان ذهبي"),
    ONYX_GOLD("onyx", "عقيق يماني"),
    PEARL_GLASS("pearl", "لؤلؤ زجاجي");

    companion object {
        fun fromKey(key: String?): BeadMaterialStyle {
            return entries.firstOrNull { it.key == key } ?: FEROZA_TURQUOISE
        }
    }
}

enum class AmbientSoundscape(val key: String, val arabicLabel: String, val subtitle: String) {
    SHRINE_HIJAZ("hijaz", "ناي الحرم (حجاز)", "أجواء روحانية هادئة في صحن النجف"),
    KARBALA_SABA("saba", "عود كربلاء (صبا)", "سكينة ليلة الجمعة والزيارة"),
    FAJR_DAWN("fajr", "نسيم الفجر والنافورة", "خرير ماء الصحن وإشراقة الدعاء"),
    SANCTUARY_RAIN("rain", "مطر الرحمة", "صوت المطر الدافئ في الصحن الشريف");

    companion object {
        fun fromKey(key: String?): AmbientSoundscape {
            return entries.firstOrNull { it.key == key } ?: SHRINE_HIJAZ
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserStatsProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "ضيف الرحمن",
    val totalIstighfar: Long = 0L,
    val totalSalawat: Long = 0L,
    val totalTasbih: Long = 0L,
    val currentStreak: Long = 1L,
    val dailyGoal: Long = 300L,
    val preferredSound: String = BeadSoundProfile.FEROZA.key,
    val ambientEnabled: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DhikrEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = DhikrCategory.ISTIGHFAR.name,
    val targetCount: Long = 33L,
    val currentCount: Long = 0L,
    val totalCompletedCount: Long = 0L,
    val cyclesCompleted: Long = 0L,
    val preset: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: DhikrCategory
        get() = DhikrCategory.fromRaw(category)

    val isZahraSpecial: Boolean
        get() = id == PresetDhikrCatalog.ID_TASBIH_ZAHRA
}

@Keep
@IgnoreExtraProperties
data class DailyDhikrLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val istighfarCount: Long = 0L,
    val salawatCount: Long = 0L,
    val totalCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface SessionMode {
    data class Authenticated(
        val uid: String,
        val displayName: String,
        val email: String?
    ) : SessionMode

    data object Guest : SessionMode
}

object PresetDhikrCatalog {
    const val ID_ISTIGHFAR_100 = "preset_istighfar_100"
    const val ID_TASBIH_ZAHRA = "preset_tasbih_zahra"
    const val ID_SALAWAT_100 = "preset_salawat_100"
    const val ID_ISTIGHFAR_70 = "preset_istighfar_70"
    const val ID_DUA_FARAJ = "preset_dua_faraj"
    const val ID_SALAM_HUSSEIN = "preset_salam_hussein"
    const val ID_NIDA_ALI = "preset_nida_ali"

    fun defaultPresets(userId: String): List<DhikrEntry> = listOf(
        DhikrEntry(
            id = ID_ISTIGHFAR_100,
            userId = userId,
            title = "أستغفر الله ربي وأتوب إليه",
            subtitle = "ورد الاستغفار اليومي • لمغفرة الذنوب وسعة الرزق",
            category = DhikrCategory.ISTIGHFAR.name,
            targetCount = 100L,
            currentCount = 0L,
            totalCompletedCount = 0L,
            cyclesCompleted = 0L,
            preset = true,
            sortOrder = 0L
        ),
        DhikrEntry(
            id = ID_TASBIH_ZAHRA,
            userId = userId,
            title = "تسبيحة السيدة الزهراء (عليها السلام)",
            subtitle = "٣٤ الله أكبر • ٣٣ الحمد لله • ٣٣ سبحان الله",
            category = DhikrCategory.ZAHRA.name,
            targetCount = 100L,
            currentCount = 0L,
            totalCompletedCount = 0L,
            cyclesCompleted = 0L,
            preset = true,
            sortOrder = 1L
        ),
        DhikrEntry(
            id = ID_SALAWAT_100,
            userId = userId,
            title = "اللهم صلِّ على محمد وآل محمد",
            subtitle = "أفضل الأعمال لرفع الدرجات وقضاء الحوائج",
            category = DhikrCategory.SALAWAT.name,
            targetCount = 100L,
            currentCount = 0L,
            totalCompletedCount = 0L,
            cyclesCompleted = 0L,
            preset = true,
            sortOrder = 2L
        ),
        DhikrEntry(
            id = ID_ISTIGHFAR_70,
            userId = userId,
            title = "أستغفر الله العظيم الذي لا إله إلا هو الحي القيوم وأتوب إليه",
            subtitle = "الاستغفار السبعيني المروي عن أهل البيت (عليهم السلام)",
            category = DhikrCategory.ISTIGHFAR.name,
            targetCount = 70L,
            currentCount = 0L,
            totalCompletedCount = 0L,
            cyclesCompleted = 0L,
            preset = true,
            sortOrder = 3L
        ),
        DhikrEntry(
            id = ID_DUA_FARAJ,
            userId = userId,
            title = "اللهم كن لوليك الحجة بن الحسن صلواتك عليه وعلى آبائه",
            subtitle = "دعاء الفرج وتعجيل ظهور الإمام المهدي (عجل الله فرجه)",
            category = DhikrCategory.ZIARA.name,
            targetCount = 33L,
            currentCount = 0L,
            totalCompletedCount = 0L,
            cyclesCompleted = 0L,
            preset = true,
            sortOrder = 4L
        ),
        DhikrEntry(
            id = ID_SALAM_HUSSEIN,
            userId = userId,
            title = "السلام عليك يا أبا عبد الله الحسين",
            subtitle = "نداء الولاء والزيارة القلبية لسيد الشهداء (عليه السلام)",
            category = DhikrCategory.ZIARA.name,
            targetCount = 100L,
            currentCount = 0L,
            totalCompletedCount = 0L,
            cyclesCompleted = 0L,
            preset = true,
            sortOrder = 5L
        ),
        DhikrEntry(
            id = ID_NIDA_ALI,
            userId = userId,
            title = "يا علي يا أمير المؤمنين أدركني",
            subtitle = "بعدد اسم علي (١١٠) للتوسل والفرج",
            category = DhikrCategory.ZIARA.name,
            targetCount = 110L,
            currentCount = 0L,
            totalCompletedCount = 0L,
            cyclesCompleted = 0L,
            preset = true,
            sortOrder = 6L
        )
    )

    /**
     * For Tasbih al-Zahra (100 beads), returns the exact sub-phase phrase and phase count:
     * 0..33 (34x): الله أكبر
     * 34..66 (33x): الحمد لله
     * 67..99 (33x): سبحان الله
     */
    fun zahraPhaseInfo(currentCount: Long): Triple<String, Int, Int> {
        val count = currentCount.toInt().coerceIn(0, 99)
        return when {
            count < 34 -> Triple("اللهُ أَكْبَرُ", count + 1, 34)
            count < 67 -> Triple("الْحَمْدُ لِلَّهِ", count - 34 + 1, 33)
            else -> Triple("سُبْحَانَ اللَّهِ", count - 67 + 1, 33)
        }
    }
}
