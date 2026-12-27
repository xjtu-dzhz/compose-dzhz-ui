package io.github.dzhz.ui.controls

import androidx.compose.ui.geometry.Offset

/** 现成的一套。用到哪个才创建哪个。 */
object SoftIcons {
    private fun soft(name: String, vararg parts: IconPart, autoMirror: Boolean = false) = SoftIcon(name, parts.asList(), autoMirror)

    /** 添加。 */
    val Add by lazy { soft("Add", IconPart(line = "M12 5.5V18.5M5.5 12H18.5", motion = IconMotion(spin = 0.25f))) }
    /** 横屏。 */
    val Rotate by lazy {
        soft(
            "Rotate",
            IconPart(body = "M4 13.6C4 12.1 5.2 10.9 6.7 10.9H17.3C18.8 10.9 20 12.1 20 13.6V17.1C20 18.6 18.8 19.8 17.3 19.8H6.7C5.2 19.8 4 18.6 4 17.1Z", motion = IconMotion(tilt = 24f, pivot = Offset(12f, 15.3f))),
            IconPart(line = "M6.6 7.4C7.8 5.5 9.8 4.4 12 4.4C14.3 4.4 16.4 5.6 17.6 7.5M17.9 4.2V7.7H14.4", redraw = true),
        )
    }
    /** 向右。 */
    val ArrowRight by lazy { soft("ArrowRight", IconPart(line = "M9.6 6.4L15.2 12L9.6 17.6", motion = IconMotion(hop = Offset(2.4f, 0f))), autoMirror = true) }
    /** 向上。 */
    val ArrowUp by lazy { soft("ArrowUp", IconPart(line = "M12 18.8V5.4M6.4 10.8L12 5.2L17.6 10.8", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(0f, -24f)))) }
    /** 提醒。 */
    val Bell by lazy {
        soft(
            "Bell",
            IconPart(body = "M12 4C8.7 4 6.6 6.4 6.6 9.4V12.6L5.2 15.2C4.8 16 5.3 16.9 6.2 16.9H17.8C18.7 16.9 19.2 16 18.8 15.2L17.4 12.6V9.4C17.4 6.4 15.3 4 12 4Z", motion = IconMotion(swing = 22f, pivot = Offset(12f, 4f), times = 2)),
            IconPart(dot = "M13.8 20.3A1.8 1.8 0 1 1 10.2 20.3A1.8 1.8 0 1 1 13.8 20.3Z", motion = IconMotion(swing = 9.5f, pivot = Offset(12f, 4f), times = 2)),
        )
    }
    /** 图片失效。 */
    val Broken by lazy {
        soft(
            "Broken",
            IconPart(body = "M4.2 8.4C4.2 6.1 5.9 4.4 8.2 4.4H15.8C18.1 4.4 19.8 6.1 19.8 8.4V15.6C19.8 17.9 18.1 19.6 15.8 19.6H8.2C5.9 19.6 4.2 17.9 4.2 15.6Z"),
            IconPart(line = "M12.9 4.6L10.7 9.2L13.5 12.2L10.9 15.6L12.5 19.4", inside = true, redraw = true),
        )
    }
    /** 日程。 */
    val Calendar by lazy {
        soft(
            "Calendar",
            IconPart(body = "M4.2 9.2C4.2 7.2 5.7 5.8 7.6 5.8H16.4C18.3 5.8 19.8 7.2 19.8 9.2V16.4C19.8 18.3 18.3 19.8 16.4 19.8H7.6C5.7 19.8 4.2 18.3 4.2 16.4Z", line = "M8.4 3.9V7.4M15.6 3.9V7.4M4.6 11H19.4M8.4 15.4V15.45M12 15.4V15.45M15.6 15.4V15.45"),
            IconPart(dot = "M17.3 15.4A1.7 1.7 0 1 1 13.9 15.4A1.7 1.7 0 1 1 17.3 15.4Z", inside = true, motion = IconMotion(from = Offset(-3.6f, 0f))),
        )
    }
    /** 对勾。 */
    val Check by lazy { soft("Check", IconPart(line = "M5.4 12.6L10 17.1L18.8 7.4", redraw = true)) }
    /** 关闭。 */
    val Close by lazy { soft("Close", IconPart(line = "M6.6 6.6L17.4 17.4M17.4 6.6L6.6 17.4", motion = IconMotion(spin = 0.25f))) }
    /** 备份。 */
    val Cloud by lazy {
        soft(
            "Cloud",
            IconPart(body = "M7.6 18.6C5.4 18.6 3.7 16.9 3.7 14.8C3.7 12.9 5.1 11.3 6.9 11C7.3 8 9.6 5.8 12.5 5.8C15.3 5.8 17.5 7.7 18 10.4C19.5 10.9 20.4 12.4 20.4 14.1C20.4 16.6 18.5 18.6 16.1 18.6Z"),
            IconPart(line = "M12 15.6V10.6M9.8 12.6L12 10.4L14.2 12.6", window = "M7.6 18.6C5.4 18.6 3.7 16.9 3.7 14.8C3.7 12.9 5.1 11.3 6.9 11C7.3 8 9.6 5.8 12.5 5.8C15.3 5.8 17.5 7.7 18 10.4C19.5 10.9 20.4 12.4 20.4 14.1C20.4 16.6 18.5 18.6 16.1 18.6Z", inside = true, motion = IconMotion(through = Offset(0f, -13f))),
        )
    }
    /** 空收件盒。 */
    val Empty by lazy {
        soft(
            "Empty",
            IconPart(body = "M4.2 8.4C4.2 6.1 5.9 4.4 8.2 4.4H15.8C18.1 4.4 19.8 6.1 19.8 8.4V15.6C19.8 17.9 18.1 19.6 15.8 19.6H8.2C5.9 19.6 4.2 17.9 4.2 15.6Z"),
            IconPart(line = "M4.4 13.4H8.2C8.7 13.4 9.1 13.7 9.3 14.2C9.7 15.3 10.7 16 12 16C13.3 16 14.3 15.3 14.7 14.2C14.9 13.7 15.3 13.4 15.8 13.4H19.6", inside = true, motion = IconMotion(hop = Offset(0f, 1.5f))),
        )
    }
    /** 出错。 */
    val Error by lazy {
        soft(
            "Error",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M12 7.8V12.6M12 16V16.05", inside = true, motion = IconMotion(shake = Offset(1.5f, 0f), times = 3)),
        )
    }
    /** 上下选择。 */
    val ExpandBoth by lazy {
        soft(
            "ExpandBoth",
            IconPart(line = "M8.2 9.4L12 5.6L15.8 9.4", motion = IconMotion(hop = Offset(0f, -1.8f))),
            IconPart(line = "M8.2 14.6L12 18.4L15.8 14.6", motion = IconMotion(hop = Offset(0f, 1.8f))),
        )
    }
    /** 展开。 */
    val ExpandDown by lazy { soft("ExpandDown", IconPart(line = "M6.4 9.6L12 15.2L17.6 9.6", motion = IconMotion(hop = Offset(0f, 2.4f)))) }
    /** 文件夹。 */
    val Folder by lazy { soft("Folder", IconPart(body = "M3.8 8.4C3.8 6.6 5.2 5.2 7 5.2H9.1C9.9 5.2 10.6 5.5 11.1 6.1L12.3 7.3H17C18.8 7.3 20.2 8.7 20.2 10.5V15.6C20.2 17.4 18.8 18.8 17 18.8H7C5.2 18.8 3.8 17.4 3.8 15.6Z", motion = IconMotion(squeeze = Offset(-0.05f, 0.2f), pivot = Offset(12f, 18.8f)))) }
    /** 主页。 */
    val Home by lazy {
        soft(
            "Home",
            IconPart(body = "M4.6 11.2C4.6 10.3 5 9.5 5.7 8.9L10.4 4.9C11.3 4.1 12.7 4.1 13.6 4.9L18.3 8.9C19 9.5 19.4 10.3 19.4 11.2V16.4C19.4 18.3 17.9 19.8 16 19.8H8C6.1 19.8 4.6 18.3 4.6 16.4Z"),
            IconPart(line = "M9.6 19.6V16.2C9.6 14.9 10.7 13.8 12 13.8C13.3 13.8 14.4 14.9 14.4 16.2V19.6", inside = true, motion = IconMotion(squeeze = Offset(0.8f, 0f), pivot = Offset(9.6f, 17f))),
        )
    }
    /** 想法。 */
    val Idea by lazy {
        soft(
            "Idea",
            IconPart(body = "M12 6.91C9.06 6.91 6.79 9.18 6.79 12.03C6.79 13.88 7.72 15.31 8.98 16.32C9.4 16.65 9.65 17.16 9.65 17.66L14.35 17.66C14.35 17.16 14.6 16.65 15.02 16.32C16.28 15.31 17.21 13.88 17.21 12.03C17.21 9.18 14.94 6.91 12 6.91Z", line = "M10.2 20.7H13.8"),
            IconPart(line = "M12 3.7V2.4", motion = IconMotion(hop = Offset(0f, -1f))),
            IconPart(line = "M5.3 7L4.1 6", motion = IconMotion(hop = Offset(-0.8f, -0.7f))),
            IconPart(line = "M18.7 7L19.9 6", motion = IconMotion(hop = Offset(0.8f, -0.7f))),
        )
    }
    /** 说明。 */
    val Info by lazy {
        soft(
            "Info",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", line = "M12 11.4V16.2"),
            IconPart(line = "M12 8V8.05", inside = true, motion = IconMotion(hop = Offset(0f, -1.7f), times = 2)),
        )
    }
    /** 链接。 */
    val Link by lazy {
        soft(
            "Link",
            IconPart(line = "M10.2 13.8C11.7 15.3 13.9 15.3 15.3 13.9L18.1 11.1C19.6 9.6 19.6 7.3 18.1 5.9C16.7 4.4 14.4 4.4 12.9 5.9L12 6.8", motion = IconMotion(hop = Offset(1.6f, -1.6f))),
            IconPart(line = "M13.8 10.2C12.3 8.7 10.1 8.7 8.7 10.1L5.9 12.9C4.4 14.4 4.4 16.7 5.9 18.1C7.3 19.6 9.6 19.6 11.1 18.1L12 17.2", motion = IconMotion(hop = Offset(-1.6f, 1.6f))),
        )
    }
    /** 消息。 */
    val Mail by lazy {
        soft(
            "Mail",
            IconPart(body = "M3.8 8.6C3.8 6.7 5.3 5.2 7.2 5.2H16.8C18.7 5.2 20.2 6.7 20.2 8.6V15.4C20.2 17.3 18.7 18.8 16.8 18.8H7.2C5.3 18.8 3.8 17.3 3.8 15.4Z"),
            IconPart(line = "M4.6 7.4L10.2 11.9C11.3 12.7 12.7 12.7 13.8 11.9L19.4 7.4", inside = true, motion = IconMotion(squeeze = Offset(0f, 1f), pivot = Offset(12f, 7.4f))),
        )
    }
    /** 调色盘。 */
    val Palette by lazy { soft("Palette", IconPart(body = "M12 3.8C7.4 3.8 3.8 7.4 3.8 12C3.8 16.6 7.4 20.2 12 20.2C13.3 20.2 14 19.3 14 18.3C14 17.2 13.3 16.8 13.3 15.8C13.3 14.9 14 14.2 15 14.2H16.6C18.7 14.2 20.2 12.8 20.2 10.8C20.2 6.8 16.6 3.8 12 3.8Z", line = "M8.1 12V12.05M9.7 8.2V8.25M14.2 7.8V7.85", motion = IconMotion(spin = 1f))) }
    /** 等待中。 */
    val Pending by lazy {
        soft(
            "Pending",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M12 7.6V12", inside = true, motion = IconMotion(spin = 1f)),
            IconPart(line = "M12 12L15 14.1", inside = true, motion = IconMotion(tilt = 30f)),
        )
    }
    /** 个人。 */
    val Person by lazy {
        soft(
            "Person",
            IconPart(body = "M15.9 8.1A3.9 3.9 0 1 1 8.1 8.1A3.9 3.9 0 1 1 15.9 8.1Z", motion = IconMotion(hop = Offset(0f, 1.5f))),
            IconPart(body = "M5 18.9C5.6 15.9 8.4 14.6 12 14.6C15.6 14.6 18.4 15.9 19 18.9C19 19.6 18.6 20 18 20H6C5.4 20 5 19.6 5 18.9Z"),
        )
    }
    /** 照片。 */
    val Photo by lazy {
        soft(
            "Photo",
            IconPart(body = "M4.2 8.4C4.2 6.1 5.9 4.4 8.2 4.4H15.8C18.1 4.4 19.8 6.1 19.8 8.4V15.6C19.8 17.9 18.1 19.6 15.8 19.6H8.2C5.9 19.6 4.2 17.9 4.2 15.6Z", line = "M4.4 16.2L8.2 12.4C9 11.6 10.2 11.6 11 12.4L17.4 18.8M13.6 15L14.7 13.9C15.4 13.1 16.6 13.1 17.4 13.9L19.6 16.1"),
            IconPart(line = "M15.2 8.6V8.65", inside = true, motion = IconMotion(hop = Offset(-6.6f, 0.4f))),
        )
    }
    /** 位置。 */
    val Pin by lazy { soft("Pin", IconPart(body = "M12 20.4C12 20.4 18.4 15.6 18.4 10.2C18.4 6.6 15.6 3.8 12 3.8C8.4 3.8 5.6 6.6 5.6 10.2C5.6 15.6 12 20.4 12 20.4Z", line = "M14.2 10.2A2.2 2.2 0 1 1 9.8 10.2A2.2 2.2 0 1 1 14.2 10.2Z", motion = IconMotion(hop = Offset(0f, -3f), times = 2))) }
    /** 提问。 */
    val Question by lazy {
        soft(
            "Question",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M9.8 9.9C9.9 8.7 10.8 7.9 12 7.9C13.2 7.9 14.2 8.8 14.2 9.9C14.2 11.5 12 11.6 12 13.2M12 16V16.05", inside = true, motion = IconMotion(swing = 26f)),
        )
    }
    /** 账单。 */
    val Receipt by lazy {
        soft(
            "Receipt",
            IconPart(body = "M5.8 7C5.8 5.2 7.2 4 8.8 4H15.2C16.8 4 18.2 5.2 18.2 7V19.6L15.9 18.1L13.9 19.6L12 18.1L10.1 19.6L8.1 18.1L5.8 19.6Z"),
            IconPart(line = "M9.4 8.6H14.6", inside = true, redraw = true),
            IconPart(line = "M9.4 12.2H13", inside = true, redraw = true, motion = IconMotion(delay = 0.35f)),
        )
    }
    /** 刷新。 */
    val Refresh by lazy { soft("Refresh", IconPart(line = "M18.9 9.4C17.8 6.7 15.1 4.8 12 4.8C8 4.8 4.8 8 4.8 12C4.8 16 8 19.2 12 19.2C15.2 19.2 17.9 17.1 18.8 14.3M19.2 4.9V9.5H14.6", motion = IconMotion(spin = 1f))) }
    /** 保存。 */
    val Save by lazy {
        soft(
            "Save",
            IconPart(line = "M12 4.8V14.8M7.8 11L12 15.2L16.2 11", window = "M-4 -4H28V17.2H-4Z", motion = IconMotion(through = Offset(0f, 16f))),
            IconPart(line = "M5.4 19.2H18.6"),
        )
    }
    /** 搜索。 */
    val Search by lazy { soft("Search", IconPart(line = "M16.6 10.6A6 6 0 1 1 4.6 10.6A6 6 0 1 1 16.6 10.6ZM15.1 15.1L19.6 19.6", motion = IconMotion(orbit = 2f))) }
    /** 设置。 */
    val Settings by lazy {
        soft(
            "Settings",
            IconPart(body = "M9.4 4.6C11.01 3.67 12.99 3.67 14.6 4.6L17.11 6.05C18.72 6.98 19.71 8.69 19.71 10.55L19.71 13.45C19.71 15.31 18.72 17.02 17.11 17.95L14.6 19.4C12.99 20.33 11.01 20.33 9.4 19.4L6.89 17.95C5.28 17.02 4.29 15.31 4.29 13.45L4.29 10.55C4.29 8.69 5.28 6.98 6.89 6.05Z", motion = IconMotion(spin = 0.3333f)),
            IconPart(line = "M14.7 12A2.7 2.7 0 1 1 9.3 12A2.7 2.7 0 1 1 14.7 12Z", inside = true),
        )
    }
    /** 排序。 */
    val Sort by lazy {
        soft(
            "Sort",
            IconPart(line = "M5 7.4H19", redraw = true),
            IconPart(line = "M5 12H15", redraw = true, motion = IconMotion(delay = 0.18f)),
            IconPart(line = "M5 16.6H10.6", redraw = true, motion = IconMotion(delay = 0.36f)),
            autoMirror = true,
        )
    }
    /** 闪光。 */
    val Spark by lazy { soft("Spark", IconPart(body = "M12 3.8C12.4 8.3 15.7 11.6 20.2 12C15.7 12.4 12.4 15.7 12 20.2C11.6 15.7 8.3 12.4 3.8 12C8.3 11.6 11.6 8.3 12 3.8Z", motion = IconMotion(squeeze = Offset(0.4f, 0.4f), spin = 0.25f))) }
    /** 收藏。 */
    val Star by lazy { soft("Star", IconPart(body = "M11.30 5.06Q12.00 3.70 12.70 5.06L14.67 8.92L18.96 9.61Q20.46 9.85 19.39 10.93L16.33 14.01L17.00 18.29Q17.23 19.80 15.87 19.11L12.00 17.15L8.13 19.11Q6.77 19.80 7.00 18.29L7.67 14.01L4.61 10.93Q3.54 9.85 5.04 9.61L9.33 8.92Z", motion = IconMotion(squeeze = Offset(-0.12f, -0.12f), spin = 0.2f, pivot = Offset(12f, 12.4f)))) }
    /** 停止。 */
    val Stop by lazy { soft("Stop", IconPart(body = "M8 9.8C8 8.8 8.8 8 9.8 8H14.2C15.2 8 16 8.8 16 9.8V14.2C16 15.2 15.2 16 14.2 16H9.8C8.8 16 8 15.2 8 14.2Z", motion = IconMotion(squeeze = Offset(0.4f, 0.4f)))) }
    /** 删除。 */
    val Trash by lazy {
        soft(
            "Trash",
            IconPart(body = "M6.6 7.6L7.4 17.4C7.5 18.9 8.7 20 10.2 20H13.8C15.3 20 16.5 18.9 16.6 17.4L17.4 7.6Z", line = "M10.4 11.6L10.7 15.8M13.6 11.6L13.3 15.8"),
            IconPart(line = "M4.8 7.4H19.2M9.4 7.2V6C9.4 4.9 10.2 4.2 11.2 4.2H12.8C13.8 4.2 14.6 4.9 14.6 6V7.2", motion = IconMotion(tilt = -24f, pivot = Offset(4.8f, 7.4f))),
        )
    }
    /** 震动。 */
    val Vibration by lazy {
        soft(
            "Vibration",
            IconPart(body = "M8 6.8C8 5.4 9.1 4.4 10.4 4.4H13.6C14.9 4.4 16 5.4 16 6.8V17.2C16 18.6 14.9 19.6 13.6 19.6H10.4C9.1 19.6 8 18.6 8 17.2Z", motion = IconMotion(shake = Offset(1.1f, 0f), times = 5)),
            IconPart(line = "M4.4 9.4V14.6M19.6 9.4V14.6"),
        )
    }
    /** 赞。 */
    val Thumb by lazy {
        soft(
            "Thumb",
            IconPart(body = "M8.8 10.4L11.3 5C11.7 4.1 12.6 3.8 13.3 4.1C14.5 4.6 15.1 5.8 14.8 7L14.1 9.7H17.4C19 9.7 20.2 11.2 19.8 12.8L18.5 17.8C18.2 19.1 17.1 20 15.8 20H8.8Z", motion = IconMotion(tilt = -20f, pivot = Offset(8.8f, 20f))),
            IconPart(line = "M5 11V19.4"),
        )
    }
    /** 麦克风。 */
    val Mic by lazy {
        soft(
            "Mic",
            IconPart(body = "M12 3.8C10.1 3.8 8.8 5.2 8.8 7V11.4C8.8 13.2 10.1 14.6 12 14.6C13.9 14.6 15.2 13.2 15.2 11.4V7C15.2 5.2 13.9 3.8 12 3.8Z", motion = IconMotion(squeeze = Offset(-0.16f, -0.12f), pivot = Offset(12f, 9.2f), times = 2)),
            IconPart(line = "M5.8 11.4C5.8 14.9 8.4 17.4 12 17.4C15.6 17.4 18.2 14.9 18.2 11.4M12 17.6V20.4"),
        )
    }
    /** 拖动。 */
    val Grip by lazy {
        soft(
            "Grip",
            IconPart(line = "M6 9.4H18", motion = IconMotion(hop = Offset(0f, -2f))),
            IconPart(line = "M6 14.6H18", motion = IconMotion(hop = Offset(0f, 2f))),
        )
    }
    /** 撤销。 */
    val Undo by lazy { soft("Undo", IconPart(line = "M8.6 5.6L4.8 9.4L8.6 13.2M5 9.4H14.2C17 9.4 19.2 11.6 19.2 14.2C19.2 16.9 17 19 14.2 19H9", redraw = true)) }
    /** 重做。 */
    val Redo by lazy { soft("Redo", IconPart(line = "M15.4 5.6L19.2 9.4L15.4 13.2M19 9.4H9.8C7 9.4 4.8 11.6 4.8 14.2C4.8 16.9 7 19 9.8 19H15", redraw = true)) }
    /** 班车。 */
    val Bus by lazy {
        soft(
            "Bus",
            IconPart(body = "M4.8 7.6C4.8 5.6 6.2 4.2 8.2 4.2H15.8C17.8 4.2 19.2 5.6 19.2 7.6V14.8C19.2 16.4 18.1 17.5 16.5 17.5H7.5C5.9 17.5 4.8 16.4 4.8 14.8Z", line = "M5 11.4H19M8.4 14.4V14.45M15.6 14.4V14.45", motion = IconMotion(hop = Offset(0f, -1.4f), swing = 4f)),
            IconPart(line = "M7.8 17.8V19.8M16.2 17.8V19.8"),
        )
    }
    /** 座位。 */
    val Seat by lazy {
        soft(
            "Seat",
            IconPart(body = "M7 9.8V7.6C7 5.4 8.4 4 10.6 4H13.4C15.6 4 17 5.4 17 7.6V9.8", fill = "M7 13V7.6C7 5.4 8.4 4 10.6 4H13.4C15.6 4 17 5.4 17 7.6V13Z", motion = IconMotion(hop = Offset(0f, 1.1f))),
            IconPart(body = "M4 12.3C4 11.1 4.9 10.2 6 10.2C7.1 10.2 8 11.1 8 12.3V13.6H16V12.3C16 11.1 16.9 10.2 18 10.2C19.1 10.2 20 11.1 20 12.3V15.2C20 17.2 18.8 18.4 16.8 18.4H7.2C5.2 18.4 4 17.2 4 15.2Z", gap = true, motion = IconMotion(hop = Offset(0f, 1.1f))),
            IconPart(line = "M7.4 18.8V20.6M16.6 18.8V20.6"),
        )
    }
    /** 卡券。 */
    val Ticket by lazy {
        soft(
            "Ticket",
            IconPart(body = "M13.6 5.8H6.4C4.9 5.8 3.8 7 3.8 8.4V9.6C5.1 9.8 6 10.8 6 12C6 13.2 5.1 14.2 3.8 14.4V15.6C3.8 17 4.9 18.2 6.4 18.2H13.6", motion = IconMotion(hop = Offset(-0.8f, 0f))),
            IconPart(body = "M13.6 5.8H17.6C19.1 5.8 20.2 7 20.2 8.4V9.6C18.9 9.8 18 10.8 18 12C18 13.2 18.9 14.2 20.2 14.4V15.6C20.2 17 19.1 18.2 17.6 18.2H13.6", motion = IconMotion(hop = Offset(1.6f, -0.6f), tilt = 12f, pivot = Offset(13.6f, 18.2f))),
            IconPart(line = "M13.6 9V9.05M13.6 12V12.05M13.6 15V15.05", inside = true),
        )
    }
    /** 卡片。 */
    val Card by lazy { soft("Card", IconPart(body = "M3.8 8.4C3.8 6.6 5.2 5.2 7 5.2H17C18.8 5.2 20.2 6.6 20.2 8.4V15.6C20.2 17.4 18.8 18.8 17 18.8H7C5.2 18.8 3.8 17.4 3.8 15.6Z", line = "M4 9.8H20M7.4 14.8H10.6", motion = IconMotion(hop = Offset(3.4f, 0f)))) }
    /** 奖杯。 */
    val Trophy by lazy {
        soft(
            "Trophy",
            IconPart(body = "M7.6 4.2H16.4V9.4C16.4 12 14.5 14 12 14C9.5 14 7.6 12 7.6 9.4Z", line = "M7 6H5C4.6 8.6 5.6 10.1 7.3 10.6M17 6H19C19.4 8.6 18.4 10.1 16.7 10.6", motion = IconMotion(hop = Offset(0f, -1.8f), swing = 8f)),
            IconPart(line = "M12 15.2V19.6M8.2 19.8H15.8"),
        )
    }

    // 操作

    /** 返回。 */
    val Back by lazy { soft("Back", IconPart(line = "M19 12H5.2M11 6L5 12L11 18", motion = IconMotion(hop = Offset(-2.8f, 0f))), autoMirror = true) }
    /** 前进。 */
    val Forward by lazy { soft("Forward", IconPart(line = "M5 12H18.8M13 6L19 12L13 18", motion = IconMotion(hop = Offset(2.8f, 0f))), autoMirror = true) }
    /** 向下。 */
    val ArrowDown by lazy { soft("ArrowDown", IconPart(line = "M12 5.2V18.6M6.4 13.2L12 18.8L17.6 13.2", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(0f, 24f)))) }
    /** 向左。 */
    val ArrowLeft by lazy { soft("ArrowLeft", IconPart(line = "M14.4 6.4L8.8 12L14.4 17.6", motion = IconMotion(hop = Offset(-2.4f, 0f))), autoMirror = true) }
    /** 收起。 */
    val ExpandUp by lazy { soft("ExpandUp", IconPart(line = "M6.4 14.4L12 8.8L17.6 14.4", motion = IconMotion(hop = Offset(0f, -2.4f)))) }
    /** 编辑。 */
    val Edit by lazy {
        soft(
            "Edit",
            IconPart(line = "M11.4 4.8H8.4C6.1 4.8 4.4 6.5 4.4 8.8V15.6C4.4 17.9 6.1 19.6 8.4 19.6H15.2C17.5 19.6 19.2 17.9 19.2 15.6V12.6"),
            IconPart(body = "M17.1 4.7C17.8 4 18.9 4 19.6 4.7C20.3 5.4 20.3 6.5 19.6 7.2L13.4 13.4C13.1 13.7 12.8 13.8 12.4 13.9L10 14.3L10.4 11.9C10.5 11.5 10.6 11.2 10.9 10.9Z", motion = IconMotion(orbit = 1.5f)),
        )
    }
    /** 分享。 */
    val Share by lazy {
        soft(
            "Share",
            IconPart(line = "M7.2 10.8C5.7 11 4.8 12.1 4.8 13.7V16.6C4.8 18.8 6.2 20.2 8.4 20.2H15.6C17.8 20.2 19.2 18.8 19.2 16.6V13.7C19.2 12.1 18.3 11 16.8 10.8"),
            IconPart(line = "M12 15V4M8.8 6.9L12 3.7L15.2 6.9", window = "M-4 -4H28V17H-4Z", motion = IconMotion(through = Offset(0f, -18f))),
        )
    }
    /** 复制。 */
    val Copy by lazy {
        soft(
            "Copy",
            IconPart(line = "M8.4 5.1C9 4.5 9.9 4.2 10.9 4.2H16.1C18.3 4.2 19.8 5.7 19.8 7.9V13.1C19.8 14.1 19.5 15 18.9 15.6"),
            IconPart(body = "M4.2 11.8C4.2 9.82 5.82 8.2 7.8 8.2H12.2C14.18 8.2 15.8 9.82 15.8 11.8V16.2C15.8 18.18 14.18 19.8 12.2 19.8H7.8C5.82 19.8 4.2 18.18 4.2 16.2Z", gap = true, motion = IconMotion(hop = Offset(3.4f, -3.4f))),
        )
    }
    /** 粘贴。 */
    val Paste by lazy {
        soft(
            "Paste",
            IconPart(body = "M9 5.4H8.6C6.6 5.4 5.2 6.8 5.2 8.8V16.8C5.2 18.8 6.6 20.2 8.6 20.2H15.4C17.4 20.2 18.8 18.8 18.8 16.8V8.8C18.8 6.8 17.4 5.4 15.4 5.4H15C15 6.4 14.4 7 13.4 7H10.6C9.6 7 9 6.4 9 5.4Z"),
            IconPart(line = "M9 5.4C9 4.4 9.6 3.8 10.6 3.8H13.4C14.4 3.8 15 4.4 15 5.4", motion = IconMotion(hop = Offset(0f, -1.8f))),
        )
    }
    /** 上传。 */
    val Upload by lazy {
        soft(
            "Upload",
            IconPart(line = "M12 15.2V5.2M7.8 9L12 4.8L16.2 9", window = "M-4 -4H28V17.2H-4Z", motion = IconMotion(through = Offset(0f, -16f))),
            IconPart(line = "M5.4 19.2H18.6"),
        )
    }
    /** 外部打开。 */
    val OpenOut by lazy {
        soft(
            "OpenOut",
            IconPart(line = "M10.8 4.8H8.4C6.1 4.8 4.4 6.5 4.4 8.8V15.6C4.4 17.9 6.1 19.6 8.4 19.6H15.2C17.5 19.6 19.2 17.9 19.2 15.6V13.2"),
            IconPart(line = "M12 12L19.2 4.8M14.8 4.4H19.6V9.2", window = "M10.4 -4H28V13.4H10.4Z", motion = IconMotion(through = Offset(15f, -15f))),
            autoMirror = true,
        )
    }
    /** 更多。 */
    val More by lazy {
        soft(
            "More",
            IconPart(line = "M5.95 12A0.35 0.35 0 1 1 5.25 12A0.35 0.35 0 1 1 5.95 12ZM5.6 12V12.05", motion = IconMotion(hop = Offset(0f, -3.2f))),
            IconPart(line = "M12.35 12A0.35 0.35 0 1 1 11.65 12A0.35 0.35 0 1 1 12.35 12ZM12 12V12.05", motion = IconMotion(hop = Offset(0f, -3.2f), delay = 0.16f)),
            IconPart(line = "M18.75 12A0.35 0.35 0 1 1 18.05 12A0.35 0.35 0 1 1 18.75 12ZM18.4 12V12.05", motion = IconMotion(hop = Offset(0f, -3.2f), delay = 0.32f)),
        )
    }
    /** 更多（竖）。 */
    val MoreVertical by lazy {
        soft(
            "MoreVertical",
            IconPart(line = "M12.35 5.6A0.35 0.35 0 1 1 11.65 5.6A0.35 0.35 0 1 1 12.35 5.6ZM12 5.6V5.65", motion = IconMotion(hop = Offset(3.2f, 0f))),
            IconPart(line = "M12.35 12A0.35 0.35 0 1 1 11.65 12A0.35 0.35 0 1 1 12.35 12ZM12 12V12.05", motion = IconMotion(hop = Offset(3.2f, 0f), delay = 0.16f)),
            IconPart(line = "M12.35 18.4A0.35 0.35 0 1 1 11.65 18.4A0.35 0.35 0 1 1 12.35 18.4ZM12 18.4V18.45", motion = IconMotion(hop = Offset(3.2f, 0f), delay = 0.32f)),
        )
    }
    /** 筛选。 */
    val Filter by lazy { soft("Filter", IconPart(body = "M6 4.8H18C19.5 4.8 20.3 6.5 19.3 7.6L15.2 12.4C14.8 12.9 14.6 13.4 14.6 14V17.6C14.6 18.9 13.3 19.7 12.2 19.1L10.7 18.4C9.9 18 9.4 17.2 9.4 16.3V14C9.4 13.4 9.2 12.9 8.8 12.4L4.7 7.6C3.7 6.5 4.5 4.8 6 4.8Z", motion = IconMotion(shake = Offset(1.6f, 0f), times = 2))) }
    /** 调节。 */
    val Tune by lazy {
        soft(
            "Tune",
            IconPart(line = "M4.6 8.2H10.4M16 8.2H19.4M4.6 15.8H7.8M13.4 15.8H19.4"),
            IconPart(body = "M15.7 8.2A2.5 2.5 0 1 1 10.7 8.2A2.5 2.5 0 1 1 15.7 8.2Z", motion = IconMotion(hop = Offset(-1.7f, 0f))),
            IconPart(body = "M13.1 15.8A2.5 2.5 0 1 1 8.1 15.8A2.5 2.5 0 1 1 13.1 15.8Z", motion = IconMotion(hop = Offset(1.7f, 0f))),
        )
    }
    /** 发送。 */
    val Send by lazy { soft("Send", IconPart(body = "M18.56 4.06C19.95 3.53 20.47 4.05 19.94 5.44L14.86 18.56C14.33 19.95 13.59 19.98 12.93 18.65L11.47 15.75C10.81 14.42 9.58 13.19 8.25 12.53L5.35 11.07C4.02 10.41 4.05 9.67 5.44 9.14Z", line = "M10.8 13.2L14.2 9.8", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(24f, -24f)))) }
    /** 减少。 */
    val Minus by lazy { soft("Minus", IconPart(line = "M5.5 12H18.5", motion = IconMotion(squeeze = Offset(0.6f, 0f)))) }
    /** 新增。 */
    val AddCircle by lazy {
        soft(
            "AddCircle",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M12 8.4V15.6M8.4 12H15.6", inside = true, motion = IconMotion(spin = 0.25f)),
        )
    }
    /** 移除。 */
    val MinusCircle by lazy {
        soft(
            "MinusCircle",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M8.4 12H15.6", inside = true, motion = IconMotion(squeeze = Offset(0.7f, 0f))),
        )
    }
    /** 完成。 */
    val Done by lazy {
        soft(
            "Done",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M8.3 12.3L11 14.9L15.7 9.6", inside = true, redraw = true),
        )
    }
    /** 全部完成。 */
    val DoneAll by lazy { soft("DoneAll", IconPart(line = "M3.4 12.6L7.4 16.6L15 8M11.8 15.9L12.5 16.6L20.6 8", redraw = true)) }
    /** 勾选框。 */
    val Checkbox by lazy {
        soft(
            "Checkbox",
            IconPart(body = "M4.2 8.4C4.2 6.09 6.09 4.2 8.4 4.2H15.6C17.91 4.2 19.8 6.09 19.8 8.4V15.6C19.8 17.91 17.91 19.8 15.6 19.8H8.4C6.09 19.8 4.2 17.91 4.2 15.6Z"),
            IconPart(line = "M8.3 12.3L11 14.9L15.7 9.6", inside = true, redraw = true),
        )
    }
    /** 全选。 */
    val SelectAll by lazy {
        soft(
            "SelectAll",
            IconPart(line = "M4.4 8.6V8C4.4 6 6 4.4 8 4.4H8.6M15.4 4.4H16C18 4.4 19.6 6 19.6 8V8.6M19.6 15.4V16C19.6 18 18 19.6 16 19.6H15.4M8.6 19.6H8C6 19.6 4.4 18 4.4 16V15.4", motion = IconMotion(squeeze = Offset(-0.14f, -0.14f))),
            IconPart(line = "M8.3 12.3L11 14.9L15.7 9.6", redraw = true),
        )
    }
    /** 清单。 */
    val Checklist by lazy {
        soft(
            "Checklist",
            IconPart(line = "M12.4 7.2H19.8M12.4 16.4H19.8"),
            IconPart(line = "M4.2 7.2L5.9 8.8L8.8 5.6", redraw = true),
            IconPart(line = "M4.2 16.4L5.9 18L8.8 14.8", redraw = true, motion = IconMotion(delay = 0.35f)),
        )
    }
    /** 互换。 */
    val Swap by lazy {
        soft(
            "Swap",
            IconPart(line = "M4.8 8.6H19M15.4 5L19 8.6", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(24f, 0f))),
            IconPart(line = "M19.2 15.4H5M8.6 19L5 15.4", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(-24f, 0f))),
        )
    }
    /** 上下互换。 */
    val SwapVertical by lazy {
        soft(
            "SwapVertical",
            IconPart(line = "M8.6 19.2V5M5 8.6L8.6 5", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(0f, -24f))),
            IconPart(line = "M15.4 4.8V19M19 15.4L15.4 19", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(0f, 24f))),
        )
    }
    /** 同步。 */
    val Sync by lazy { soft("Sync", IconPart(line = "M4.9 10.8C5.5 7.4 8.4 4.8 12 4.8C14.9 4.8 17.4 6.4 18.6 8.9M19.1 13.2C18.5 16.6 15.6 19.2 12 19.2C9.1 19.2 6.6 17.6 5.4 15.1M19 4.8V9.2H14.6M5 19.2V14.8H9.4", motion = IconMotion(spin = 1f))) }
    /** 历史。 */
    val History by lazy {
        soft(
            "History",
            IconPart(line = "M5.1 9.4C6.2 6.7 8.9 4.8 12 4.8C16 4.8 19.2 8 19.2 12C19.2 16 16 19.2 12 19.2C8.8 19.2 6.1 17.1 5.2 14.3M4.8 4.9V9.5H9.4", motion = IconMotion(spin = -1f)),
            IconPart(line = "M12 8.6V12.3L14.6 13.9"),
        )
    }
    /** 放大。 */
    val ZoomIn by lazy { soft("ZoomIn", IconPart(line = "M16.6 10.6A6 6 0 1 1 4.6 10.6A6 6 0 1 1 16.6 10.6ZM15.1 15.1L19.6 19.6M10.6 8.3V12.9M8.3 10.6H12.9", motion = IconMotion(squeeze = Offset(-0.2f, -0.2f), pivot = Offset(10.6f, 10.6f)))) }
    /** 缩小。 */
    val ZoomOut by lazy { soft("ZoomOut", IconPart(line = "M16.6 10.6A6 6 0 1 1 4.6 10.6A6 6 0 1 1 16.6 10.6ZM15.1 15.1L19.6 19.6M8.3 10.6H12.9", motion = IconMotion(squeeze = Offset(0.24f, 0.24f), pivot = Offset(10.6f, 10.6f)))) }
    /** 无结果。 */
    val SearchOff by lazy { soft("SearchOff", IconPart(line = "M16.6 10.6A6 6 0 1 1 4.6 10.6A6 6 0 1 1 16.6 10.6ZM15.1 15.1L19.6 19.6M9 9L12.2 12.2M12.2 9L9 12.2", motion = IconMotion(swing = 20f, pivot = Offset(19.6f, 19.6f)))) }
    /** 全屏。 */
    val Expand by lazy {
        soft(
            "Expand",
            IconPart(line = "M14.2 4.8H19.2V9.8M19 5L14 10", motion = IconMotion(hop = Offset(1.8f, -1.8f))),
            IconPart(line = "M9.8 19.2H4.8V14.2M5 19L10 14", motion = IconMotion(hop = Offset(-1.8f, 1.8f))),
        )
    }
    /** 退出全屏。 */
    val Shrink by lazy {
        soft(
            "Shrink",
            IconPart(line = "M19.4 4.6L14.2 9.8M14 5V10H19", motion = IconMotion(hop = Offset(-1.5f, 1.5f))),
            IconPart(line = "M4.6 19.4L9.8 14.2M10 19V14H5", motion = IconMotion(hop = Offset(1.5f, -1.5f))),
        )
    }
    /** 网格。 */
    val Grid by lazy {
        soft(
            "Grid",
            IconPart(body = "M4.4 6.4C4.4 5.3 5.3 4.4 6.4 4.4H8.2C9.3 4.4 10.2 5.3 10.2 6.4V8.2C10.2 9.3 9.3 10.2 8.2 10.2H6.4C5.3 10.2 4.4 9.3 4.4 8.2Z", motion = IconMotion(squeeze = Offset(0.45f, 0.45f), pivot = Offset(7.3f, 7.3f))),
            IconPart(body = "M4.4 15.8C4.4 14.7 5.3 13.8 6.4 13.8H8.2C9.3 13.8 10.2 14.7 10.2 15.8V17.6C10.2 18.7 9.3 19.6 8.2 19.6H6.4C5.3 19.6 4.4 18.7 4.4 17.6Z", motion = IconMotion(squeeze = Offset(0.45f, 0.45f), pivot = Offset(7.3f, 16.7f), delay = 0.14f)),
            IconPart(body = "M13.8 6.4C13.8 5.3 14.7 4.4 15.8 4.4H17.6C18.7 4.4 19.6 5.3 19.6 6.4V8.2C19.6 9.3 18.7 10.2 17.6 10.2H15.8C14.7 10.2 13.8 9.3 13.8 8.2Z", motion = IconMotion(squeeze = Offset(0.45f, 0.45f), pivot = Offset(16.7f, 7.3f), delay = 0.28f)),
            IconPart(body = "M13.8 15.8C13.8 14.7 14.7 13.8 15.8 13.8H17.6C18.7 13.8 19.6 14.7 19.6 15.8V17.6C19.6 18.7 18.7 19.6 17.6 19.6H15.8C14.7 19.6 13.8 18.7 13.8 17.6Z", motion = IconMotion(squeeze = Offset(0.45f, 0.45f), pivot = Offset(16.7f, 16.7f), delay = 0.42f)),
        )
    }
    /** 组件。 */
    val Widgets by lazy {
        soft(
            "Widgets",
            IconPart(body = "M4.4 6.4C4.4 5.3 5.3 4.4 6.4 4.4H8.2C9.3 4.4 10.2 5.3 10.2 6.4V8.2C10.2 9.3 9.3 10.2 8.2 10.2H6.4C5.3 10.2 4.4 9.3 4.4 8.2Z", motion = IconMotion(squeeze = Offset(0.45f, 0.45f), pivot = Offset(7.3f, 7.3f))),
            IconPart(body = "M4.4 15.8C4.4 14.7 5.3 13.8 6.4 13.8H8.2C9.3 13.8 10.2 14.7 10.2 15.8V17.6C10.2 18.7 9.3 19.6 8.2 19.6H6.4C5.3 19.6 4.4 18.7 4.4 17.6Z", motion = IconMotion(squeeze = Offset(0.45f, 0.45f), pivot = Offset(7.3f, 16.7f), delay = 0.14f)),
            IconPart(body = "M13.8 15.8C13.8 14.7 14.7 13.8 15.8 13.8H17.6C18.7 13.8 19.6 14.7 19.6 15.8V17.6C19.6 18.7 18.7 19.6 17.6 19.6H15.8C14.7 19.6 13.8 18.7 13.8 17.6Z", motion = IconMotion(squeeze = Offset(0.45f, 0.45f), pivot = Offset(16.7f, 16.7f), delay = 0.28f)),
            IconPart(body = "M19.8 7.3A3.1 3.1 0 1 1 13.6 7.3A3.1 3.1 0 1 1 19.8 7.3Z", motion = IconMotion(squeeze = Offset(-0.25f, -0.25f), pivot = Offset(16.7f, 7.3f), delay = 0.42f)),
        )
    }
    /** 面板。 */
    val Dashboard by lazy {
        soft(
            "Dashboard",
            IconPart(body = "M4.4 6.4C4.4 5.3 5.3 4.4 6.4 4.4H8.2C9.3 4.4 10.2 5.3 10.2 6.4V10.6C10.2 11.7 9.3 12.6 8.2 12.6H6.4C5.3 12.6 4.4 11.7 4.4 10.6Z", motion = IconMotion(squeeze = Offset(0f, 0.5f), pivot = Offset(7.3f, 4.4f))),
            IconPart(body = "M4.4 17.6C4.4 16.72 5.12 16 6 16H8.6C9.48 16 10.2 16.72 10.2 17.6V18C10.2 18.88 9.48 19.6 8.6 19.6H6C5.12 19.6 4.4 18.88 4.4 18Z", motion = IconMotion(squeeze = Offset(0f, 0.5f), pivot = Offset(7.3f, 19.6f), delay = 0.14f)),
            IconPart(body = "M13.8 6C13.8 5.12 14.52 4.4 15.4 4.4H18C18.88 4.4 19.6 5.12 19.6 6V6.4C19.6 7.28 18.88 8 18 8H15.4C14.52 8 13.8 7.28 13.8 6.4Z", motion = IconMotion(squeeze = Offset(0f, 0.5f), pivot = Offset(16.7f, 4.4f), delay = 0.28f)),
            IconPart(body = "M13.8 13.4C13.8 12.3 14.7 11.4 15.8 11.4H17.6C18.7 11.4 19.6 12.3 19.6 13.4V17.6C19.6 18.7 18.7 19.6 17.6 19.6H15.8C14.7 19.6 13.8 18.7 13.8 17.6Z", motion = IconMotion(squeeze = Offset(0f, 0.5f), pivot = Offset(16.7f, 19.6f), delay = 0.42f)),
        )
    }
    /** 列表。 */
    val List by lazy {
        soft(
            "List",
            IconPart(line = "M5.2 6.8V6.85M9.4 6.8H19.4", redraw = true),
            IconPart(line = "M5.2 12V12.05M9.4 12H19.4", redraw = true, motion = IconMotion(delay = 0.18f)),
            IconPart(line = "M5.2 17.2V17.25M9.4 17.2H19.4", redraw = true, motion = IconMotion(delay = 0.36f)),
            autoMirror = true,
        )
    }
    /** 菜单。 */
    val Menu by lazy {
        soft(
            "Menu",
            IconPart(line = "M5 7H19", redraw = true),
            IconPart(line = "M5 12H19", redraw = true, motion = IconMotion(delay = 0.18f)),
            IconPart(line = "M5 17H19", redraw = true, motion = IconMotion(delay = 0.36f)),
        )
    }
    /** 登录。 */
    val Login by lazy {
        soft(
            "Login",
            IconPart(line = "M11.4 4.6H15.6C17.9 4.6 19.4 6.1 19.4 8.4V15.6C19.4 17.9 17.9 19.4 15.6 19.4H11.4"),
            IconPart(line = "M4 12H13.8M10.4 8.4L14 12L10.4 15.6", window = "M-4 -4H16.4V28H-4Z", motion = IconMotion(through = Offset(18f, 0f))),
            autoMirror = true,
        )
    }
    /** 退出。 */
    val Logout by lazy {
        soft(
            "Logout",
            IconPart(line = "M12.6 4.6H8.4C6.1 4.6 4.6 6.1 4.6 8.4V15.6C4.6 17.9 6.1 19.4 8.4 19.4H12.6"),
            IconPart(line = "M10.2 12H20M16.6 8.4L20.2 12L16.6 15.6", window = "M8.6 -4H28V28H8.6Z", motion = IconMotion(through = Offset(18f, 0f))),
            autoMirror = true,
        )
    }
    /** 显示。 */
    val Eye by lazy { soft("Eye", IconPart(body = "M3.7 13.1C3.3 12.4 3.3 11.6 3.7 10.9C5.4 7.8 8.4 5.8 12 5.8C15.6 5.8 18.6 7.8 20.3 10.9C20.7 11.6 20.7 12.4 20.3 13.1C18.6 16.2 15.6 18.2 12 18.2C8.4 18.2 5.4 16.2 3.7 13.1Z", line = "M14.6 12A2.6 2.6 0 1 1 9.4 12A2.6 2.6 0 1 1 14.6 12Z", motion = IconMotion(squeeze = Offset(0f, 0.92f)))) }
    /** 隐藏。 */
    val EyeOff by lazy {
        soft(
            "EyeOff",
            IconPart(line = "M3.8 9.4C5.4 12.7 8.4 14.8 12 14.8C15.6 14.8 18.6 12.7 20.2 9.4"),
            IconPart(line = "M12 15V18.4M7.2 13.7L5.4 16.5M16.8 13.7L18.6 16.5", motion = IconMotion(squeeze = Offset(0f, 0.7f), pivot = Offset(12f, 13f))),
        )
    }
    /** 锁定。 */
    val Lock by lazy {
        soft(
            "Lock",
            IconPart(line = "M8 12V7.9C8 5.6 9.7 3.9 12 3.9C14.3 3.9 16 5.6 16 7.9V12", window = "M-4 -4H28V10.4H-4Z", motion = IconMotion(hop = Offset(0f, -1.8f))),
            IconPart(body = "M4.8 14C4.8 12.02 6.42 10.4 8.4 10.4H15.6C17.58 10.4 19.2 12.02 19.2 14V16.6C19.2 18.58 17.58 20.2 15.6 20.2H8.4C6.42 20.2 4.8 18.58 4.8 16.6Z", line = "M12 14.3V16.3"),
        )
    }
    /** 解锁。 */
    val Unlock by lazy {
        soft(
            "Unlock",
            IconPart(line = "M8 10.2V7.9C8 5.6 9.7 3.9 12 3.9C13.8 3.9 15.2 4.9 15.8 6.5", motion = IconMotion(tilt = -16f, pivot = Offset(8f, 10.2f))),
            IconPart(body = "M4.8 14C4.8 12.02 6.42 10.4 8.4 10.4H15.6C17.58 10.4 19.2 12.02 19.2 14V16.6C19.2 18.58 17.58 20.2 15.6 20.2H8.4C6.42 20.2 4.8 18.58 4.8 16.6Z", line = "M12 14.3V16.3"),
        )
    }
    /** 钥匙。 */
    val Key by lazy { soft("Key", IconPart(body = "M12.7 15.7A4.4 4.4 0 1 1 3.9 15.7A4.4 4.4 0 1 1 12.7 15.7Z", line = "M11.6 12.4L19.4 4.6M15.6 8.4L18.4 11.2", motion = IconMotion(tilt = 70f, pivot = Offset(8.3f, 15.7f)))) }
    /** 置顶。 */
    val Pushpin by lazy { soft("Pushpin", IconPart(body = "M15.69 4.02L19.55 7.5C20.3 8.17 20.07 9.31 19.17 9.71L17.31 10.59L15.43 12.67L15.46 15.93C15.46 17.13 14.14 17.69 13.25 16.89L7.01 11.27C6.11 10.47 6.54 9.1 7.73 8.97L10.98 8.65L12.85 6.57L13.53 4.63C13.83 3.69 14.95 3.35 15.69 4.02Z", line = "M9.99 14.23L5.98 18.69", motion = IconMotion(hop = Offset(2.4f, -2.6f)))) }
    /** 扫一扫。 */
    val Scan by lazy {
        soft(
            "Scan",
            IconPart(line = "M4.4 8.6V8C4.4 6 6 4.4 8 4.4H8.6M15.4 4.4H16C18 4.4 19.6 6 19.6 8V8.6M19.6 15.4V16C19.6 18 18 19.6 16 19.6H15.4M8.6 19.6H8C6 19.6 4.4 18 4.4 16V15.4"),
            IconPart(line = "M4.6 12H19.4", motion = IconMotion(shake = Offset(0f, 6.6f))),
        )
    }
    /** 二维码。 */
    val QrCode by lazy {
        soft(
            "QrCode",
            IconPart(body = "M4.4 6.4C4.4 5.3 5.3 4.4 6.4 4.4H8.2C9.3 4.4 10.2 5.3 10.2 6.4V8.2C10.2 9.3 9.3 10.2 8.2 10.2H6.4C5.3 10.2 4.4 9.3 4.4 8.2Z", motion = IconMotion(squeeze = Offset(0.4f, 0.4f), pivot = Offset(7.3f, 7.3f))),
            IconPart(body = "M13.8 6.4C13.8 5.3 14.7 4.4 15.8 4.4H17.6C18.7 4.4 19.6 5.3 19.6 6.4V8.2C19.6 9.3 18.7 10.2 17.6 10.2H15.8C14.7 10.2 13.8 9.3 13.8 8.2Z", motion = IconMotion(squeeze = Offset(0.4f, 0.4f), pivot = Offset(16.7f, 7.3f), delay = 0.12f)),
            IconPart(body = "M4.4 15.8C4.4 14.7 5.3 13.8 6.4 13.8H8.2C9.3 13.8 10.2 14.7 10.2 15.8V17.6C10.2 18.7 9.3 19.6 8.2 19.6H6.4C5.3 19.6 4.4 18.7 4.4 17.6Z", motion = IconMotion(squeeze = Offset(0.4f, 0.4f), pivot = Offset(7.3f, 16.7f), delay = 0.24f)),
            IconPart(line = "M14.4 14.4V14.45M19 14.4V14.45M16.7 16.7V16.75M14.4 19V19.05M19 19V19.05", motion = IconMotion(spin = 0.25f, pivot = Offset(16.7f, 16.7f))),
        )
    }
    /** 翻译。 */
    val Translate by lazy {
        soft(
            "Translate",
            IconPart(line = "M4.2 6.6H13M8.6 4.2V6.4M11.4 6.8C10.6 10.2 8.2 12.8 4.8 14.2M6.2 9.6C7.2 11.6 9 13.2 11 14", motion = IconMotion(flip = true, pivot = Offset(8.8f, 9.2f))),
            IconPart(line = "M12 19.8L15.2 12.2C15.5 11.5 16.5 11.5 16.8 12.2L20 19.8M13.2 17.2H18.8", motion = IconMotion(flip = true, pivot = Offset(16f, 15.6f), delay = 0.25f)),
        )
    }

    // 状态

    /** 警告。 */
    val Warning by lazy {
        soft(
            "Warning",
            IconPart(body = "M9.7 6.59C11.13 4.11 12.87 4.11 14.3 6.59L19.5 15.61C20.93 18.09 20.05 19.6 17.2 19.6L6.8 19.6C3.95 19.6 3.07 18.09 4.5 15.61Z"),
            IconPart(line = "M12 9.4V13.2M12 16.2V16.25", inside = true, motion = IconMotion(shake = Offset(1.5f, 0f), times = 3)),
        )
    }
    /** 保护。 */
    val Shield by lazy { soft("Shield", IconPart(body = "M10.9 4.1C11.6 3.8 12.4 3.8 13.1 4.1L17.1 5.6C18.2 6 18.9 7 18.9 8.2V11.6C18.9 15.4 16.6 18.4 13.1 20C12.4 20.3 11.6 20.3 10.9 20C7.4 18.4 5.1 15.4 5.1 11.6V8.2C5.1 7 5.8 6 6.9 5.6Z", motion = IconMotion(squeeze = Offset(-0.12f, -0.12f)))) }
    /** 安全。 */
    val ShieldCheck by lazy {
        soft(
            "ShieldCheck",
            IconPart(body = "M10.9 4.1C11.6 3.8 12.4 3.8 13.1 4.1L17.1 5.6C18.2 6 18.9 7 18.9 8.2V11.6C18.9 15.4 16.6 18.4 13.1 20C12.4 20.3 11.6 20.3 10.9 20C7.4 18.4 5.1 15.4 5.1 11.6V8.2C5.1 7 5.8 6 6.9 5.6Z"),
            IconPart(line = "M8.7 12L11.1 14.3L15.3 9.7", inside = true, redraw = true),
        )
    }
    /** 已认证。 */
    val Verified by lazy {
        soft(
            "Verified",
            IconPart(body = "M10.6 4.18C11.34 3.61 12.66 3.61 13.4 4.18L13.4 4.18C14.13 4.74 15.62 5.36 16.54 5.48L16.54 5.48C17.46 5.6 18.4 6.54 18.52 7.46L18.52 7.46C18.64 8.38 19.26 9.87 19.82 10.6L19.82 10.6C20.39 11.34 20.39 12.66 19.82 13.4L19.82 13.4C19.26 14.13 18.64 15.62 18.52 16.54L18.52 16.54C18.4 17.46 17.46 18.4 16.54 18.52L16.54 18.52C15.62 18.64 14.13 19.26 13.4 19.82L13.4 19.82C12.66 20.39 11.34 20.39 10.6 19.82L10.6 19.82C9.87 19.26 8.38 18.64 7.46 18.52L7.46 18.52C6.54 18.4 5.6 17.46 5.48 16.54L5.48 16.54C5.36 15.62 4.74 14.13 4.18 13.4L4.18 13.4C3.61 12.66 3.61 11.34 4.18 10.6L4.18 10.6C4.74 9.87 5.36 8.38 5.48 7.46L5.48 7.46C5.6 6.54 6.54 5.6 7.46 5.48L7.46 5.48C8.38 5.36 9.87 4.74 10.6 4.18Z", motion = IconMotion(spin = 0.25f)),
            IconPart(line = "M8.6 12.3L11 14.6L15.4 9.7", inside = true, redraw = true),
        )
    }
    /** 闪电。 */
    val Bolt by lazy { soft("Bolt", IconPart(body = "M13.89 4.58C14.08 3.35 13.71 3.18 12.9 4.12L5.9 12.28C5.09 13.22 5.36 13.8 6.6 13.8L9 13.8C10.24 13.8 10.88 14.55 10.69 15.78L10.11 19.42C9.92 20.65 10.29 20.82 11.1 19.88L18.1 11.72C18.91 10.78 18.64 10.2 17.4 10.2L15 10.2C13.76 10.2 13.12 9.45 13.31 8.22Z", motion = IconMotion(squeeze = Offset(0f, 0.85f), pivot = Offset(13f, 3f)))) }
    /** 电量。 */
    val Battery by lazy {
        soft(
            "Battery",
            IconPart(body = "M3.4 10.6C3.4 8.73 4.93 7.2 6.8 7.2H14.8C16.67 7.2 18.2 8.73 18.2 10.6V13.4C18.2 15.27 16.67 16.8 14.8 16.8H6.8C4.93 16.8 3.4 15.27 3.4 13.4Z", line = "M20.8 10.8V13.2M7.4 10.8V13.2"),
            IconPart(line = "M10.8 10.8V13.2", inside = true, motion = IconMotion(grow = 0f, pivot = Offset(7.4f, 12f))),
            IconPart(line = "M14.2 10.8V13.2", inside = true, motion = IconMotion(grow = 0f, pivot = Offset(7.4f, 12f))),
        )
    }
    /** 无线网。 */
    val Wifi by lazy {
        soft(
            "Wifi",
            IconPart(line = "M12.35 17.4A0.35 0.35 0 1 1 11.65 17.4A0.35 0.35 0 1 1 12.35 17.4ZM12 17.4V17.45"),
            IconPart(line = "M7.2 13.6C8.5 12.3 10.2 11.6 12 11.6C13.8 11.6 15.5 12.3 16.8 13.6", redraw = true, motion = IconMotion(delay = 0.2f)),
            IconPart(line = "M3.8 10C6 7.8 8.9 6.6 12 6.6C15.1 6.6 18 7.8 20.2 10", redraw = true, motion = IconMotion(delay = 0.45f)),
        )
    }
    /** 信号。 */
    val Signal by lazy {
        soft(
            "Signal",
            IconPart(line = "M5.4 16V18.8", motion = IconMotion(squeeze = Offset(0f, 0.8f), pivot = Offset(12f, 18.8f))),
            IconPart(line = "M9.8 12.6V18.8", motion = IconMotion(squeeze = Offset(0f, 0.8f), pivot = Offset(12f, 18.8f), delay = 0.15f)),
            IconPart(line = "M14.2 9V18.8", motion = IconMotion(squeeze = Offset(0f, 0.8f), pivot = Offset(12f, 18.8f), delay = 0.3f)),
            IconPart(line = "M18.6 5.2V18.8", motion = IconMotion(squeeze = Offset(0f, 0.8f), pivot = Offset(12f, 18.8f), delay = 0.45f)),
        )
    }
    /** 多云。 */
    val Cloudy by lazy {
        soft(
            "Cloudy",
            IconPart(dot = "M20.5 6.2A3.5 3.5 0 1 1 13.5 6.2A3.5 3.5 0 1 1 20.5 6.2Z", window = "M12 -4H28V13H19.9C19.6 8.6 16.2 5 12 5Z", motion = IconMotion(from = Offset(-1f, 1.5f))),
            IconPart(body = "M7.2 20C5 20 3.3 18.3 3.3 16.2C3.3 14.3 4.7 12.7 6.5 12.4C6.9 9.4 9.2 7.2 12.1 7.2C14.9 7.2 17.1 9.1 17.6 11.8C19.1 12.3 20 13.8 20 15.5C20 18 18.1 20 15.7 20Z"),
        )
    }
    /** 云同步。 */
    val CloudSync by lazy {
        soft(
            "CloudSync",
            IconPart(body = "M7.6 18.6C5.4 18.6 3.7 16.9 3.7 14.8C3.7 12.9 5.1 11.3 6.9 11C7.3 8 9.6 5.8 12.5 5.8C15.3 5.8 17.5 7.7 18 10.4C19.5 10.9 20.4 12.4 20.4 14.1C20.4 16.6 18.5 18.6 16.1 18.6Z"),
            IconPart(line = "M9 11.7H15L13.6 10.3", inside = true, motion = IconMotion(hop = Offset(1.6f, 0f))),
            IconPart(line = "M15 14.9H9L10.4 16.3", inside = true, motion = IconMotion(hop = Offset(-1.6f, 0f))),
        )
    }
    /** 未连接。 */
    val CloudOff by lazy {
        soft(
            "CloudOff",
            IconPart(body = "M7.6 18.6C5.4 18.6 3.7 16.9 3.7 14.8C3.7 12.9 5.1 11.3 6.9 11C7.3 8 9.6 5.8 12.5 5.8C15.3 5.8 17.5 7.7 18 10.4C19.5 10.9 20.4 12.4 20.4 14.1C20.4 16.6 18.5 18.6 16.1 18.6Z"),
            IconPart(line = "M10.2 11.6L13.8 15.2M13.8 11.6L10.2 15.2", inside = true, motion = IconMotion(shake = Offset(1.4f, 0f), times = 3)),
        )
    }
    /** 等待。 */
    val Hourglass by lazy { soft("Hourglass", IconPart(body = "M7.4 4.4H16.6V6.8C16.6 9.2 13.6 10.4 13.6 12C13.6 13.6 16.6 14.8 16.6 17.2V19.6H7.4V17.2C7.4 14.8 10.4 13.6 10.4 12C10.4 10.4 7.4 9.2 7.4 6.8Z", line = "M5.8 4.4H18.2M5.8 19.6H18.2", motion = IconMotion(spin = 0.5f))) }
    /** 计时。 */
    val Timer by lazy {
        soft(
            "Timer",
            IconPart(body = "M19 13.2A7 7 0 1 1 5 13.2A7 7 0 1 1 19 13.2Z"),
            IconPart(line = "M12 9.6V13.2", inside = true, motion = IconMotion(spin = 1f, pivot = Offset(12f, 13.2f))),
            IconPart(line = "M10 3.4H14", motion = IconMotion(hop = Offset(0f, 1.1f))),
        )
    }
    /** 闹钟。 */
    val Alarm by lazy {
        soft(
            "Alarm",
            IconPart(body = "M19 12.9A7 7 0 1 1 5 12.9A7 7 0 1 1 19 12.9Z", line = "M12 9.2V13L14.4 14.6", motion = IconMotion(swing = 9f, pivot = Offset(12f, 12.9f), times = 4)),
            IconPart(line = "M3.8 7L6.8 4.4M20.2 7L17.2 4.4", motion = IconMotion(hop = Offset(0f, -1.3f), times = 4)),
        )
    }

    // 沟通

    /** 聊天。 */
    val Chat by lazy { soft("Chat", IconPart(body = "M4 8.8C4 6.5 5.7 4.8 8 4.8H16C18.3 4.8 20 6.5 20 8.8V13.2C20 15.5 18.3 17.2 16 17.2H11.8L8.1 19.8C7.4 20.3 6.5 19.8 6.5 18.9V16.9C5 16.3 4 14.9 4 13.2Z", motion = IconMotion(squeeze = Offset(0.4f, 0.4f), pivot = Offset(6.8f, 19.6f)))) }
    /** 评论。 */
    val Comment by lazy {
        soft(
            "Comment",
            IconPart(body = "M4 8.8C4 6.5 5.7 4.8 8 4.8H16C18.3 4.8 20 6.5 20 8.8V13.2C20 15.5 18.3 17.2 16 17.2H11.8L8.1 19.8C7.4 20.3 6.5 19.8 6.5 18.9V16.9C5 16.3 4 14.9 4 13.2Z"),
            IconPart(line = "M8.4 9.3H15.6", inside = true, redraw = true),
            IconPart(line = "M8.4 12.7H12.8", inside = true, redraw = true, motion = IconMotion(delay = 0.35f)),
        )
    }
    /** 反馈。 */
    val Feedback by lazy {
        soft(
            "Feedback",
            IconPart(body = "M4 8.8C4 6.5 5.7 4.8 8 4.8H16C18.3 4.8 20 6.5 20 8.8V13.2C20 15.5 18.3 17.2 16 17.2H11.8L8.1 19.8C7.4 20.3 6.5 19.8 6.5 18.9V16.9C5 16.3 4 14.9 4 13.2Z"),
            IconPart(line = "M12 8.2V11.2M12 13.9V13.95", inside = true, motion = IconMotion(shake = Offset(1.5f, 0f), times = 3)),
        )
    }
    /** 讨论。 */
    val Chats by lazy {
        soft(
            "Chats",
            IconPart(body = "M18.6 9.6C19.8 10.2 20.6 11.4 20.6 12.9V15C20.6 16.6 19.7 17.8 18.4 18.3V19.6C18.4 20.4 17.5 20.8 16.9 20.3L14.8 18.6H12.6C11.6 18.6 10.7 18.2 10.1 17.6", fill = "M18.6 9.6C19.8 10.2 20.6 11.4 20.6 12.9V15C20.6 16.6 19.7 17.8 18.4 18.3V19.6C18.4 20.4 17.5 20.8 16.9 20.3L14.8 18.6H12.6C11.6 18.6 10.7 18.2 10.1 17.6L12 13H16Z", motion = IconMotion(hop = Offset(0f, 1f))),
            IconPart(body = "M3.4 7.4C3.4 5.2 4.9 3.8 7 3.8H12C14.1 3.8 15.6 5.2 15.6 7.4V9.6C15.6 11.8 14.1 13.2 12 13.2H9.4L6.9 15C6.2 15.5 5.4 15 5.4 14.2V12.8C4.2 12.3 3.4 11.2 3.4 9.6Z", gap = true, motion = IconMotion(hop = Offset(0f, -1f))),
        )
    }
    /** 广播通知。 */
    val Megaphone by lazy {
        soft(
            "Megaphone",
            IconPart(body = "M4 10.3C4 8.9 4.9 8 6.3 8H8.7C9.2 8 9.6 7.9 10 7.7L14.1 5.4C15.2 4.8 16.4 5.6 16.4 6.8V15.4C16.4 16.6 15.2 17.4 14.1 16.8L10 14.5C9.6 14.3 9.2 14.2 8.7 14.2H6.3C4.9 14.2 4 13.3 4 11.9ZM7.2 14.4L8.2 18.4C8.4 19.4 9.2 19.9 10 19.7C10.9 19.5 11.3 18.7 11.1 17.8L10.5 15.2", motion = IconMotion(swing = -9f, pivot = Offset(6f, 14f))),
            IconPart(line = "M19.4 8.4C20.2 9.2 20.6 10.1 20.6 11.1C20.6 12.1 20.2 13 19.4 13.8", motion = IconMotion(hop = Offset(1.4f, 0f))),
        )
    }
    /** 提到。 */
    val At by lazy {
        soft(
            "At",
            IconPart(line = "M15.5 12A3.5 3.5 0 1 1 8.5 12A3.5 3.5 0 1 1 15.5 12Z"),
            IconPart(line = "M15.5 8.6V13.2C15.5 14.8 16.4 15.8 17.8 15.8C19.3 15.8 20.2 14.4 20.2 12C20.2 7.4 16.6 3.8 12 3.8C7.4 3.8 3.8 7.4 3.8 12C3.8 16.6 7.4 20.2 12 20.2C13.7 20.2 15.3 19.7 16.6 18.8", redraw = true),
        )
    }
    /** 电话。 */
    val Phone by lazy { soft("Phone", IconPart(body = "M7.2 4.2C8.1 3.9 9 4.3 9.4 5.2L10.6 7.9C10.9 8.6 10.7 9.4 10.1 9.9L8.9 10.9C9.7 12.7 11.3 14.3 13.1 15.1L14.1 13.9C14.6 13.3 15.4 13.1 16.1 13.4L18.8 14.6C19.7 15 20.1 15.9 19.8 16.8C19.3 18.8 17.6 20 15.6 19.7C9.8 18.9 5.1 14.2 4.3 8.4C4 6.4 5.2 4.7 7.2 4.2Z", motion = IconMotion(swing = 22f, times = 3))) }
    /** 表情。 */
    val Smile by lazy {
        soft(
            "Smile",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", line = "M8.3 13.8C9 15.3 10.4 16.2 12 16.2C13.6 16.2 15 15.3 15.7 13.8"),
            IconPart(line = "M9.1 9.2V9.6M14.9 9.2V9.6", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.95f), pivot = Offset(12f, 9.4f))),
        )
    }
    /** 群组。 */
    val People by lazy {
        soft(
            "People",
            IconPart(body = "M11.8 7.9A3.4 3.4 0 1 1 5 7.9A3.4 3.4 0 1 1 11.8 7.9ZM2.9 19.2C2.9 16.2 5.1 14.5 8.4 14.5C11.7 14.5 13.9 16.2 13.9 19.2C13.9 19.8 13.5 20.2 12.9 20.2H3.9C3.3 20.2 2.9 19.8 2.9 19.2Z"),
            IconPart(body = "M19.2 10A2.5 2.5 0 1 1 14.2 10A2.5 2.5 0 1 1 19.2 10ZM16.9 15.6C19.4 15.6 21 17 21 19.3C21 19.8 20.6 20.2 20.1 20.2H17.4", fill = "M19.2 10A2.5 2.5 0 1 1 14.2 10A2.5 2.5 0 1 1 19.2 10ZM15.95 15.6H16.9C19.4 15.6 21 17 21 19.3C21 19.8 20.6 20.2 20.1 20.2H16.45Z", motion = IconMotion(from = Offset(0.9f, 0f))),
        )
    }
    /** 找人。 */
    val PersonSearch by lazy {
        soft(
            "PersonSearch",
            IconPart(body = "M14 8A3.8 3.8 0 1 1 6.4 8A3.8 3.8 0 1 1 14 8Z", line = "M4 19.4C4.2 16.6 6.4 14.8 9.8 14.6"),
            IconPart(line = "M19 15.8A3 3 0 1 1 13 15.8A3 3 0 1 1 19 15.8ZM18.3 18.1L20.2 20", motion = IconMotion(orbit = 1.2f)),
        )
    }
    /** 已登记。 */
    val PersonCheck by lazy {
        soft(
            "PersonCheck",
            IconPart(body = "M14 8A3.8 3.8 0 1 1 6.4 8A3.8 3.8 0 1 1 14 8Z", line = "M4 19.4C4.3 16.3 6.8 14.6 10.2 14.6C10.8 14.6 11.4 14.7 12 14.8"),
            IconPart(line = "M13.6 17.4L16 19.6L20.2 14.8", redraw = true),
        )
    }
    /** 账号。 */
    val Account by lazy {
        soft(
            "Account",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", line = "M6.9 18C7.8 16.2 9.6 15.4 12 15.4C14.4 15.4 16.2 16.2 17.1 18"),
            IconPart(line = "M14.7 10A2.7 2.7 0 1 1 9.3 10A2.7 2.7 0 1 1 14.7 10Z", inside = true, motion = IconMotion(hop = Offset(0f, 1.2f))),
        )
    }
    /** 助手。 */
    val Robot by lazy {
        soft(
            "Robot",
            IconPart(body = "M4 12.6C4 10.07 6.07 8 8.6 8H15.4C17.93 8 20 10.07 20 12.6V14.8C20 17.33 17.93 19.4 15.4 19.4H8.6C6.07 19.4 4 17.33 4 14.8Z", line = "M12 7.8V5.4"),
            IconPart(dot = "M13.6 4A1.6 1.6 0 1 1 10.4 4A1.6 1.6 0 1 1 13.6 4Z", motion = IconMotion(swing = 20f, pivot = Offset(12f, 8f), times = 2)),
            IconPart(line = "M9 12.6V14.4M15 12.6V14.4", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.95f), pivot = Offset(12f, 13.5f), times = 2)),
        )
    }
    /** 喜欢。 */
    val Heart by lazy { soft("Heart", IconPart(body = "M12 19.9C11.5 19.9 11.1 19.7 10.7 19.4C7.6 17.1 3.8 13.7 3.8 9.5C3.8 6.8 5.8 4.7 8.3 4.7C9.9 4.7 11.2 5.5 12 6.8C12.8 5.5 14.1 4.7 15.7 4.7C18.2 4.7 20.2 6.8 20.2 9.5C20.2 13.7 16.4 17.1 13.3 19.4C12.9 19.7 12.5 19.9 12 19.9Z", motion = IconMotion(squeeze = Offset(-0.18f, -0.18f), times = 2))) }
    /** 书签。 */
    val Bookmark by lazy { soft("Bookmark", IconPart(body = "M6 7.8C6 5.6 7.4 4.2 9.6 4.2H14.4C16.6 4.2 18 5.6 18 7.8V18.3C18 19.6 16.6 20.3 15.5 19.5L12.9 17.6C12.4 17.2 11.6 17.2 11.1 17.6L8.5 19.5C7.4 20.3 6 19.6 6 18.3Z", motion = IconMotion(squeeze = Offset(0f, 0.45f), pivot = Offset(12f, 4.2f)))) }
    /** 旗帜。 */
    val Flag by lazy {
        soft(
            "Flag",
            IconPart(body = "M5.8 5.4C8 4.2 10 4.3 12 5.2C13.8 6 15.6 6.1 17.4 5.5C18.2 5.2 18.8 5.7 18.8 6.5V12.4C18.8 13.1 18.5 13.6 17.8 13.8C15.8 14.5 13.9 14.4 12 13.5C10 12.6 8 12.5 5.8 13.7Z", motion = IconMotion(squeeze = Offset(0.28f, 0f), pivot = Offset(5.8f, 9f), times = 2)),
            IconPart(line = "M5.8 4.2V20.2"),
        )
    }
    /** 不赞成。 */
    val ThumbDown by lazy {
        soft(
            "ThumbDown",
            IconPart(body = "M8.8 13.6L11.3 19C11.7 19.9 12.6 20.2 13.3 19.9C14.5 19.4 15.1 18.2 14.8 17L14.1 14.3L17.4 14.3C19 14.3 20.2 12.8 19.8 11.2L18.5 6.2C18.2 4.9 17.1 4 15.8 4L8.8 4Z", motion = IconMotion(tilt = 20f, pivot = Offset(8.8f, 4f))),
            IconPart(line = "M5 13L5 4.6"),
        )
    }
    /** 网络。 */
    val Globe by lazy {
        soft(
            "Globe",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", line = "M4 12H20"),
            IconPart(line = "M12 4C14.1 6.2 15.3 9 15.3 12C15.3 15 14.1 17.8 12 20C9.9 17.8 8.7 15 8.7 12C8.7 9 9.9 6.2 12 4", inside = true, motion = IconMotion(flip = true)),
        )
    }

    // 文件

    /** 文件。 */
    val File by lazy {
        soft(
            "File",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z"),
            IconPart(line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2", inside = true, motion = IconMotion(squeeze = Offset(0.6f, 0.6f), pivot = Offset(18.4f, 9.4f))),
        )
    }
    /** 文档。 */
    val FileText by lazy {
        soft(
            "FileText",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2"),
            IconPart(line = "M9 13H15", inside = true, redraw = true),
            IconPart(line = "M9 16.4H12.4", inside = true, redraw = true, motion = IconMotion(delay = 0.35f)),
        )
    }
    /** PDF。 */
    val FilePdf by lazy {
        soft(
            "FilePdf",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2"),
            IconPart(line = "M9 17C10.9 16.1 12.3 14 12.1 12.6C12 11.8 11.1 11.9 11.2 12.7C11.4 14.4 13 15.6 15 15.6", inside = true, redraw = true),
        )
    }
    /** 音频文件。 */
    val FileMusic by lazy {
        soft(
            "FileMusic",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2"),
            IconPart(line = "M11.9 16A1.3 1.3 0 1 1 9.3 16A1.3 1.3 0 1 1 11.9 16ZM11.9 16V12.4L14.4 13.4", inside = true, motion = IconMotion(swing = 24f, pivot = Offset(12f, 14.4f), times = 2)),
        )
    }
    /** 视频文件。 */
    val FileVideo by lazy {
        soft(
            "FileVideo",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2"),
            IconPart(line = "M10.2 12.8C10.2 12.18 10.52 12 11.05 12.32L13.95 14.08C14.48 14.4 14.48 14.8 13.95 15.12L11.05 16.88C10.52 17.2 10.2 17.02 10.2 16.4Z", window = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", inside = true, motion = IconMotion(through = Offset(13f, 0f))),
        )
    }
    /** 压缩包。 */
    val FileZip by lazy {
        soft(
            "FileZip",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2M9.2 7V7.05M9.2 10.2V10.25M9.2 13.4V13.45"),
            IconPart(line = "M9.2 16.4V17", inside = true, motion = IconMotion(hop = Offset(0f, -9f))),
        )
    }
    /** 打开的文件夹。 */
    val FolderOpen by lazy {
        soft(
            "FolderOpen",
            IconPart(line = "M4 13V8.4C4 6.6 5.4 5.2 7.2 5.2H9.1C9.9 5.2 10.6 5.5 11.1 6.1L12.3 7.3H15.8C17.4 7.3 18.5 8.3 18.8 10"),
            IconPart(body = "M6.6 12.6C7 11.2 8 10.4 9.4 10.4H18.8C20.4 10.4 21.3 11.7 20.8 13.2L19.8 16.4C19.3 18 18.2 18.8 16.6 18.8H6.8C5.1 18.8 4.2 17.5 4.7 16Z", motion = IconMotion(squeeze = Offset(0f, 0.45f), pivot = Offset(12f, 18.8f))),
        )
    }
    /** 附件。 */
    val Paperclip by lazy { soft("Paperclip", IconPart(line = "M18.8 11.4L12.2 18C10.3 19.9 7.3 19.9 5.5 18.1C3.7 16.3 3.7 13.3 5.6 11.4L12.4 4.6C13.7 3.3 15.7 3.3 16.9 4.5C18.1 5.7 18.1 7.7 16.8 9L10.2 15.6C9.6 16.2 8.6 16.2 8 15.6C7.4 15 7.4 14 8 13.4L13.8 7.6", redraw = true)) }
    /** 作业。 */
    val Clipboard by lazy {
        soft(
            "Clipboard",
            IconPart(body = "M9 5.4H8.6C6.6 5.4 5.2 6.8 5.2 8.8V16.8C5.2 18.8 6.6 20.2 8.6 20.2H15.4C17.4 20.2 18.8 18.8 18.8 16.8V8.8C18.8 6.8 17.4 5.4 15.4 5.4H15C15 6.4 14.4 7 13.4 7H10.6C9.6 7 9 6.4 9 5.4Z", line = "M9 5.4C9 4.4 9.6 3.8 10.6 3.8H13.4C14.4 3.8 15 4.4 15 5.4"),
            IconPart(line = "M9 11.6H15", inside = true, redraw = true),
            IconPart(line = "M9 15.4H12.6", inside = true, redraw = true, motion = IconMotion(delay = 0.35f)),
        )
    }
    /** 已提交。 */
    val ClipboardCheck by lazy {
        soft(
            "ClipboardCheck",
            IconPart(body = "M9 5.4H8.6C6.6 5.4 5.2 6.8 5.2 8.8V16.8C5.2 18.8 6.6 20.2 8.6 20.2H15.4C17.4 20.2 18.8 18.8 18.8 16.8V8.8C18.8 6.8 17.4 5.4 15.4 5.4H15C15 6.4 14.4 7 13.4 7H10.6C9.6 7 9 6.4 9 5.4Z", line = "M9 5.4C9 4.4 9.6 3.8 10.6 3.8H13.4C14.4 3.8 15 4.4 15 5.4"),
            IconPart(line = "M8.8 13.6L11.1 15.8L15.2 11.3", inside = true, redraw = true),
        )
    }
    /** 归档。 */
    val Archive by lazy {
        soft(
            "Archive",
            IconPart(body = "M5.4 9.4H18.6V16.2C18.6 18.4 17.2 19.8 15 19.8H9C6.8 19.8 5.4 18.4 5.4 16.2Z", line = "M10 13H14"),
            IconPart(line = "M3.6 6.4C3.6 5.3 4.5 4.4 5.6 4.4H18.4C19.5 4.4 20.4 5.3 20.4 6.4V7.2C20.4 8.3 19.5 9.2 18.4 9.2H5.6C4.5 9.2 3.6 8.3 3.6 7.2Z", motion = IconMotion(hop = Offset(0f, -1.4f), tilt = -9f, pivot = Offset(3.6f, 9.2f))),
        )
    }
    /** 包裹。 */
    val Box by lazy { soft("Box", IconPart(body = "M9.4 4.6C11.01 3.67 12.99 3.67 14.6 4.6L17.11 6.05C18.72 6.98 19.71 8.69 19.71 10.55L19.71 13.45C19.71 15.31 18.72 17.02 17.11 17.95L14.6 19.4C12.99 20.33 11.01 20.33 9.4 19.4L6.89 17.95C5.28 17.02 4.29 15.31 4.29 13.45L4.29 10.55C4.29 8.69 5.28 6.98 6.89 6.05Z", line = "M4.8 8L12 12.2L19.2 8M12 12.2V20.2", motion = IconMotion(squeeze = Offset(-0.1f, 0.16f), pivot = Offset(12f, 20.6f)))) }
    /** 图层。 */
    val Layers by lazy {
        soft(
            "Layers",
            IconPart(body = "M9.73 4.27C11.14 3.48 12.86 3.48 14.27 4.27L19.33 7.13C20.74 7.92 20.74 8.88 19.33 9.67L14.27 12.53C12.86 13.32 11.14 13.32 9.73 12.53L4.67 9.67C3.26 8.88 3.26 7.92 4.67 7.13Z", motion = IconMotion(hop = Offset(0f, -1.6f))),
            IconPart(line = "M4 12.6L10.8 16.4C11.6 16.8 12.4 16.8 13.2 16.4L20 12.6"),
            IconPart(line = "M4 16.4L10.8 20.2C11.6 20.6 12.4 20.6 13.2 20.2L20 16.4", motion = IconMotion(hop = Offset(0f, 1.2f))),
        )
    }
    /** 新闻。 */
    val News by lazy {
        soft(
            "News",
            IconPart(body = "M3.6 8.2C3.6 6.33 5.13 4.8 7 4.8H13.2C15.07 4.8 16.6 6.33 16.6 8.2V15.8C16.6 17.67 15.07 19.2 13.2 19.2H7C5.13 19.2 3.6 17.67 3.6 15.8Z", line = "M16.8 9.4H17.8C19.4 9.4 20.4 10.4 20.4 12V16.4C20.4 18.1 19.3 19.2 17.6 19.2H13.2"),
            IconPart(line = "M7.4 9H12.8", inside = true, redraw = true),
            IconPart(line = "M7.4 12.2H12.8", inside = true, redraw = true, motion = IconMotion(delay = 0.2f)),
            IconPart(line = "M7.4 15.4H10.2", inside = true, redraw = true, motion = IconMotion(delay = 0.4f)),
        )
    }
    /** 已排期。 */
    val CalendarCheck by lazy {
        soft(
            "CalendarCheck",
            IconPart(body = "M4.2 9.2C4.2 7.2 5.7 5.8 7.6 5.8H16.4C18.3 5.8 19.8 7.2 19.8 9.2V16.4C19.8 18.3 18.3 19.8 16.4 19.8H7.6C5.7 19.8 4.2 18.3 4.2 16.4Z", line = "M8.4 3.9V7.4M15.6 3.9V7.4M4.6 11H19.4"),
            IconPart(line = "M9.4 15.2L11.3 17L14.8 13.6", inside = true, redraw = true),
        )
    }
    /** 日程备注。 */
    val CalendarNote by lazy {
        soft(
            "CalendarNote",
            IconPart(body = "M4.2 9.2C4.2 7.2 5.7 5.8 7.6 5.8H16.4C18.3 5.8 19.8 7.2 19.8 9.2V16.4C19.8 18.3 18.3 19.8 16.4 19.8H7.6C5.7 19.8 4.2 18.3 4.2 16.4Z", line = "M8.4 3.9V7.4M15.6 3.9V7.4M4.6 11H19.4"),
            IconPart(line = "M8.4 14H15.6M8.4 16.8H12", inside = true, redraw = true),
        )
    }

    // 学习

    /** 课本。 */
    val Book by lazy { soft("Book", IconPart(body = "M5 7.2C5 5 6.4 3.6 8.6 3.6H16.8C18.1 3.6 19 4.5 19 5.8V18.4C19 19.6 18.2 20.4 17 20.4H7.8C6.2 20.4 5 19.3 5 17.8Z", line = "M5.4 16H18.6M9.4 8H14.6", motion = IconMotion(hop = Offset(0f, -1.5f), swing = 10f))) }
    /** 图书馆。 */
    val Library by lazy {
        soft(
            "Library",
            IconPart(line = "M3.4 8.8L10.7 4C11.5 3.5 12.5 3.5 13.3 4L20.6 8.8", motion = IconMotion(hop = Offset(0f, -0.9f))),
            IconPart(body = "M12 12.6C10.4 11.5 8.4 11 6 11C5.2 11 4.6 11.5 4.6 12.3V17.4C4.6 18.2 5.2 18.7 6 18.7C8.4 18.7 10.4 19.3 12 20.4C13.6 19.3 15.6 18.7 18 18.7C18.8 18.7 19.4 18.2 19.4 17.4V12.3C19.4 11.5 18.8 11 18 11C15.6 11 13.6 11.5 12 12.6Z", line = "M12 14V18.6"),
        )
    }
    /** 阅读。 */
    val Read by lazy {
        soft(
            "Read",
            IconPart(body = "M12 12.6C10.2 11.3 7.9 10.7 5.2 10.7C4.4 10.7 3.8 11.2 3.8 12V17.2C3.8 18 4.4 18.5 5.2 18.5C7.9 18.5 10.2 19.1 12 20.4C13.8 19.1 16.1 18.5 18.8 18.5C19.6 18.5 20.2 18 20.2 17.2V12C20.2 11.2 19.6 10.7 18.8 10.7C16.1 10.7 13.8 11.3 12 12.6Z", line = "M12 14V18.6"),
            IconPart(dot = "M14.7 7.2A2.7 2.7 0 1 1 9.3 7.2A2.7 2.7 0 1 1 14.7 7.2Z", motion = IconMotion(from = Offset(0f, -1.4f))),
        )
    }
    /** 笔记。 */
    val Notebook by lazy {
        soft(
            "Notebook",
            IconPart(body = "M16.4 8.6V7.4C16.4 5.2 15 3.8 12.8 3.8H7.4C5.2 3.8 3.8 5.2 3.8 7.4V16.6C3.8 18.8 5.2 20.2 7.4 20.2H8.6", line = "M7.6 8.2H12.6M7.6 12H10", fill = "M3.8 7.4C3.8 5.42 5.42 3.8 7.4 3.8H12.8C14.78 3.8 16.4 5.42 16.4 7.4V16.6C16.4 18.58 14.78 20.2 12.8 20.2H7.4C5.42 20.2 3.8 18.58 3.8 16.6Z"),
            IconPart(body = "M18.3 10.3C19 9.6 20.1 9.6 20.8 10.3C21.5 11 21.5 12.1 20.8 12.8L14.6 19C14.3 19.3 14 19.4 13.6 19.5L11.2 19.9L11.6 17.5C11.7 17.1 11.8 16.8 12.1 16.5Z", gap = true, motion = IconMotion(orbit = 1.4f)),
        )
    }
    /** 学校。 */
    val School by lazy {
        soft(
            "School",
            IconPart(body = "M10.4 5.1C11.4 4.6 12.6 4.6 13.6 5.1L20.4 8.5C21.8 9.2 21.8 10.4 20.4 11.1L13.6 14.5C12.6 15 11.4 15 10.4 14.5L3.6 11.1C2.2 10.4 2.2 9.2 3.6 8.5Z", gap = true, motion = IconMotion(hop = Offset(0f, -1.8f))),
            IconPart(line = "M6.4 13.2V15.8C6.4 17.8 8.8 19.3 12 19.3C15.2 19.3 17.6 17.8 17.6 15.8V13.2"),
            IconPart(line = "M20.8 10.6V15.6", motion = IconMotion(hop = Offset(0f, -1.8f), swing = 26f, pivot = Offset(20.8f, 10f))),
        )
    }
    /** 教室。 */
    val Board by lazy {
        soft(
            "Board",
            IconPart(body = "M3.6 7.8C3.6 5.93 5.13 4.4 7 4.4H17C18.87 4.4 20.4 5.93 20.4 7.8V12.2C20.4 14.07 18.87 15.6 17 15.6H7C5.13 15.6 3.6 14.07 3.6 12.2Z", line = "M8.8 15.8L7.4 19.8M15.2 15.8L16.6 19.8M7.8 8.2H16.2M7.8 11.8H9.8"),
            IconPart(dot = "M16.9 11.8A1.5 1.5 0 1 1 13.9 11.8A1.5 1.5 0 1 1 16.9 11.8Z", inside = true, motion = IconMotion(from = Offset(-2.4f, 0f))),
        )
    }
    /** 门。 */
    val Door by lazy {
        soft(
            "Door",
            IconPart(body = "M6.8 19.8V7.6C6.8 5.4 8.2 4 10.4 4H13.6C15.8 4 17.2 5.4 17.2 7.6V19.8Z", line = "M13.8 11.8V12.6", motion = IconMotion(squeeze = Offset(0.6f, 0f), pivot = Offset(6.8f, 12f))),
            IconPart(line = "M4.2 19.8H19.8"),
        )
    }
    /** 测验。 */
    val Quiz by lazy {
        soft(
            "Quiz",
            IconPart(body = "M5.2 7.4C5.2 5.42 6.82 3.8 8.8 3.8H15.2C17.18 3.8 18.8 5.42 18.8 7.4V16.6C18.8 18.58 17.18 20.2 15.2 20.2H8.8C6.82 20.2 5.2 18.58 5.2 16.6Z", line = "M12.2 8H15.4M12.2 12H15.4M12.2 16H15.4M8.6 8V8.05M8.6 16V16.05"),
            IconPart(dot = "M10.2 12A1.6 1.6 0 1 1 7 12A1.6 1.6 0 1 1 10.2 12Z", inside = true, motion = IconMotion(from = Offset(0f, -4f))),
        )
    }
    /** 实验。 */
    val Flask by lazy {
        soft(
            "Flask",
            IconPart(body = "M9.8 4.4H14.2V8.4C14.2 9 14.4 9.5 14.7 10L18.4 16C19.5 17.8 18.3 20 16.2 20H7.8C5.7 20 4.5 17.8 5.6 16L9.3 10C9.6 9.5 9.8 9 9.8 8.4Z", line = "M8.4 4.2H15.6", motion = IconMotion(swing = 16f, pivot = Offset(12f, 5f))),
            IconPart(line = "M8 14.6H16", inside = true, motion = IconMotion(swing = -14f, pivot = Offset(12f, 14.6f))),
        )
    }
    /** 科研。 */
    val Atom by lazy {
        soft(
            "Atom",
            IconPart(line = "M18.51 18.51C17.06 19.95 12.98 18.21 9.38 14.62C5.79 11.02 4.05 6.94 5.49 5.49C6.94 4.05 11.02 5.79 14.62 9.38C18.21 12.98 19.95 17.06 18.51 18.51ZM18.51 5.49C19.95 6.94 18.21 11.02 14.62 14.62C11.02 18.21 6.94 19.95 5.49 18.51C4.05 17.06 5.79 12.98 9.38 9.38C12.98 5.79 17.06 4.05 18.51 5.49Z", motion = IconMotion(spin = 0.5f)),
            IconPart(line = "M12.35 12A0.35 0.35 0 1 1 11.65 12A0.35 0.35 0 1 1 12.35 12ZM12 12V12.05"),
        )
    }
    /** 公式。 */
    val Sigma by lazy { soft("Sigma", IconPart(line = "M17.6 7.6V7C17.6 6 17 5.4 16 5.4H7.4L13 12L7.4 18.6H16C17 18.6 17.6 18 17.6 17V16.4", redraw = true)) }
    /** 计算。 */
    val Calculator by lazy {
        soft(
            "Calculator",
            IconPart(body = "M5.2 7.4C5.2 5.42 6.82 3.8 8.8 3.8H15.2C17.18 3.8 18.8 5.42 18.8 7.4V16.6C18.8 18.58 17.18 20.2 15.2 20.2H8.8C6.82 20.2 5.2 18.58 5.2 16.6Z", line = "M9 8H15"),
            IconPart(line = "M9 12.2V12.25", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(9f, 12.2f))),
            IconPart(line = "M12 12.2V12.25", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(12f, 12.2f), delay = 0.12f)),
            IconPart(line = "M15 12.2V12.25", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(15f, 12.2f), delay = 0.24f)),
            IconPart(line = "M9 15.8V15.85", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(9f, 15.8f), delay = 0.36f)),
            IconPart(line = "M12 15.8V15.85", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(12f, 15.8f), delay = 0.48f)),
            IconPart(line = "M15 15.8V15.85", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(15f, 15.8f), delay = 0.6f)),
        )
    }
    /** 代码。 */
    val Code by lazy {
        soft(
            "Code",
            IconPart(line = "M7.8 7.6L3.6 12L7.8 16.4", motion = IconMotion(hop = Offset(-2f, 0f))),
            IconPart(line = "M16.2 7.6L20.4 12L16.2 16.4", motion = IconMotion(hop = Offset(2f, 0f))),
            IconPart(line = "M13.4 5.6L10.6 18.4", motion = IconMotion(tilt = 16f)),
        )
    }
    /** 芯片。 */
    val Chip by lazy {
        soft(
            "Chip",
            IconPart(body = "M6.2 9.6C6.2 7.73 7.73 6.2 9.6 6.2H14.4C16.27 6.2 17.8 7.73 17.8 9.6V14.4C17.8 16.27 16.27 17.8 14.4 17.8H9.6C7.73 17.8 6.2 16.27 6.2 14.4Z", line = "M9.4 3.6V6M14.6 3.6V6M9.4 18V20.4M14.6 18V20.4M3.6 9.4H6M3.6 14.6H6M18 9.4H20.4M18 14.6H20.4"),
            IconPart(line = "M10.2 11.2C10.2 10.65 10.65 10.2 11.2 10.2H12.8C13.35 10.2 13.8 10.65 13.8 11.2V12.8C13.8 13.35 13.35 13.8 12.8 13.8H11.2C10.65 13.8 10.2 13.35 10.2 12.8Z", inside = true, motion = IconMotion(squeeze = Offset(0.5f, 0.5f), times = 2)),
        )
    }
    /** 荣誉。 */
    val Medal by lazy {
        soft(
            "Medal",
            IconPart(line = "M8.2 13.8L7.4 18.8C7.3 19.7 8 20.2 8.8 19.8L12 18.2L15.2 19.8C16 20.2 16.7 19.7 16.6 18.8L15.8 13.8"),
            IconPart(body = "M17.6 9.4A5.6 5.6 0 1 1 6.4 9.4A5.6 5.6 0 1 1 17.6 9.4Z", motion = IconMotion(flip = true, pivot = Offset(12f, 9.4f))),
        )
    }
    /** 交作业。 */
    val HandIn by lazy {
        soft(
            "HandIn",
            IconPart(body = "M6.8 12.6V6.4C6.8 4.6 8 3.4 9.8 3.4H14.2C16 3.4 17.2 4.6 17.2 6.4V12.6", line = "M10.4 7.8H13.6", fill = "M6.8 16V6.4C6.8 4.6 8 3.4 9.8 3.4H14.2C16 3.4 17.2 4.6 17.2 6.4V16Z", motion = IconMotion(hop = Offset(0f, -2f))),
            IconPart(body = "M3.8 12.6H7.4C8 12.6 8.4 12.9 8.7 13.4L9.3 14.6C9.6 15.1 10 15.4 10.6 15.4H13.4C14 15.4 14.4 15.1 14.7 14.6L15.3 13.4C15.6 12.9 16 12.6 16.6 12.6H20.2V17C20.2 19.2 18.8 20.6 16.6 20.6H7.4C5.2 20.6 3.8 19.2 3.8 17Z", gap = true),
        )
    }
    /** 成绩。 */
    val Grade by lazy {
        soft(
            "Grade",
            IconPart(body = "M3.6 8.6C3.6 6.62 5.22 5 7.2 5H12.6C14.58 5 16.2 6.62 16.2 8.6V16.8C16.2 18.78 14.58 20.4 12.6 20.4H7.2C5.22 20.4 3.6 18.78 3.6 16.8Z", line = "M7 16.4L9.3 10.3C9.5 9.7 10.3 9.7 10.5 10.3L12.8 16.4M7.9 14.2H11.9"),
            IconPart(line = "M19.8 3.4V7.4M17.8 5.4H21.8", motion = IconMotion(hop = Offset(0f, -1.6f))),
        )
    }
    /** 统计。 */
    val Chart by lazy {
        soft(
            "Chart",
            IconPart(body = "M4.2 8.4C4.2 6.09 6.09 4.2 8.4 4.2H15.6C17.91 4.2 19.8 6.09 19.8 8.4V15.6C19.8 17.91 17.91 19.8 15.6 19.8H8.4C6.09 19.8 4.2 17.91 4.2 15.6Z"),
            IconPart(line = "M8.3 13V15.8", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.85f), pivot = Offset(12f, 15.8f))),
            IconPart(line = "M12 8.2V15.8", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.85f), pivot = Offset(12f, 15.8f), delay = 0.18f)),
            IconPart(line = "M15.7 11V15.8", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.85f), pivot = Offset(12f, 15.8f), delay = 0.36f)),
        )
    }
    /** 占比。 */
    val Pie by lazy {
        soft(
            "Pie",
            IconPart(body = "M10.6 6.6C10.6 5.6 9.7 4.9 8.8 5.3C5.8 6.4 3.8 9.2 3.8 12.5C3.8 16.7 7.2 20.2 11.5 20.2C14.8 20.2 17.6 18.2 18.7 15.2C19.1 14.3 18.4 13.4 17.4 13.4H12.4C11.3 13.4 10.6 12.7 10.6 11.6Z"),
            IconPart(line = "M14.4 5.1C14.4 4.2 15.2 3.6 16 3.9C17.9 4.6 19.4 6.1 20.1 8C20.4 8.8 19.8 9.6 18.9 9.6H15.6C14.9 9.6 14.4 9.1 14.4 8.4Z", motion = IconMotion(hop = Offset(1.7f, -1.7f))),
        )
    }
    /** 上涨。 */
    val TrendUp by lazy { soft("TrendUp", IconPart(line = "M3.8 16.8L8.4 12.2C8.9 11.7 9.7 11.7 10.2 12.2L12.2 14.2C12.7 14.7 13.5 14.7 14 14.2L20 8.2M15.2 7.6H20.4V12.8", redraw = true)) }
    /** 下降。 */
    val TrendDown by lazy { soft("TrendDown", IconPart(line = "M3.8 7.2L8.4 11.8C8.9 12.3 9.7 12.3 10.2 11.8L12.2 9.8C12.7 9.3 13.5 9.3 14 9.8L20 15.8M15.2 16.4L20.4 16.4L20.4 11.2", redraw = true)) }
    /** 楼宇。 */
    val Building by lazy {
        soft(
            "Building",
            IconPart(body = "M4.8 20V7.4C4.8 5.3 6.1 4 8.2 4H10.8C12.9 4 14.2 5.3 14.2 7.4V20Z", line = "M14.4 9.6H16C18 9.6 19.2 10.8 19.2 12.8V20M3.2 20H20.8"),
            IconPart(line = "M8.4 15.8H10.6", inside = true, redraw = true),
            IconPart(line = "M8.4 12H10.6", inside = true, redraw = true, motion = IconMotion(delay = 0.25f)),
            IconPart(line = "M8.4 8.2H10.6", inside = true, redraw = true, motion = IconMotion(delay = 0.5f)),
        )
    }
    /** 场馆。 */
    val Landmark by lazy {
        soft(
            "Landmark",
            IconPart(body = "M9.85 4.26C11.18 3.36 12.82 3.36 14.15 4.26L19.85 8.14C21.18 9.04 21.01 9.6 19.4 9.6L4.6 9.6C2.99 9.6 2.82 9.04 4.15 8.14Z", motion = IconMotion(hop = Offset(0f, -1f))),
            IconPart(line = "M4.2 19.8H19.8"),
            IconPart(line = "M6.2 12.8V16.6", motion = IconMotion(squeeze = Offset(0f, 0.8f), pivot = Offset(12f, 16.6f))),
            IconPart(line = "M12 12.8V16.6", motion = IconMotion(squeeze = Offset(0f, 0.8f), pivot = Offset(12f, 16.6f), delay = 0.15f)),
            IconPart(line = "M17.8 12.8V16.6", motion = IconMotion(squeeze = Offset(0f, 0.8f), pivot = Offset(12f, 16.6f), delay = 0.3f)),
        )
    }
    /** 证件。 */
    val IdCard by lazy { soft("IdCard", IconPart(body = "M5.2 7.4C5.2 5.2 7 3.4 9.2 3.4H14.8C17 3.4 18.8 5.2 18.8 7.4V16.8C18.8 19 17 20.8 14.8 20.8H9.2C7 20.8 5.2 19 5.2 16.8Z", line = "M8 20.6C8 18.4 9.6 17 12 17C14.4 17 16 18.4 16 20.6M10.4 7H13.6", dot = "M14.2 12.6A2.2 2.2 0 1 1 9.8 12.6A2.2 2.2 0 1 1 14.2 12.6Z", motion = IconMotion(swing = 13f, pivot = Offset(12f, 3.4f)))) }
    /** 插件。 */
    val Puzzle by lazy { soft("Puzzle", IconPart(body = "M4.8 10C4.8 8.4 5.8 7.4 7.4 7.4H8.9C8.3 5.5 9.4 3.8 11.2 3.8C13 3.8 14.1 5.5 13.5 7.4H14.8C16.4 7.4 17.4 8.4 17.4 10V11.1C19.1 10.6 20.6 11.7 20.6 13.5C20.6 15.3 19.1 16.4 17.4 15.9V17.4C17.4 19 16.4 20 14.8 20H7.4C5.8 20 4.8 19 4.8 17.4V15.9C6.6 16.3 8 15.2 8 13.5C8 11.8 6.6 10.7 4.8 11.1Z", motion = IconMotion(hop = Offset(3f, -3f), tilt = 18f))) }

    // 生活

    /** 用餐。 */
    val Meal by lazy {
        soft(
            "Meal",
            IconPart(dot = "M11.6 7.6A2.6 2.6 0 1 1 6.4 7.6A2.6 2.6 0 1 1 11.6 7.6Z", window = "M-4 -4H28V11.6H-4Z", motion = IconMotion(from = Offset(0f, 3.8f))),
            IconPart(body = "M4.7 12.8H19.3C20 12.8 20.5 13.4 20.3 14.1C19.5 17.8 16.8 20.4 13.4 20.4H10.6C7.2 20.4 4.5 17.8 3.7 14.1C3.5 13.4 4 12.8 4.7 12.8Z", line = "M14.2 10.6L17.6 3.4M17.6 10.6L20.6 4.6"),
        )
    }
    /** 咖啡。 */
    val Cup by lazy {
        soft(
            "Cup",
            IconPart(line = "M8.4 5.8V4.4", window = "M-4 -4H28V6.9H-4Z", motion = IconMotion(through = Offset(0f, -7f))),
            IconPart(line = "M12.4 5.8V4.4", window = "M-4 -4H28V6.9H-4Z", motion = IconMotion(through = Offset(0f, -7f), delay = 0.2f)),
            IconPart(body = "M4.4 10.2C4.4 9.3 4.9 8.8 5.8 8.8H15C15.9 8.8 16.4 9.3 16.4 10.2V14.8C16.4 17.6 14.6 19.4 11.8 19.4H9C6.2 19.4 4.4 17.6 4.4 14.8Z", line = "M16.6 10.6H17.2C19 10.6 20.2 11.6 20.2 13.1C20.2 14.6 19 15.6 17.2 15.6H16.4"),
        )
    }
    /** 购物。 */
    val Bag by lazy { soft("Bag", IconPart(body = "M7.6 7.8H16.4C17.8 7.8 18.8 8.7 18.9 10L19.5 16.3C19.7 18.5 18.2 20.2 16 20.2H8C5.8 20.2 4.3 18.5 4.5 16.3L5.1 10C5.2 8.7 6.2 7.8 7.6 7.8Z", line = "M8.6 11V7.2C8.6 5.2 10 3.8 12 3.8C14 3.8 15.4 5.2 15.4 7.2V11", motion = IconMotion(swing = 15f, pivot = Offset(12f, 3.8f)))) }
    /** 钱包。 */
    val Wallet by lazy {
        soft(
            "Wallet",
            IconPart(body = "M6.4 10V6.4C6.4 4.8 7.5 3.8 9 3.8H15C16.5 3.8 17.6 4.8 17.6 6.4V10", fill = "M6.4 10V6.4C6.4 4.8 7.5 3.8 9 3.8H15C16.5 3.8 17.6 4.8 17.6 6.4V10Z", window = "M-4 -4H28V7.6H-4Z", motion = IconMotion(from = Offset(0f, 1.5f))),
            IconPart(body = "M3.8 12C3.8 10.02 5.42 8.4 7.4 8.4H16.6C18.58 8.4 20.2 10.02 20.2 12V16.8C20.2 18.78 18.58 20.4 16.6 20.4H7.4C5.42 20.4 3.8 18.78 3.8 16.8Z", line = "M20 12.4H16.8C15.6 12.4 14.8 13.2 14.8 14.4C14.8 15.6 15.6 16.4 16.8 16.4H20", gap = true),
        )
    }
    /** 缴费。 */
    val Coin by lazy { soft("Coin", IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", line = "M9.2 7.8L12 11.4L14.8 7.8M12 11.4V16.4M9.4 13H14.6", motion = IconMotion(hop = Offset(0f, -2.4f), flip = true))) }
    /** 地铁。 */
    val Train by lazy {
        soft(
            "Train",
            IconPart(line = "M8.2 17L6.4 20M15.8 17L17.6 20"),
            IconPart(body = "M5.2 8.2C5.2 5.78 7.18 3.8 9.6 3.8H14.4C16.82 3.8 18.8 5.78 18.8 8.2V12.4C18.8 14.82 16.82 16.8 14.4 16.8H9.6C7.18 16.8 5.2 14.82 5.2 12.4Z", line = "M5.4 11H18.6M8.9 13.9V13.95M15.1 13.9V13.95", motion = IconMotion(squeeze = Offset(0.4f, 0.4f), pivot = Offset(12f, 16.8f))),
        )
    }
    /** 飞机。 */
    val Plane by lazy { soft("Plane", IconPart(body = "M18.51 5.49C19.35 6.34 19.07 7.62 18.01 8.68L15.75 10.94L17.3 17.87C17.44 18.58 17.3 19.14 16.81 19.64L16.67 19.78C16.17 20.27 15.46 20.13 15.11 19.5L12.35 14.33L9.95 16.74L10.16 18.79C10.23 19.28 10.09 19.57 9.81 19.85C9.38 20.27 8.75 20.2 8.46 19.64L6.98 17.02L4.36 15.54C3.8 15.25 3.73 14.62 4.15 14.19C4.43 13.91 4.72 13.77 5.21 13.84L7.26 14.05L9.67 11.65L4.5 8.89C3.87 8.54 3.73 7.83 4.22 7.33L4.36 7.19C4.86 6.7 5.42 6.56 6.13 6.7L13.06 8.25L15.32 5.99C16.38 4.93 17.66 4.65 18.51 5.49Z", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(26f, -26f)))) }
    /** 住宿。 */
    val Bed by lazy {
        soft(
            "Bed",
            IconPart(line = "M3.6 6.2V19M3.6 16H20.4V19"),
            IconPart(dot = "M8.8 12.7A1.9 1.9 0 1 1 5 12.7A1.9 1.9 0 1 1 8.8 12.7Z"),
            IconPart(body = "M10.4 15.8V13.4C10.4 11.6 11.6 10.4 13.4 10.4H15.4C18.4 10.4 20.4 12.4 20.4 15.2V15.8Z", motion = IconMotion(hop = Offset(0f, -0.9f))),
        )
    }
    /** 地图。 */
    val Map by lazy { soft("Map", IconPart(body = "M3.8 8.1C3.8 7.2 4.2 6.6 5.1 6.3L8.1 5C8.7 4.8 9.3 4.8 9.9 5L14.1 6.6C14.7 6.8 15.3 6.8 15.9 6.6L18.2 5.7C19.2 5.3 20.2 6 20.2 7.1V15.9C20.2 16.8 19.8 17.4 18.9 17.7L15.9 19C15.3 19.2 14.7 19.2 14.1 19L9.9 17.4C9.3 17.2 8.7 17.2 8.1 17.4L5.8 18.3C4.8 18.7 3.8 18 3.8 16.9Z", line = "M9 5V17M15 7V19", motion = IconMotion(squeeze = Offset(0.45f, 0f)))) }
    /** 路线。 */
    val Route by lazy {
        soft(
            "Route",
            IconPart(line = "M19.6 20.2H6.6C5 20.2 3.9 19.2 3.9 17.7C3.9 16.2 5 15.2 6.6 15.2H12.4", trace = true),
            IconPart(body = "M12.4 11.9C11.9 11.9 11.6 11.7 11.3 11.4C9.7 9.8 8.5 8.2 8.5 6.5C8.5 4.3 10.2 2.6 12.4 2.6C14.6 2.6 16.3 4.3 16.3 6.5C16.3 8.2 15.1 9.8 13.5 11.4C13.2 11.7 12.9 11.9 12.4 11.9Z", line = "M12.9 6.6A0.5 0.5 0 1 1 11.9 6.6A0.5 0.5 0 1 1 12.9 6.6ZM12.4 6.6V6.65", motion = IconMotion(hop = Offset(0f, -1.5f))),
        )
    }
    /** 发现。 */
    val Compass by lazy {
        soft(
            "Compass",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M15.31 8.11C15.99 7.79 16.21 8.01 15.89 8.69L14.11 12.51C13.79 13.19 13.19 13.79 12.51 14.11L8.69 15.89C8.01 16.21 7.79 15.99 8.11 15.31L9.89 11.49C10.21 10.81 10.81 10.21 11.49 9.89Z", inside = true, motion = IconMotion(spin = 1f)),
        )
    }
    /** 定位。 */
    val Locate by lazy {
        soft(
            "Locate",
            IconPart(body = "M17.8 12A5.8 5.8 0 1 1 6.2 12A5.8 5.8 0 1 1 17.8 12Z"),
            IconPart(line = "M12 3.4V6M12 18V20.6M3.4 12H6M18 12H20.6", motion = IconMotion(spin = 0.25f)),
            IconPart(line = "M12.35 12A0.35 0.35 0 1 1 11.65 12A0.35 0.35 0 1 1 12.35 12ZM12 12V12.05", inside = true, motion = IconMotion(squeeze = Offset(-0.6f, -0.6f))),
        )
    }
    /** 晴天。 */
    val Sun by lazy {
        soft(
            "Sun",
            IconPart(body = "M15.9 12A3.9 3.9 0 1 1 8.1 12A3.9 3.9 0 1 1 15.9 12Z"),
            IconPart(line = "M18.9 12L20.5 12M16.88 16.88L18.01 18.01M12 18.9L12 20.5M7.12 16.88L5.99 18.01M5.1 12L3.5 12M7.12 7.12L5.99 5.99M12 5.1L12 3.5M16.88 7.12L18.01 5.99", motion = IconMotion(spin = 0.25f)),
        )
    }
    /** 深色。 */
    val Moon by lazy {
        soft(
            "Moon",
            IconPart(body = "M19.2 13.7C20 13.4 20.7 14.1 20.3 14.9C19.1 18.1 16 20.2 12.4 20.2C7.7 20.2 3.8 16.4 3.8 11.7C3.8 8.1 5.9 5 9.1 3.7C9.9 3.3 10.6 4 10.3 4.8C9.9 5.7 9.8 6.6 9.8 7.5C9.8 11.2 12.7 14.1 16.4 14.1C17.4 14.1 18.3 14 19.2 13.7Z", motion = IconMotion(swing = 16f)),
            IconPart(dot = "M16.1 4.1C16.3 3.3 17.3 3.3 17.5 4.1C17.8 5.6 18.4 6.2 19.9 6.5C20.7 6.7 20.7 7.7 19.9 7.9C18.4 8.2 17.8 8.8 17.5 10.3C17.3 11.1 16.3 11.1 16.1 10.3C15.8 8.8 15.2 8.2 13.7 7.9C12.9 7.7 12.9 6.7 13.7 6.5C15.2 6.2 15.8 5.6 16.1 4.1Z", motion = IconMotion(from = Offset(2f, -1.6f))),
        )
    }
    /** 水滴。 */
    val Drop by lazy { soft("Drop", IconPart(body = "M10.6 4.6C11.4 3.7 12.6 3.7 13.4 4.6C15.6 7.1 18.4 10.6 18.4 13.9C18.4 17.5 15.6 20.2 12 20.2C8.4 20.2 5.6 17.5 5.6 13.9C5.6 10.6 8.4 7.1 10.6 4.6Z", line = "M9 14.2C9.1 15.8 10.2 16.9 11.8 17", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(0f, 24f)))) }
    /** 雨伞。 */
    val Umbrella by lazy {
        soft(
            "Umbrella",
            IconPart(line = "M12 13V17.6C12 19 12.9 20 14.1 20C15.3 20 16.2 19.1 16.2 17.9"),
            IconPart(body = "M3.8 11.9C3.9 7.6 7.4 4.4 12 4.4C16.6 4.4 20.1 7.6 20.2 11.9C20.2 12.4 19.9 12.7 19.4 12.7H4.6C4.1 12.7 3.8 12.4 3.8 11.9Z", motion = IconMotion(squeeze = Offset(0.8f, -0.15f), pivot = Offset(12f, 4.4f))),
        )
    }
    /** 公园。 */
    val Tree by lazy { soft("Tree", IconPart(body = "M12 3.8C14.6 3.8 16.6 5.6 16.8 8C18.6 8.6 19.6 10 19.6 11.8C19.6 14.2 17.8 15.8 15.4 15.8H8.6C6.2 15.8 4.4 14.2 4.4 11.8C4.4 10 5.4 8.6 7.2 8C7.4 5.6 9.4 3.8 12 3.8Z", line = "M12 20.4V10.4M12 14L14.4 11.8", motion = IconMotion(swing = 9f, pivot = Offset(12f, 20.4f)))) }
    /** 花。 */
    val Flower by lazy {
        soft(
            "Flower",
            IconPart(line = "M12 14.4V20.2M12 20.2C9.2 20.2 7 18.8 6.2 16.6M12 20.2C14.8 20.2 17 18.8 17.8 16.6"),
            IconPart(body = "M6.8 6.6C6.8 5.8 7.4 5.4 8.1 5.7C8.8 6 9.4 6.5 9.9 7.1C10.2 6 10.6 5.1 11.2 4.3C11.6 3.7 12.4 3.7 12.8 4.3C13.4 5.1 13.8 6 14.1 7.1C14.6 6.5 15.2 6 15.9 5.7C16.6 5.4 17.2 5.8 17.2 6.6V9.2C17.2 12.2 15 14.2 12 14.2C9 14.2 6.8 12.2 6.8 9.2Z", motion = IconMotion(squeeze = Offset(0.5f, -0.08f), pivot = Offset(12f, 14.2f))),
        )
    }
    /** 风景。 */
    val Mountain by lazy {
        soft(
            "Mountain",
            IconPart(line = "M17.6 6.2A0.8 0.8 0 1 1 16 6.2A0.8 0.8 0 1 1 17.6 6.2ZM16.8 6.2V6.25", motion = IconMotion(hop = Offset(0f, 6.4f))),
            IconPart(body = "M3.8 16.2L7.9 9C8.7 7.6 10.6 7.6 11.4 9L13.4 12.4L13.8 11.9C14.6 10.8 16.2 10.8 16.9 11.9L20.1 16.4C21 17.8 20.1 19.4 18.5 19.4H5.6C4 19.4 3 17.6 3.8 16.2Z", gap = true),
        )
    }
    /** 船。 */
    val Boat by lazy { soft("Boat", IconPart(body = "M4.8 14.8H19.2C20 14.8 20.5 15.6 20.1 16.3L19.3 17.8C18.6 19.1 17.6 19.8 16.2 19.8H7.8C6.4 19.8 5.4 19.1 4.7 17.8L3.9 16.3C3.5 15.6 4 14.8 4.8 14.8Z", line = "M11.2 11.4V4.2C8.6 5.4 6.7 8 6.2 11.4ZM14.4 11.4H17.8C17.3 9.3 16.1 7.5 14.4 6.4Z", motion = IconMotion(swing = 14f, pivot = Offset(12f, 19.8f)))) }
    /** 热门。 */
    val Flame by lazy {
        soft(
            "Flame",
            IconPart(body = "M11.3 4.4C11.7 3.7 12.5 3.6 13 4.3C14.8 6.9 18.2 9.4 18.2 13.8C18.2 17.6 15.6 20.2 12 20.2C8.4 20.2 5.8 17.6 5.8 14C5.8 12.2 6.4 10.7 7.4 9.5C7.9 8.9 8.6 9 8.9 9.7C9.1 10.2 9.4 10.6 9.8 10.9C9.8 8.6 10.2 6.3 11.3 4.4Z", motion = IconMotion(squeeze = Offset(0.1f, -0.1f), pivot = Offset(12f, 20.2f), times = 2)),
            IconPart(dot = "M11.2 13.5C11.6 13 12.4 13 12.8 13.5C13.7 14.4 14.3 15.3 14.3 16.3C14.3 17.6 13.3 18.4 12 18.4C10.7 18.4 9.7 17.6 9.7 16.3C9.7 15.3 10.3 14.4 11.2 13.5Z", inside = true, motion = IconMotion(squeeze = Offset(0.2f, -0.35f), pivot = Offset(12f, 18.4f), times = 2)),
        )
    }
    /** 跑步。 */
    val Run by lazy { soft("Run", IconPart(body = "M3.4 9.3C3.4 8.4 4.3 7.9 5.1 8.3C6.3 8.8 7.3 8.3 7.9 7.2C8.3 6.5 9.2 6.4 9.8 7L13.2 10.7C14 11.6 15 12.1 16.2 12.3L17.6 12.5C19.5 12.8 20.8 14.2 20.8 16.1C20.8 17.5 19.9 18.4 18.5 18.4H5.7C4.3 18.4 3.4 17.5 3.4 16.1Z", line = "M3.8 15.2H20.4M10.2 11.6L11.6 10.2M12.9 13L14 11.8", motion = IconMotion(swing = 17f, pivot = Offset(19f, 18.4f)))) }
    /** 健身。 */
    val Dumbbell by lazy { soft("Dumbbell", IconPart(body = "M5.2 8.1C5.2 7.17 5.96 6.4 6.9 6.4H7.1C8.04 6.4 8.8 7.17 8.8 8.1V15.9C8.8 16.84 8.04 17.6 7.1 17.6H6.9C5.96 17.6 5.2 16.84 5.2 15.9ZM15.2 8.1C15.2 7.17 15.96 6.4 16.9 6.4H17.1C18.04 6.4 18.8 7.17 18.8 8.1V15.9C18.8 16.84 18.04 17.6 17.1 17.6H16.9C15.96 17.6 15.2 16.84 15.2 15.9Z", line = "M9 12H15M2.6 10.2V13.8M21.4 10.2V13.8", motion = IconMotion(hop = Offset(0f, -3f), times = 2))) }
    /** 球类。 */
    val Ball by lazy { soft("Ball", IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", line = "M4 12H20M12 4V20M6.4 6.3C8 7.8 8.8 9.8 8.8 12C8.8 14.2 8 16.2 6.4 17.7M17.6 6.3C16 7.8 15.2 9.8 15.2 12C15.2 14.2 16 16.2 17.6 17.7", motion = IconMotion(hop = Offset(0f, -3f), spin = 1f, times = 2))) }
    /** 游戏。 */
    val Gamepad by lazy {
        soft(
            "Gamepad",
            IconPart(body = "M8 6.8H16C18.4 6.8 19.9 8.4 20.2 10.7L20.8 15C21.1 17 19.9 18.4 18.3 18.4C17.3 18.4 16.6 17.9 16 17.1L15.4 16.2C15 15.7 14.6 15.5 14 15.5H10C9.4 15.5 9 15.7 8.6 16.2L8 17.1C7.4 17.9 6.7 18.4 5.7 18.4C4.1 18.4 2.9 17 3.2 15L3.8 10.7C4.1 8.4 5.6 6.8 8 6.8Z"),
            IconPart(line = "M8.8 9.6V12.8M7.2 11.2H10.4", inside = true, motion = IconMotion(tilt = 16f, pivot = Offset(8.8f, 11.2f), times = 2)),
            IconPart(line = "M14.2 12.2V12.25", inside = true, motion = IconMotion(squeeze = Offset(-0.8f, -0.8f), pivot = Offset(14.2f, 12.2f))),
            IconPart(line = "M16.4 10.2V10.25", inside = true, motion = IconMotion(squeeze = Offset(-0.8f, -0.8f), pivot = Offset(16.4f, 10.2f), delay = 0.3f)),
        )
    }
    /** 抽签。 */
    val Dice by lazy { soft("Dice", IconPart(body = "M4.2 8.4C4.2 6.09 6.09 4.2 8.4 4.2H15.6C17.91 4.2 19.8 6.09 19.8 8.4V15.6C19.8 17.91 17.91 19.8 15.6 19.8H8.4C6.09 19.8 4.2 17.91 4.2 15.6Z", line = "M8.75 8.4A0.35 0.35 0 1 1 8.05 8.4A0.35 0.35 0 1 1 8.75 8.4ZM8.4 8.4V8.45M12.35 12A0.35 0.35 0 1 1 11.65 12A0.35 0.35 0 1 1 12.35 12ZM12 12V12.05M15.95 15.6A0.35 0.35 0 1 1 15.25 15.6A0.35 0.35 0 1 1 15.95 15.6ZM15.6 15.6V15.65", motion = IconMotion(hop = Offset(0f, -1.6f), spin = 1f))) }
    /** 庆祝。 */
    val Party by lazy {
        soft(
            "Party",
            IconPart(body = "M5.43 19.91C4.05 20.46 3.54 19.95 4.09 18.57L7.51 10.03C8.06 8.65 9.04 8.44 10.1 9.5L14.5 13.9C15.56 14.96 15.35 15.94 13.97 16.49Z"),
            IconPart(line = "M12.4 8.6C13.8 7.4 13.9 5.4 12.8 4", motion = IconMotion(from = Offset(-0.6f, 1.2f))),
            IconPart(line = "M15.6 11.6C16.8 10.2 18.8 10.1 20.2 11.2", motion = IconMotion(from = Offset(-1.2f, 0.6f))),
            IconPart(dot = "M18.9 6.4A1.3 1.3 0 1 1 16.3 6.4A1.3 1.3 0 1 1 18.9 6.4Z", motion = IconMotion(from = Offset(-1.6f, 1.6f))),
            IconPart(line = "M20.4 3.8V3.85M19.8 15.4V15.45", motion = IconMotion(from = Offset(-1f, 0.6f))),
        )
    }
    /** 洗澡。 */
    val Shower by lazy {
        soft(
            "Shower",
            IconPart(body = "M9 11.6C9 8.9 11.2 7 14 7C16.8 7 19 8.9 19 11.6Z", line = "M14 6.8V6.6C14 4.8 12.8 3.6 11 3.6H8.6C6.4 3.6 5 5 5 7.2V20.4"),
            IconPart(line = "M10.4 14.9V15.7M14 14.9V15.7M17.6 14.9V15.7", window = "M-4 13.2H28V28H-4Z", motion = IconMotion(through = Offset(0f, 9f))),
            IconPart(line = "M12.2 18.7V19.5M15.8 18.7V19.5", window = "M-4 13.2H28V28H-4Z", motion = IconMotion(through = Offset(0f, 9f), delay = 0.15f)),
        )
    }
    /** 洗衣。 */
    val Washer by lazy {
        soft(
            "Washer",
            IconPart(body = "M5.2 7.4C5.2 5.42 6.82 3.8 8.8 3.8H15.2C17.18 3.8 18.8 5.42 18.8 7.4V16.6C18.8 18.58 17.18 20.2 15.2 20.2H8.8C6.82 20.2 5.2 18.58 5.2 16.6Z", line = "M16 13.6A4 4 0 1 1 8 13.6A4 4 0 1 1 16 13.6ZM8.8 7.2V7.25M12.4 7.2H15.2"),
            IconPart(dot = "M9.3 13.5C10.2 12.7 11.1 12.7 12 13.5C12.9 14.3 13.8 14.3 14.7 13.5C14.7 15.1 13.5 16.3 12 16.3C10.5 16.3 9.3 15.1 9.3 13.5Z", inside = true, motion = IconMotion(spin = 1f, pivot = Offset(12f, 13.6f))),
        )
    }
    /** 健康。 */
    val Health by lazy {
        soft(
            "Health",
            IconPart(body = "M12 19.9C11.5 19.9 11.1 19.7 10.7 19.4C7.6 17.1 3.8 13.7 3.8 9.5C3.8 6.8 5.8 4.7 8.3 4.7C9.9 4.7 11.2 5.5 12 6.8C12.8 5.5 14.1 4.7 15.7 4.7C18.2 4.7 20.2 6.8 20.2 9.5C20.2 13.7 16.4 17.1 13.3 19.4C12.9 19.7 12.5 19.9 12 19.9Z"),
            IconPart(line = "M7.2 11.8H9.4L11 9.2L13 14L14.4 11.8H16.8", inside = true, redraw = true),
        )
    }
    /** 红绿灯。 */
    val Traffic by lazy {
        soft(
            "Traffic",
            IconPart(body = "M7.4 7.8C7.4 5.38 9.38 3.4 11.8 3.4H12.2C14.62 3.4 16.6 5.38 16.6 7.8V16.2C16.6 18.62 14.62 20.6 12.2 20.6H11.8C9.38 20.6 7.4 18.62 7.4 16.2Z"),
            IconPart(line = "M12.35 7.8A0.35 0.35 0 1 1 11.65 7.8A0.35 0.35 0 1 1 12.35 7.8ZM12 7.8V7.85", inside = true, motion = IconMotion(squeeze = Offset(-0.7f, -0.7f), pivot = Offset(12f, 7.8f))),
            IconPart(line = "M12.35 12A0.35 0.35 0 1 1 11.65 12A0.35 0.35 0 1 1 12.35 12ZM12 12V12.05", inside = true, motion = IconMotion(squeeze = Offset(-0.7f, -0.7f), pivot = Offset(12f, 12f), delay = 0.25f)),
            IconPart(line = "M12.35 16.2A0.35 0.35 0 1 1 11.65 16.2A0.35 0.35 0 1 1 12.35 16.2ZM12 16.2V16.25", inside = true, motion = IconMotion(squeeze = Offset(-0.7f, -0.7f), pivot = Offset(12f, 16.2f), delay = 0.5f)),
        )
    }

    // 影音和设备

    /** 相册。 */
    val Photos by lazy {
        soft(
            "Photos",
            IconPart(line = "M8 4.9C8.6 4.4 9.4 4.2 10.3 4.2H16.2C18.4 4.2 19.8 5.6 19.8 7.8V13.7C19.8 14.6 19.6 15.4 19.1 16"),
            IconPart(body = "M4 11C4 9.02 5.62 7.4 7.6 7.4H13C14.98 7.4 16.6 9.02 16.6 11V16.4C16.6 18.38 14.98 20 13 20H7.6C5.62 20 4 18.38 4 16.4Z", line = "M4.4 17.4L7.2 14.8C7.9 14.2 8.9 14.2 9.6 14.8L14.6 19.4M12.6 11.2V11.25", gap = true, motion = IconMotion(hop = Offset(2.6f, -2.6f))),
        )
    }
    /** 拍照。 */
    val Camera by lazy {
        soft(
            "Camera",
            IconPart(line = "M4.9 4.6H6.1", motion = IconMotion(hop = Offset(0f, 1.1f))),
            IconPart(body = "M3.8 10.6C3.8 8.6 5.2 7.2 7.2 7.2C7.8 7.2 8.2 6.9 8.5 6.4L8.8 5.9C9.2 5.2 9.9 4.8 10.7 4.8H13.3C14.1 4.8 14.8 5.2 15.2 5.9L15.5 6.4C15.8 6.9 16.2 7.2 16.8 7.2C18.8 7.2 20.2 8.6 20.2 10.6V15.6C20.2 17.6 18.8 19 16.8 19H7.2C5.2 19 3.8 17.6 3.8 15.6Z"),
            IconPart(line = "M15 12.8A3 3 0 1 1 9 12.8A3 3 0 1 1 15 12.8Z", inside = true, motion = IconMotion(squeeze = Offset(0.62f, 0.62f), pivot = Offset(12f, 12.8f))),
        )
    }
    /** 视频。 */
    val Video by lazy {
        soft(
            "Video",
            IconPart(line = "M15.4 10.8L18.6 8.7C19.5 8.1 20.6 8.7 20.6 9.8V14.2C20.6 15.3 19.5 15.9 18.6 15.3L15.4 13.2", motion = IconMotion(hop = Offset(1.2f, 0f), times = 2)),
            IconPart(body = "M3.4 9.8C3.4 7.82 5.02 6.2 7 6.2H11.6C13.58 6.2 15.2 7.82 15.2 9.8V14.2C15.2 16.18 13.58 17.8 11.6 17.8H7C5.02 17.8 3.4 16.18 3.4 14.2Z"),
        )
    }
    /** 电影。 */
    val Film by lazy {
        soft(
            "Film",
            IconPart(body = "M3.8 8.6C3.8 6.51 5.51 4.8 7.6 4.8H16.4C18.49 4.8 20.2 6.51 20.2 8.6V15.4C20.2 17.49 18.49 19.2 16.4 19.2H7.6C5.51 19.2 3.8 17.49 3.8 15.4Z", line = "M8.2 5V19M15.8 5V19"),
            IconPart(line = "M4 12H8M16 12H20", window = "M3.8 8.6C3.8 6.51 5.51 4.8 7.6 4.8H16.4C18.49 4.8 20.2 6.51 20.2 8.6V15.4C20.2 17.49 18.49 19.2 16.4 19.2H7.6C5.51 19.2 3.8 17.49 3.8 15.4Z", inside = true, motion = IconMotion(through = Offset(0f, 14f))),
        )
    }
    /** 直播。 */
    val Tv by lazy {
        soft(
            "Tv",
            IconPart(line = "M8.4 3.8L12 7.2L15.6 3.8", motion = IconMotion(swing = 18f, pivot = Offset(12f, 7.2f), times = 2)),
            IconPart(body = "M3.8 11C3.8 9.02 5.42 7.4 7.4 7.4H16.6C18.58 7.4 20.2 9.02 20.2 11V15.8C20.2 17.78 18.58 19.4 16.6 19.4H7.4C5.42 19.4 3.8 17.78 3.8 15.8Z", line = "M10.2 11.5C10.2 10.82 10.55 10.62 11.13 10.98L14.07 12.82C14.65 13.18 14.65 13.62 14.07 13.98L11.13 15.82C10.55 16.18 10.2 15.98 10.2 15.3Z"),
        )
    }
    /** 音乐。 */
    val Music by lazy { soft("Music", IconPart(body = "M9.4 17.2A2.5 2.5 0 1 1 4.4 17.2A2.5 2.5 0 1 1 9.4 17.2ZM19.2 15.4A2.5 2.5 0 1 1 14.2 15.4A2.5 2.5 0 1 1 19.2 15.4Z", line = "M9.4 17.2V8.2C9.4 7 10 6.2 11.2 5.9L16.6 4.6C18.1 4.2 19.2 5 19.2 6.6V15.4", motion = IconMotion(swing = 13f, pivot = Offset(12f, 20f), times = 2))) }
    /** 声音。 */
    val Volume by lazy {
        soft(
            "Volume",
            IconPart(body = "M3.8 10.6C3.8 9.3 4.6 8.5 5.9 8.5H7C7.6 8.5 8 8.3 8.4 8L11 5.6C12 4.7 13.4 5.3 13.4 6.7V17.3C13.4 18.7 12 19.3 11 18.4L8.4 16C8 15.7 7.6 15.5 7 15.5H5.9C4.6 15.5 3.8 14.7 3.8 13.4Z"),
            IconPart(line = "M16.4 9.4C17 10.1 17.4 11 17.4 12C17.4 13 17 13.9 16.4 14.6", redraw = true),
            IconPart(line = "M18.9 6.8C20.1 8.2 20.8 10 20.8 12C20.8 14 20.1 15.8 18.9 17.2", redraw = true, motion = IconMotion(delay = 0.35f)),
        )
    }
    /** 静音。 */
    val Mute by lazy {
        soft(
            "Mute",
            IconPart(body = "M3.8 10.6C3.8 9.3 4.6 8.5 5.9 8.5H7C7.6 8.5 8 8.3 8.4 8L11 5.6C12 4.7 13.4 5.3 13.4 6.7V17.3C13.4 18.7 12 19.3 11 18.4L8.4 16C8 15.7 7.6 15.5 7 15.5H5.9C4.6 15.5 3.8 14.7 3.8 13.4Z"),
            IconPart(line = "M16.8 9.9L21 14.1M21 9.9L16.8 14.1", motion = IconMotion(shake = Offset(1.2f, 0f), times = 3)),
        )
    }
    /** 播放。 */
    val Play by lazy { soft("Play", IconPart(body = "M6.2 7C6.2 4.52 7.51 3.77 9.64 5.04L17.96 9.96C20.09 11.23 20.09 12.77 17.96 14.04L9.64 18.96C7.51 20.23 6.2 19.48 6.2 17Z", window = "M0 0H24V24H0Z", motion = IconMotion(through = Offset(24f, 0f)))) }
    /** 暂停。 */
    val Pause by lazy {
        soft(
            "Pause",
            IconPart(line = "M8.4 5.8V18.2", motion = IconMotion(squeeze = Offset(0f, 0.5f))),
            IconPart(line = "M15.6 5.8V18.2", motion = IconMotion(squeeze = Offset(0f, 0.5f), delay = 0.2f)),
        )
    }
    /** 点播。 */
    val PlayCircle by lazy {
        soft(
            "PlayCircle",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M9.6 9.4C9.6 8.41 10.12 8.12 10.96 8.64L15.04 11.16C15.88 11.68 15.88 12.32 15.04 12.84L10.96 15.36C10.12 15.88 9.6 15.59 9.6 14.6Z", window = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", inside = true, motion = IconMotion(through = Offset(14f, 0f))),
        )
    }
    /** 电脑。 */
    val Monitor by lazy {
        soft(
            "Monitor",
            IconPart(body = "M3.6 8.2C3.6 6.22 5.22 4.6 7.2 4.6H16.8C18.78 4.6 20.4 6.22 20.4 8.2V12.6C20.4 14.58 18.78 16.2 16.8 16.2H7.2C5.22 16.2 3.6 14.58 3.6 12.6Z", motion = IconMotion(squeeze = Offset(0.1f, 0.9f), pivot = Offset(12f, 10.4f))),
            IconPart(line = "M12 16.4V19.4M8.2 19.6H15.8"),
        )
    }
    /** 投屏。 */
    val Cast by lazy {
        soft(
            "Cast",
            IconPart(body = "M3.6 8.2C3.6 6.22 5.22 4.6 7.2 4.6H16.8C18.78 4.6 20.4 6.22 20.4 8.2V12.6C20.4 14.58 18.78 16.2 16.8 16.2H7.2C5.22 16.2 3.6 14.58 3.6 12.6Z", line = "M8.2 19.6H15.8"),
            IconPart(line = "M12 13V8M9.6 10.2L12 7.8L14.4 10.2", window = "M3.6 8.2C3.6 6.22 5.22 4.6 7.2 4.6H16.8C18.78 4.6 20.4 6.22 20.4 8.2V12.6C20.4 14.58 18.78 16.2 16.8 16.2H7.2C5.22 16.2 3.6 14.58 3.6 12.6Z", inside = true, motion = IconMotion(through = Offset(0f, -11f))),
        )
    }
    /** 主题。 */
    val Brush by lazy { soft("Brush", IconPart(body = "M6 6.8C6 5.2 7 4.2 8.6 4.2H15.4C17 4.2 18 5.2 18 6.8V10.8C18 12.6 16.8 13.8 15 13.8H14.8C14.2 13.8 13.9 14.2 13.9 14.8V18.2C13.9 19.5 13.1 20.3 12 20.3C10.9 20.3 10.1 19.5 10.1 18.2V14.8C10.1 14.2 9.8 13.8 9.2 13.8H9C7.2 13.8 6 12.6 6 10.8Z", line = "M6.2 9.8H17.8", motion = IconMotion(shake = Offset(2.6f, 0f), swing = -9f, pivot = Offset(12f, 20f)))) }
    /** 故障。 */
    val Bug by lazy { soft("Bug", IconPart(body = "M7.6 11.8C7.6 9.2 9.4 7.6 12 7.6C14.6 7.6 16.4 9.2 16.4 11.8V15.2C16.4 18.2 14.6 20.2 12 20.2C9.4 20.2 7.6 18.2 7.6 15.2Z", line = "M9 7.8C9 5.6 10.2 4.2 12 4.2C13.8 4.2 15 5.6 15 7.8M7.4 11L4.6 9M7.4 14.2H3.8M7.8 17L5 19M16.6 11L19.4 9M16.6 14.2H20.2M16.2 17L19 19M12 11.6V16", motion = IconMotion(shake = Offset(0f, -1.8f), swing = 9f, times = 2))) }
    /** 维修。 */
    val Wrench by lazy { soft("Wrench", IconPart(body = "M14.8 4.2C12 4 9.6 6.2 9.6 9.1C9.6 9.7 9.7 10.3 9.9 10.8L4.9 15.8C3.9 16.8 3.9 18.3 4.9 19.2C5.8 20.1 7.3 20.1 8.2 19.1L13.2 14.1C13.7 14.3 14.3 14.4 14.9 14.4C17.8 14.4 20 12 19.8 9.2C19.8 8.4 19.2 8.3 18.7 8.8L17.5 10C17 10.5 16.4 10.6 15.8 10.4L14.7 10.1C14.3 10 14 9.7 13.9 9.3L13.6 8.2C13.4 7.6 13.5 7 14 6.5L15.2 5.3C15.7 4.8 15.6 4.3 14.8 4.2Z", motion = IconMotion(tilt = -48f, pivot = Offset(16.6f, 7.4f)))) }
    /** 指纹。 */
    val Fingerprint by lazy { soft("Fingerprint", IconPart(line = "M5.2 15.8C5.5 14.6 5.6 13.4 5.6 12C5.6 8.2 8.4 5.2 12 5.2C15.6 5.2 18.4 8.2 18.4 12C18.4 13.8 18.3 15.4 18 17M8.2 18.8C8.7 16.8 8.8 14.6 8.8 12C8.8 10.2 10.2 8.8 12 8.8C13.8 8.8 15.2 10.2 15.2 12C15.2 14.8 15 17.4 14.4 19.8M12 12.2C12 15.2 11.8 17.6 11.3 19.8", redraw = true)) }

    // 编辑和视图

    /** 剪切。 */
    val Cut by lazy {
        soft(
            "Cut",
            IconPart(body = "M9.5 6.8A2.7 2.7 0 1 1 4.1 6.8A2.7 2.7 0 1 1 9.5 6.8Z", line = "M9.1 8.3L19.8 17", motion = IconMotion(tilt = 16f, pivot = Offset(13.6f, 11.9f), times = 2)),
            IconPart(body = "M9.5 17.2A2.7 2.7 0 1 1 4.1 17.2A2.7 2.7 0 1 1 9.5 17.2Z", line = "M9.1 15.7L19.8 7", motion = IconMotion(tilt = -16f, pivot = Offset(13.6f, 11.9f), times = 2)),
        )
    }
    /** 擦除。 */
    val Eraser by lazy {
        soft(
            "Eraser",
            IconPart(line = "M12.8 20.2H19.8"),
            IconPart(body = "M5.01 15.4C4 14.39 4 12.73 5.01 11.72L12.22 4.51C13.23 3.5 14.89 3.5 15.9 4.51L17.59 6.2C18.6 7.21 18.6 8.87 17.59 9.88L10.38 17.09C9.37 18.1 7.71 18.1 6.7 17.09Z", line = "M7.84 9.17L12.93 14.26", motion = IconMotion(shake = Offset(2.2f, 0f), times = 2)),
        )
    }
    /** 重命名。 */
    val Rename by lazy {
        soft(
            "Rename",
            IconPart(line = "M12.4 6.4H7.4C5.2 6.4 3.8 7.8 3.8 10V14C3.8 16.2 5.2 17.6 7.4 17.6H12.4M7.8 12H11.6"),
            IconPart(line = "M14.2 4.2H15C15.9 4.2 16.6 4.9 16.6 5.8V18.2C16.6 19.1 15.9 19.8 15 19.8H14.2M19 4.2H18.2C17.3 4.2 16.6 4.9 16.6 5.8M19 19.8H18.2C17.3 19.8 16.6 19.1 16.6 18.2", motion = IconMotion(squeeze = Offset(0f, 1f), times = 2)),
        )
    }
    /** 裁剪。 */
    val Crop by lazy {
        soft(
            "Crop",
            IconPart(line = "M7.4 3.6V13C7.4 15.2 8.8 16.6 11 16.6H20.4", motion = IconMotion(hop = Offset(1.2f, 1.2f))),
            IconPart(line = "M3.6 7.4H13C15.2 7.4 16.6 8.8 16.6 11V20.4", motion = IconMotion(hop = Offset(-1.2f, -1.2f))),
        )
    }
    /** 向左旋转。 */
    val RotateLeft by lazy {
        soft(
            "RotateLeft",
            IconPart(body = "M4.2 14C4.2 12.35 5.55 11 7.2 11H11.6C13.25 11 14.6 12.35 14.6 14V17.4C14.6 19.05 13.25 20.4 11.6 20.4H7.2C5.55 20.4 4.2 19.05 4.2 17.4Z", motion = IconMotion(spin = -0.25f, pivot = Offset(9.4f, 15.7f))),
            IconPart(line = "M19.8 15.4V12C19.8 8.4 17.6 6.4 14 6.4H11.6M13.8 3.9L11.2 6.4L13.8 8.9", redraw = true),
        )
    }
    /** 合并。 */
    val Merge by lazy { soft("Merge", IconPart(line = "M4.2 6.2H5.8C9.8 6.2 9.2 12 13.2 12H19.6M4.2 17.8H5.8C9.8 17.8 9.2 12 13.2 12M16.2 8.4L19.8 12L16.2 15.6", redraw = true), autoMirror = true) }
    /** 更多操作。 */
    val MoreCircle by lazy {
        soft(
            "MoreCircle",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M8.2 12V12.05", inside = true, motion = IconMotion(hop = Offset(0f, -2.4f))),
            IconPart(line = "M12 12V12.05", inside = true, motion = IconMotion(hop = Offset(0f, -2.4f), delay = 0.16f)),
            IconPart(line = "M15.8 12V12.05", inside = true, motion = IconMotion(hop = Offset(0f, -2.4f), delay = 0.32f)),
        )
    }
    /** 关闭电源。 */
    val Power by lazy {
        soft(
            "Power",
            IconPart(line = "M12 3.8V11.4", motion = IconMotion(hop = Offset(0f, 1.4f))),
            IconPart(line = "M16.6 6.1A7.8 7.8 0 1 1 7.4 6.1", redraw = true),
        )
    }
    /** 更新。 */
    val Update by lazy {
        soft(
            "Update",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M12 16V8.6M8.9 11.4L12 8.3L15.1 11.4", window = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", inside = true, motion = IconMotion(through = Offset(0f, -14f))),
        )
    }
    /** 测速。 */
    val Gauge by lazy {
        soft(
            "Gauge",
            IconPart(line = "M6.2 17.8A8.2 8.2 0 1 1 17.8 17.8"),
            IconPart(line = "M12 12.6L15.6 8.8M12.35 12.6A0.35 0.35 0 1 1 11.65 12.6A0.35 0.35 0 1 1 12.35 12.6ZM12 12.6V12.65", motion = IconMotion(tilt = -105f, pivot = Offset(12f, 12.6f))),
        )
    }
    /** 风险提示。 */
    val ShieldAlert by lazy {
        soft(
            "ShieldAlert",
            IconPart(body = "M10.9 4.1C11.6 3.8 12.4 3.8 13.1 4.1L17.1 5.6C18.2 6 18.9 7 18.9 8.2V11.6C18.9 15.4 16.6 18.4 13.1 20C12.4 20.3 11.6 20.3 10.9 20C7.4 18.4 5.1 15.4 5.1 11.6V8.2C5.1 7 5.8 6 6.9 5.6Z"),
            IconPart(line = "M12 8.2V12M12 15V15.05", inside = true, motion = IconMotion(shake = Offset(1.5f, 0f), times = 3)),
        )
    }
    /** 回复。 */
    val Reply by lazy {
        soft(
            "Reply",
            IconPart(body = "M12 4.6C7.4 4.6 3.8 7.6 3.8 11.4C3.8 13.6 5 15.5 6.8 16.7V18.8C6.8 19.7 7.7 20.2 8.4 19.7L10.8 18.1C11.2 18.2 11.6 18.2 12 18.2C16.6 18.2 20.2 15.2 20.2 11.4C20.2 7.6 16.6 4.6 12 4.6Z"),
            IconPart(line = "M8.4 11.4V11.45", inside = true, motion = IconMotion(hop = Offset(0f, -2.2f))),
            IconPart(line = "M12 11.4V11.45", inside = true, motion = IconMotion(hop = Offset(0f, -2.2f), delay = 0.16f)),
            IconPart(line = "M15.6 11.4V11.45", inside = true, motion = IconMotion(hop = Offset(0f, -2.2f), delay = 0.32f)),
        )
    }
    /** 添加联系人。 */
    val PersonAdd by lazy {
        soft(
            "PersonAdd",
            IconPart(body = "M14 8A3.8 3.8 0 1 1 6.4 8A3.8 3.8 0 1 1 14 8Z", line = "M4 19.4C4.3 16.3 6.8 14.6 10.2 14.6"),
            IconPart(line = "M17 13.8V19.8M14 16.8H20", motion = IconMotion(spin = 0.25f, pivot = Offset(17f, 16.8f))),
        )
    }
    /** 移除联系人。 */
    val PersonRemove by lazy {
        soft(
            "PersonRemove",
            IconPart(body = "M14 8A3.8 3.8 0 1 1 6.4 8A3.8 3.8 0 1 1 14 8Z", line = "M4 19.4C4.3 16.3 6.8 14.6 10.2 14.6"),
            IconPart(line = "M14 16.8H20", motion = IconMotion(squeeze = Offset(0.7f, 0f), pivot = Offset(17f, 16.8f))),
        )
    }
    /** 黑名单。 */
    val PersonBlock by lazy {
        soft(
            "PersonBlock",
            IconPart(body = "M14 8A3.8 3.8 0 1 1 6.4 8A3.8 3.8 0 1 1 14 8Z", line = "M4 19.4C4.3 16.3 6.8 14.6 10.2 14.6"),
            IconPart(line = "M20.2 16.6A3.4 3.4 0 1 1 13.4 16.6A3.4 3.4 0 1 1 20.2 16.6ZM14.6 14.4L19 18.8", motion = IconMotion(spin = 0.5f, pivot = Offset(16.8f, 16.6f))),
        )
    }
    /** 新建文件夹。 */
    val FolderAdd by lazy {
        soft(
            "FolderAdd",
            IconPart(body = "M3.8 8.4C3.8 6.6 5.2 5.2 7 5.2H9.1C9.9 5.2 10.6 5.5 11.1 6.1L12.3 7.3H17C18.8 7.3 20.2 8.7 20.2 10.5V15.6C20.2 17.4 18.8 18.8 17 18.8H7C5.2 18.8 3.8 17.4 3.8 15.6Z"),
            IconPart(line = "M12 10.6V15.6M9.5 13.1H14.5", inside = true, motion = IconMotion(spin = 0.25f, pivot = Offset(12f, 13.1f))),
        )
    }
    /** 移动到文件夹。 */
    val FolderMove by lazy {
        soft(
            "FolderMove",
            IconPart(body = "M3.8 8.4C3.8 6.6 5.2 5.2 7 5.2H9.1C9.9 5.2 10.6 5.5 11.1 6.1L12.3 7.3H17C18.8 7.3 20.2 8.7 20.2 10.5V15.6C20.2 17.4 18.8 18.8 17 18.8H7C5.2 18.8 3.8 17.4 3.8 15.6Z"),
            IconPart(line = "M8.8 13.1H15M12.8 10.7L15.2 13.1L12.8 15.5", window = "M3.8 8.4C3.8 6.6 5.2 5.2 7 5.2H9.1C9.9 5.2 10.6 5.5 11.1 6.1L12.3 7.3H17C18.8 7.3 20.2 8.7 20.2 10.5V15.6C20.2 17.4 18.8 18.8 17 18.8H7C5.2 18.8 3.8 17.4 3.8 15.6Z", inside = true, motion = IconMotion(through = Offset(15f, 0f))),
            autoMirror = true,
        )
    }
    /** 下载文件。 */
    val FileDown by lazy {
        soft(
            "FileDown",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2"),
            IconPart(line = "M12 11.8V16.8M9.8 14.8L12 17L14.2 14.8", window = "M6.4 10.6H17.6V19.2H6.4Z", inside = true, motion = IconMotion(through = Offset(0f, 12f))),
        )
    }
    /** 格式转换。 */
    val FileConvert by lazy {
        soft(
            "FileConvert",
            IconPart(body = "M5.4 7.4C5.4 5.3 6.8 3.8 8.9 3.8H12.4C13.3 3.8 14.1 4.1 14.7 4.8L17.6 7.8C18.3 8.4 18.6 9.2 18.6 10.1V16.6C18.6 18.7 17.2 20.2 15.1 20.2H8.9C6.8 20.2 5.4 18.7 5.4 16.6Z", line = "M13 4.2V7.2C13 8.5 13.9 9.4 15.2 9.4H18.2"),
            IconPart(line = "M9 13H15L13.6 11.6", inside = true, motion = IconMotion(hop = Offset(1.5f, 0f))),
            IconPart(line = "M15 16H9L10.4 17.4", inside = true, motion = IconMotion(hop = Offset(-1.5f, 0f))),
        )
    }
    /** 周视图。 */
    val CalendarWeek by lazy {
        soft(
            "CalendarWeek",
            IconPart(body = "M4.2 9.2C4.2 7.2 5.7 5.8 7.6 5.8H16.4C18.3 5.8 19.8 7.2 19.8 9.2V16.4C19.8 18.3 18.3 19.8 16.4 19.8H7.6C5.7 19.8 4.2 18.3 4.2 16.4Z", line = "M8.4 3.9V7.4M15.6 3.9V7.4M4.6 11H19.4"),
            IconPart(line = "M8.4 15.4H15.6", inside = true, redraw = true),
        )
    }
    /** 月视图。 */
    val CalendarMonth by lazy {
        soft(
            "CalendarMonth",
            IconPart(body = "M4.2 9.2C4.2 7.2 5.7 5.8 7.6 5.8H16.4C18.3 5.8 19.8 7.2 19.8 9.2V16.4C19.8 18.3 18.3 19.8 16.4 19.8H7.6C5.7 19.8 4.2 18.3 4.2 16.4Z", line = "M8.4 3.9V7.4M15.6 3.9V7.4M4.6 11H19.4"),
            IconPart(line = "M8.2 14V14.05", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(8.2f, 14f))),
            IconPart(line = "M12 14V14.05", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(12f, 14f), delay = 0.12f)),
            IconPart(line = "M15.8 14V14.05", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(15.8f, 14f), delay = 0.24f)),
            IconPart(line = "M8.2 16.9V16.95", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(8.2f, 16.9f), delay = 0.36f)),
            IconPart(line = "M12 16.9V16.95", inside = true, motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(12f, 16.9f), delay = 0.48f)),
        )
    }
    /** 表格。 */
    val Table by lazy {
        soft(
            "Table",
            IconPart(body = "M4.2 8.4C4.2 6.09 6.09 4.2 8.4 4.2H15.6C17.91 4.2 19.8 6.09 19.8 8.4V15.6C19.8 17.91 17.91 19.8 15.6 19.8H8.4C6.09 19.8 4.2 17.91 4.2 15.6Z"),
            IconPart(line = "M4.4 9.6H19.6", inside = true, redraw = true),
            IconPart(line = "M9.8 9.8V19.6", inside = true, redraw = true, motion = IconMotion(delay = 0.35f)),
        )
    }
    /** 分栏。 */
    val Split by lazy {
        soft(
            "Split",
            IconPart(body = "M4.2 8.4C4.2 6.09 6.09 4.2 8.4 4.2H15.6C17.91 4.2 19.8 6.09 19.8 8.4V15.6C19.8 17.91 17.91 19.8 15.6 19.8H8.4C6.09 19.8 4.2 17.91 4.2 15.6Z"),
            IconPart(line = "M12 4.4V19.6", inside = true, motion = IconMotion(shake = Offset(3f, 0f))),
        )
    }
    /** 侧边栏。 */
    val Sidebar by lazy {
        soft(
            "Sidebar",
            IconPart(body = "M3.8 8.8C3.8 6.82 5.42 5.2 7.4 5.2H16.6C18.58 5.2 20.2 6.82 20.2 8.8V15.2C20.2 17.18 18.58 18.8 16.6 18.8H7.4C5.42 18.8 3.8 17.18 3.8 15.2Z", line = "M6.7 8.8V8.85M6.7 11.8V11.85"),
            IconPart(line = "M9.8 5.4V18.6", inside = true, motion = IconMotion(hop = Offset(4f, 0f))),
            autoMirror = true,
        )
    }
    /** 思维导图。 */
    val MindMap by lazy {
        soft(
            "MindMap",
            IconPart(body = "M3.4 11.2C3.4 10.1 4.3 9.2 5.4 9.2H7C8.1 9.2 9 10.1 9 11.2V12.8C9 13.9 8.1 14.8 7 14.8H5.4C4.3 14.8 3.4 13.9 3.4 12.8Z"),
            IconPart(line = "M9.2 12H16M12.4 12V9.2C12.4 7.6 13.4 6.6 15 6.6H16M12.4 12V14.8C12.4 16.4 13.4 17.4 15 17.4H16", redraw = true),
            IconPart(line = "M19.95 6.6A0.35 0.35 0 1 1 19.25 6.6A0.35 0.35 0 1 1 19.95 6.6ZM19.6 6.6V6.65", motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(19.6f, 6.6f), delay = 0.2f)),
            IconPart(line = "M19.95 12A0.35 0.35 0 1 1 19.25 12A0.35 0.35 0 1 1 19.95 12ZM19.6 12V12.05", motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(19.6f, 12f), delay = 0.2f)),
            IconPart(line = "M19.95 17.4A0.35 0.35 0 1 1 19.25 17.4A0.35 0.35 0 1 1 19.95 17.4ZM19.6 17.4V17.45", motion = IconMotion(squeeze = Offset(1f, 1f), pivot = Offset(19.6f, 17.4f), delay = 0.2f)),
            autoMirror = true,
        )
    }
    /** 录音。 */
    val Voice by lazy {
        soft(
            "Voice",
            IconPart(body = "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z"),
            IconPart(line = "M8.2 10.8V13.2", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.65f), times = 2)),
            IconPart(line = "M12 8V16", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.65f), times = 2, delay = 0.14f)),
            IconPart(line = "M15.8 10.2V13.8", inside = true, motion = IconMotion(squeeze = Offset(0f, 0.65f), times = 2, delay = 0.28f)),
        )
    }
    /** 录音带。 */
    val Tape by lazy {
        soft(
            "Tape",
            IconPart(body = "M3.8 8.8C3.8 6.82 5.42 5.2 7.4 5.2H16.6C18.58 5.2 20.2 6.82 20.2 8.8V15.2C20.2 17.18 18.58 18.8 16.6 18.8H7.4C5.42 18.8 3.8 17.18 3.8 15.2Z", line = "M8.6 12.8H15.4"),
            IconPart(line = "M10.4 11A1.8 1.8 0 1 1 6.8 11A1.8 1.8 0 1 1 10.4 11ZM17.2 11A1.8 1.8 0 1 1 13.6 11A1.8 1.8 0 1 1 17.2 11Z", inside = true, redraw = true),
        )
    }
    /** 关闭麦克风。 */
    val MicOff by lazy {
        soft(
            "MicOff",
            IconPart(body = "M6.4 7C6.4 5.24 7.84 3.8 9.6 3.8H9.6C11.36 3.8 12.8 5.24 12.8 7V11C12.8 12.76 11.36 14.2 9.6 14.2H9.6C7.84 14.2 6.4 12.76 6.4 11Z", line = "M3.8 11.4C3.8 14.9 6.2 17.4 9.6 17.4C10.9 17.4 12.1 17 13 16.3M9.6 17.6V20.4"),
            IconPart(line = "M16.4 11.8L20.4 15.8M20.4 11.8L16.4 15.8", motion = IconMotion(shake = Offset(1.2f, 0f), times = 3)),
        )
    }
    /** 播放列表。 */
    val Playlist by lazy {
        soft(
            "Playlist",
            IconPart(body = "M3.8 4.8C3.8 3.68 4.39 3.34 5.36 3.9L9.84 6.5C10.81 7.06 10.81 7.74 9.84 8.3L5.36 10.9C4.39 11.46 3.8 11.12 3.8 10Z", motion = IconMotion(hop = Offset(1.6f, 0f))),
            IconPart(line = "M13.6 7.4H19.8", redraw = true),
            IconPart(line = "M4.6 14.8H19.8", redraw = true, motion = IconMotion(delay = 0.2f)),
            IconPart(line = "M4.6 19H14", redraw = true, motion = IconMotion(delay = 0.4f)),
        )
    }
    /** 智能修图。 */
    val MagicPhoto by lazy {
        soft(
            "MagicPhoto",
            IconPart(line = "M11.4 4.8H8.4C6.1 4.8 4.4 6.5 4.4 8.8V15.6C4.4 17.9 6.1 19.6 8.4 19.6H15.2C17.5 19.6 19.2 17.9 19.2 15.6V13.6M4.8 16.6L7.6 13.8C8.4 13 9.5 13 10.3 13.8L15.4 19.2"),
            IconPart(body = "M16.7 4.2C16.9 3.4 17.9 3.4 18.1 4.2C18.4 5.6 19 6.2 20.3 6.5C21.2 6.7 21.2 7.7 20.3 7.9C19 8.2 18.4 8.8 18.1 10.2C17.9 11 16.9 11 16.7 10.2C16.4 8.8 15.8 8.2 14.5 7.9C13.6 7.7 13.6 6.7 14.5 6.5C15.8 6.2 16.4 5.6 16.7 4.2Z", motion = IconMotion(squeeze = Offset(-0.25f, -0.25f), spin = 0.25f, pivot = Offset(17.4f, 7.2f))),
        )
    }
}
