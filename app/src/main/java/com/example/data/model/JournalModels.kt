package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class TaskCategory(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accentColor: Color,
    val softBgColor: Color,
) {
    STUDY(
        id = "study",
        label = "学习",
        icon = Icons.Rounded.EditNote,
        accentColor = Color(0xFF2F7CF6),
        softBgColor = Color(0xFFEAF2FF),
    ),
    READING(
        id = "reading",
        label = "阅读",
        icon = Icons.Rounded.AutoStories,
        accentColor = Color(0xFF10A37F),
        softBgColor = Color(0xFFE6F7F2),
    ),
    SPORT(
        id = "sport",
        label = "运动",
        icon = Icons.Rounded.DirectionsRun,
        accentColor = Color(0xFFFF7A3D),
        softBgColor = Color(0xFFFFF0E6),
    ),
    LIFE(
        id = "life",
        label = "生活",
        icon = Icons.Rounded.WbSunny,
        accentColor = Color(0xFF8B5CF6),
        softBgColor = Color(0xFFF3EEFF),
    ),
    HOBBY(
        id = "hobby",
        label = "兴趣",
        icon = Icons.Rounded.Palette,
        accentColor = Color(0xFFEC4899),
        softBgColor = Color(0xFFFCECF4),
    );

    companion object {
        fun fromId(id: String): TaskCategory = entries.firstOrNull { it.id == id } ?: STUDY
    }
}

enum class MoodType(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
) {
    HAPPY("happy", "开心", Icons.Rounded.SentimentVerySatisfied, Color(0xFFFFA726)),
    FOCUSED("focused", "专注", Icons.Rounded.Psychology, Color(0xFF2FA8A4)),
    PROUD("proud", "成就感", Icons.Rounded.Favorite, Color(0xFFEC4899)),
    ENERGETIC("energetic", "元气", Icons.Rounded.LocalFireDepartment, Color(0xFFFF7A3D)),
    CALM("calm", "平静", Icons.Rounded.Mood, Color(0xFF6366F1));

    companion object {
        fun fromId(id: String): MoodType = entries.firstOrNull { it.id == id } ?: HAPPY
    }
}

enum class PlanTimeSlot(
    val id: String,
    val label: String,
    val sortOrder: Int,
) {
    MORNING("morning", "晨间", 0),
    AFTERNOON("afternoon", "午后", 1),
    EVENING("evening", "晚间", 2),
    ANYTIME("anytime", "全天", 3);

    companion object {
        fun fromId(id: String): PlanTimeSlot = entries.firstOrNull { it.id == id } ?: ANYTIME
    }
}

enum class PlanRepeatRule(
    val id: String,
    val label: String,
    val shortBadge: String,
) {
    TODAY_ONLY("today", "仅今天", "仅今日"),
    DAILY("daily", "每天重复", "每天"),
    WEEKDAYS("weekdays", "工作日 (周一至五)", "工作日"),
    WEEKENDS("weekends", "周末 (周六至日)", "周末");

    companion object {
        fun fromId(id: String): PlanRepeatRule = entries.firstOrNull { it.id == id } ?: DAILY
    }
}

data class DailyQuote(
    val text: String,
    val author: String,
)

object QuoteBank {
    val quotes = listOf(
        DailyQuote("每天进步一点点，未来的你一定会感谢今天努力的自己。", "元气小贴士"),
        DailyQuote("把大目标拆成小打卡，坚持就会变得超轻松。", "元气小贴士"),
        DailyQuote("每一次认真完成的小事，都是发光的勋章。", "元气小贴士"),
        DailyQuote("读书让视野更开阔，运动让身体更有力量。", "元气小贴士"),
        DailyQuote("别怕慢，只要每天都在往前走，就一定能到达。", "元气小贴士"),
        DailyQuote("今天的专注，会变成明天脸上的自信笑容。", "元气小贴士"),
        DailyQuote("好习惯就像种下一颗种子，用心浇水终会开花。", "元气小贴士"),
        DailyQuote("记录下来不是为了炫耀，而是看见自己有多棒。", "元气小贴士"),
        DailyQuote("先开始五分钟，你会发现其实没那么难。", "元气小贴士"),
        DailyQuote("保持好奇心，保持好心情，今天也要全力以赴！", "元气小贴士"),
        DailyQuote("早睡早起身体好，精力满满效率高。", "元气小贴士"),
        DailyQuote("错误是成长的台阶，认真改过来就是大赢家。", "元气小贴士"),
    )

    fun quoteForDay(dayOfYear: Int, offset: Int = 0): DailyQuote {
        val index = Math.floorMod(dayOfYear + offset, quotes.size)
        return quotes[index]
    }
}

data class StudentLevel(
    val title: String,
    val minPoints: Int,
    val nextPoints: Int?,
    val nextTitle: String?,
)

object LevelSystem {
    private val tiers = listOf(
        0 to "元气萌芽",
        5 to "阳光小将",
        15 to "自律达人",
        30 to "闪光之星",
        60 to "打卡队长",
        100 to "元气传奇",
    )

    fun resolve(points: Int): StudentLevel {
        var currentIndex = 0
        for (i in tiers.indices) {
            if (points >= tiers[i].first) {
                currentIndex = i
            }
        }
        val current = tiers[currentIndex]
        val next = tiers.getOrNull(currentIndex + 1)
        return StudentLevel(
            title = current.second,
            minPoints = current.first,
            nextPoints = next?.first,
            nextTitle = next?.second,
        )
    }

    fun progressToNext(points: Int): Float {
        val level = resolve(points)
        val next = level.nextPoints ?: return 1f
        val span = (next - level.minPoints).coerceAtLeast(1)
        return ((points - level.minPoints).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

data class PlanTemplate(
    val title: String,
    val category: TaskCategory,
    val timeSlot: PlanTimeSlot,
    val repeatRule: PlanRepeatRule,
    val note: String,
)

object StarterPlanTemplates {
    val templates = listOf(
        PlanTemplate("晨读或背诵15分钟", TaskCategory.STUDY, PlanTimeSlot.MORNING, PlanRepeatRule.WEEKDAYS, "声音洪亮，记住核心内容"),
        PlanTemplate("认真完成当日作业", TaskCategory.STUDY, PlanTimeSlot.AFTERNOON, PlanRepeatRule.WEEKDAYS, "书写工整，先复习再动笔"),
        PlanTemplate("课外阅读20分钟", TaskCategory.READING, PlanTimeSlot.EVENING, PlanRepeatRule.DAILY, "读完记下1个喜欢的词句"),
        PlanTemplate("跳绳或运动30分钟", TaskCategory.SPORT, PlanTimeSlot.AFTERNOON, PlanRepeatRule.DAILY, "记得热身和补充水分"),
        PlanTemplate("整理书包和书桌", TaskCategory.LIFE, PlanTimeSlot.EVENING, PlanRepeatRule.DAILY, "物品归位，明天更省心"),
        PlanTemplate("练字或兴趣练习", TaskCategory.HOBBY, PlanTimeSlot.ANYTIME, PlanRepeatRule.WEEKENDS, "享受安静专注的时光"),
    )
}

data class JournalStats(
    val totalPoints: Int = 0,
    val totalDays: Int = 0,
    val currentStreak: Int = 0,
    val todayCompletedPlans: Int = 0,
    val todayTotalPlans: Int = 0,
) {
    val todayRatePercent: Int
        get() = if (todayTotalPlans == 0) 0 else ((todayCompletedPlans * 100f) / todayTotalPlans).toInt()
}
