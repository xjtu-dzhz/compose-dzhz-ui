package io.github.dzhz.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

/**
 * 控件自带的每一句话，包括只有读屏软件念的。默认中文；应用在最外面放一份 [LocalUiWords] 就整张换掉，
 * 换其中几句用 [copy]。日期怎么写在 [dates] 里。
 */
@Immutable
data class UiWords(
    val ok: String = "确定",
    val cancel: String = "取消",
    val delete: String = "删除",
    val back: String = "返回",
    val more: String = "更多",
    val undo: String = "撤销",
    val retry: String = "重试",
    val refresh: String = "刷新",
    val search: String = "搜索",
    val clear: String = "清除",
    val copyText: String = "复制",
    val loading: String = "正在加载…",
    val submitting: String = "正在提交",
    val inProgress: String = "正在进行",
    val processing: String = "处理中…",
    val done: String = "已完成",
    val applying: String = "正在设置",
    val selected: String = "已选",
    val dismissTip: String = "不再提示",
    val dialog: String = "对话框",
    val sheet: String = "弹层",
    val haptics: String = "触感反馈",
    val letterIndex: String = "字母索引",
    val showPassword: String = "显示密码",
    val hidePassword: String = "隐藏密码",
    val otherOption: String = "其他",
    val writeOption: String = "写下你的选项",
    val cropHint: String = "拖动调整位置，双指或滑块缩放",
    val refreshing: String = "正在刷新…",
    val upToDate: String = "都是最新的了",
    val updated: String = "更新完成",
    val enter: String = "进入",
    val tapToEnter: String = "轻触进入",
    val reveal: String = "显示",
    /** 把露出来的号码再遮上。 */
    val cover: String = "遮住",
    val send: String = "发送",
    val stop: String = "停止",
    val regenerate: String = "重新生成",
    val adjust: String = "调整",
    val finish: String = "完成",
    val expanded: String = "已展开",
    val collapsed: String = "已收起",
    /** 场次、座位被别人占了，读屏念的。 */
    val taken: String = "已约满",
    val save: String = "保存",
    val close: String = "关闭",
    val reload: String = "重新加载",
    val moreColors: String = "更多颜色",
    val auto: String = "自动",
    /** 「自动」那颗圆点上写的一个字。 */
    val autoMark: String = "自",
    val penWidth: String = "笔宽",
    val redo: String = "重做",
    val expandSheet: String = "展开面板",
    val like: String = "赞",
    val liked: String = "赞过",
    val holdToTalk: String = "按住说话",
    val listening: String = "正在听，上滑取消",
    val letGoToCancel: String = "松手取消",
    val transcribing: String = "正在转成文字",
    val moveUp: String = "上移",
    val moveDown: String = "下移",
    val unreadOne: String = "未读",
    val unread: (count: Int) -> String = { "$it 条未读" },
    /** 周表：第一节之前、末节之后、全天。 */
    val early: String = "早间",
    val late: String = "夜间",
    val allDay: String = "全天",
    /** 某样东西被遮住了，读屏念的。 */
    val hidden: (what: String) -> String = { "$it，已隐藏" },
    val swatch: (hex: String) -> String = { "常用色 $it" },
    val page: (index: Int, count: Int) -> String = { index, count -> "第 $index 页，共 $count 页" },
    /** 撤销条上「删除 3 项」后面那截，前面自带间隔。 */
    val items: (count: Int) -> String = { " $it 项" },
    /** 「还有 3 件」：点开看全部。 */
    val andMore: (count: Int) -> String = { "还有 $it 件" },
    /** 徽章：有几条。 */
    val entries: (count: Int) -> String = { "$it 条" },
    val dates: DateWords = DateWords.Chinese,
    val board: BoardWords = BoardWords(),
    val seat: SeatWords = SeatWords(),
    val video: VideoWords = VideoWords(),
    val resetOverview: String = "恢复全貌",
    /** 取色里选色相的那一条，读屏念的。 */
    val hue: String = "色相",
    val translation: TranslationWords = TranslationWords(),
) {
    companion object {
        val Chinese = UiWords()

        val English = UiWords(
            resetOverview = "Reset view", hue = "Hue",
            translation = TranslationWords(
                translate = "Translate", translating = "Translating…", failed = "Translation failed",
                showOriginal = "Show original", showTranslation = "Show translation",
                source = { "Translated by $it" },
            ),
            ok = "OK", cancel = "Cancel", delete = "Delete", back = "Back", more = "More", undo = "Undo", retry = "Retry", refresh = "Refresh",
            search = "Search", clear = "Clear", copyText = "Copy", loading = "Loading…", submitting = "Submitting", inProgress = "In progress",
            processing = "Processing…", done = "Done", applying = "Applying", selected = "Selected", dismissTip = "Dismiss",
            dialog = "Dialog", sheet = "Sheet", haptics = "Haptic feedback", letterIndex = "Letter index",
            showPassword = "Show password", hidePassword = "Hide password", otherOption = "Other", writeOption = "Write your own",
            cropHint = "Drag to move, pinch or slide to zoom",
            refreshing = "Refreshing…", upToDate = "Up to date", updated = "Updated",
            enter = "Enter", tapToEnter = "Tap to enter", reveal = "Show", cover = "Hide", send = "Send", stop = "Stop", regenerate = "Regenerate", adjust = "Adjust", finish = "Done", expanded = "Expanded", collapsed = "Collapsed", taken = "Taken", save = "Save", close = "Close", reload = "Reload", moreColors = "More colors", auto = "Auto", autoMark = "A", penWidth = "Pen width", redo = "Redo", expandSheet = "Expand", like = "Like", liked = "Liked", holdToTalk = "Hold to talk", listening = "Listening. Slide up to cancel", letGoToCancel = "Release to cancel", transcribing = "Transcribing", moveUp = "Move up", moveDown = "Move down", unreadOne = "Unread", unread = { "$it unread" }, early = "Early", late = "Late", allDay = "All day", hidden = { "$it, hidden" }, swatch = { "Color $it" },
            page = { index, count -> "Page $index of $count" }, items = { " ($it)" }, andMore = { "$it more" }, entries = { "$it" }, dates = DateWords.English,
            board = BoardWords("Add a card", "Add a card to this group", "Delete this group", "Group name", "New group", { "Remove $it" }, "Untitled group", "Edit layout", "Layout settings", "Save layout",
                { title, count -> "\"$title\" and its $count cards will be deleted. This cannot be undone." },
                { titles, into -> titles.joinToString(", ") + " will be kept and moved to \"$into\"." }),
            seat = SeatWords("Free", "Occupied", "Yours", "Yours, not checked in", "Yours, away", "Saved"),
            video = VideoWords("Play", "Pause", { "Back $it seconds" }, { "Forward $it seconds" }, "Position", { at, whole -> "$at of $whole" }, "Speed", "Live", "Show controls", "Hide controls"),
        )
    }
}

/** 动态内容的翻译操作与状态提示。 */
@Immutable
data class TranslationWords(
    val translate: String = "翻译",
    val translating: String = "正在翻译…",
    val failed: String = "翻译失败",
    val showOriginal: String = "查看原文",
    val showTranslation: String = "查看译文",
    val source: (String) -> String = { "由${it}翻译" },
)

/** 卡片板编辑时的话。 */
@Immutable
data class BoardWords(
    /** 空组里那一块。 */
    val addTile: String = "点击添加功能",
    val addTileHere: String = "往这一组添加功能",
    val removeGroup: String = "删除这一组",
    val groupName: String = "添加组名",
    val newGroup: String = "新建分组",
    val remove: (title: String) -> String = { "移除$it" },
    val untitled: String = "未命名分组",
    val editing: String = "编辑布局",
    val settings: String = "布局设置",
    val saveLayout: String = "保存布局",
    val removeGroupNote: (title: String, count: Int) -> String = { title, count -> "「$title」和里面的 $count 个组件将被一并删除，删除后无法恢复。" },
    /** 只在这一组有卡的那几个功能会留一张，挪到另一组。 */
    val keptNote: (titles: List<String>, into: String) -> String = { titles, into -> titles.joinToString("、") { "「$it」" } + "只在这组有卡，会各留一张，移到「$into」。" },
)

/** 座位的几种情况，读屏念的。 */
@Immutable
data class SeatWords(
    val free: String = "空着",
    val taken: String = "有人",
    val mine: String = "我的座位",
    val booked: String = "我的座位，还没签到",
    val away: String = "我的座位，暂离",
    val favorite: String = "已收藏",
)

/** 视频控制层。 */
@Immutable
data class VideoWords(
    val play: String = "播放",
    val pause: String = "暂停",
    val skipBack: (seconds: Int) -> String = { "快退 $it 秒" },
    val skipAhead: (seconds: Int) -> String = { "快进 $it 秒" },
    val progress: String = "播放进度",
    val progressOf: (at: String, whole: String) -> String = { at, whole -> "$at，共 $whole" },
    val speed: String = "倍速",
    val live: String = "直播",
    val showControls: String = "显示控制",
    val hideControls: String = "收起控制",
)

/** 月历上的日期怎么写。整句给出来，各语言自己排年月日的先后。 */
@Immutable
interface DateWords {
    val pick: String
    val pickMonth: String
    val today: String
    val previousMonth: String
    val nextMonth: String
    val previousYear: String
    val nextYear: String

    /** 表头那一行，周一在前。 */
    val weekdays: List<String>
    fun year(year: Int): String
    fun month(month: Month): String
    fun yearMonth(month: YearMonth): String

    /** 大字：选中的那天。 */
    fun day(date: LocalDate): String

    /** 大字下面一行：周几、离今天 [away] 天；不在今年时带上年份。 */
    fun detail(date: LocalDate, away: Int, sameYear: Boolean): String

    /** 读屏念一格。 */
    fun spoken(date: LocalDate, isToday: Boolean): String

    object Chinese : DateWords {
        override val pick = "选择日期"
        override val pickMonth = "选择年月"
        override val today = "今天"
        override val previousMonth = "上个月"
        override val nextMonth = "下个月"
        override val previousYear = "上一年"
        override val nextYear = "下一年"
        override val weekdays = listOf("一", "二", "三", "四", "五", "六", "日")
        override fun year(year: Int) = "${year}年"
        override fun month(month: Month) = "${month.number}月"
        override fun yearMonth(month: YearMonth) = "${month.year}年${month.month.number}月"
        override fun day(date: LocalDate) = "${date.month.number}月${date.day}日"
        override fun detail(date: LocalDate, away: Int, sameYear: Boolean): String {
            val distance = when (away) {
                0 -> "今天"
                1 -> "明天"
                2 -> "后天"
                -1 -> "昨天"
                -2 -> "前天"
                else -> if (away > 0) "$away 天后" else "${-away} 天前"
            }
            return (if (sameYear) "" else "${date.year}年 · ") + "周${weekdays[date.dayOfWeek.isoDayNumber - 1]} · $distance"
        }
        override fun spoken(date: LocalDate, isToday: Boolean) =
            "${day(date)} 周${weekdays[date.dayOfWeek.isoDayNumber - 1]}" + if (isToday) "，今天" else ""
    }

    object English : DateWords {
        private val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        private val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        private fun name(month: Month) = months[month.number - 1]
        override val pick = "Pick a date"
        override val pickMonth = "Pick a month"
        override val today = "Today"
        override val previousMonth = "Previous month"
        override val nextMonth = "Next month"
        override val previousYear = "Previous year"
        override val nextYear = "Next year"
        override val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
        override fun year(year: Int) = "$year"
        override fun month(month: Month) = name(month).take(3)
        override fun yearMonth(month: YearMonth) = "${name(month.month)} ${month.year}"
        override fun day(date: LocalDate) = "${name(date.month).take(3)} ${date.day}"
        override fun detail(date: LocalDate, away: Int, sameYear: Boolean): String {
            val distance = when (away) {
                0 -> "Today"
                1 -> "Tomorrow"
                -1 -> "Yesterday"
                else -> if (away > 0) "in $away days" else "${-away} days ago"
            }
            return days[date.dayOfWeek.isoDayNumber - 1] + (if (sameYear) "" else ", ${date.year}") + " · $distance"
        }
        override fun spoken(date: LocalDate, isToday: Boolean) =
            "${days[date.dayOfWeek.isoDayNumber - 1]}, ${name(date.month)} ${date.day}" + if (isToday) ", today" else ""
    }
}

/** 此刻用的那张词表。 */
val LocalUiWords = staticCompositionLocalOf { UiWords.Chinese }
