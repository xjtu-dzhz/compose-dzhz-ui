package io.github.dzhz.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.FillIcon
import io.github.dzhz.ui.controls.SoftIcon
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.fields.SearchField
import io.github.dzhz.ui.input.copyOnLongPress
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.TextSizes

internal val IconDemos: List<Demo> = listOf(
    Demo("soft-icons", "图标", "Icons", DemoGroup.Controls, full = true) { SoftIconsDemo() },
)

private class IconGroup(val zh: String, val en: String, val icons: List<Pair<SoftIcon, String>>)

@Suppress("DEPRECATION") // 新的剪贴板接口要各平台自己造内容，只复制文字用不着
@Composable
private fun SoftIconsDemo() {
    var query by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf(emptySet<String>()) }
    var copied by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val groups = remember { iconGroups() }
    val word = query.trim()
    Column(Modifier.fillMaxSize().background(DzhzTheme.colors.page).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp)) {
        SearchField(query, { query = it }, Modifier.padding(top = 16.dp))
        Text(
            if (copied.isEmpty()) tr("点一下切换选中，长按复制名称", "Tap to select, long-press to copy the name") else tr("已复制 $copied", "Copied $copied"),
            Modifier.padding(horizontal = 4.dp, vertical = 10.dp), color = DzhzTheme.colors.muted, fontSize = TextSizes.Small,
        )
        LazyVerticalGrid(GridCells.Adaptive(84.dp), Modifier.fillMaxSize()) {
            for (group in groups) {
                val shown = group.icons.filter { (icon, name) -> icon.name.contains(word, ignoreCase = true) || word in name }
                if (shown.isEmpty()) continue
                item(group.en, { GridItemSpan(maxLineSpan) }) {
                    Text(tr(group.zh, group.en), Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp), fontWeight = FontWeight.Medium)
                }
                items(shown, { it.first.name }) { (icon, name) ->
                    IconCell(icon, name, icon.name in chosen, { chosen = if (icon.name in chosen) chosen - icon.name else chosen + icon.name }) {
                        clipboard.setText(AnnotatedString(it))
                        copied = it
                    }
                }
            }
        }
    }
}

@Composable
private fun IconCell(icon: SoftIcon, name: String, on: Boolean, onToggle: () -> Unit, copy: (String) -> Unit) = Column(
    Modifier.fillMaxWidth().copyOnLongPress("SoftIcons.${icon.name}", copy, onToggle).padding(vertical = 14.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
) {
    FillIcon(icon, on, null, size = 30.dp)
    Text(tr(name, icon.name), Modifier.fillMaxWidth(), color = DzhzTheme.colors.muted, fontSize = TextSizes.Note, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private fun iconGroups() = listOf(
    IconGroup("常用", "Basics", listOf(
        SoftIcons.Add to "添加", SoftIcons.Rotate to "横屏", SoftIcons.ArrowRight to "向右", SoftIcons.ArrowUp to "向上", SoftIcons.Bell to "提醒",
        SoftIcons.Broken to "图片失效", SoftIcons.Calendar to "日程", SoftIcons.Check to "对勾", SoftIcons.Close to "关闭", SoftIcons.Cloud to "备份",
        SoftIcons.Empty to "空收件盒", SoftIcons.Error to "出错", SoftIcons.ExpandBoth to "上下选择", SoftIcons.ExpandDown to "展开", SoftIcons.Folder to "文件夹",
        SoftIcons.Home to "主页", SoftIcons.Idea to "想法", SoftIcons.Info to "说明", SoftIcons.Link to "链接", SoftIcons.Mail to "消息",
        SoftIcons.Palette to "调色盘", SoftIcons.Pending to "等待中", SoftIcons.Person to "个人", SoftIcons.Photo to "照片", SoftIcons.Pin to "位置",
        SoftIcons.Question to "提问", SoftIcons.Receipt to "账单", SoftIcons.Refresh to "刷新", SoftIcons.Save to "保存", SoftIcons.Search to "搜索",
        SoftIcons.Settings to "设置", SoftIcons.Sort to "排序", SoftIcons.Spark to "闪光", SoftIcons.Star to "收藏", SoftIcons.Stop to "停止",
        SoftIcons.Trash to "删除", SoftIcons.Vibration to "震动", SoftIcons.Thumb to "赞", SoftIcons.Mic to "麦克风", SoftIcons.Grip to "拖动",
        SoftIcons.Undo to "撤销", SoftIcons.Redo to "重做", SoftIcons.Bus to "班车", SoftIcons.Seat to "座位", SoftIcons.Ticket to "卡券",
        SoftIcons.Card to "卡片", SoftIcons.Trophy to "奖杯",
    )),
    IconGroup("操作", "Actions", listOf(
        SoftIcons.Back to "返回", SoftIcons.Forward to "前进", SoftIcons.ArrowDown to "向下", SoftIcons.ArrowLeft to "向左", SoftIcons.ExpandUp to "收起",
        SoftIcons.Edit to "编辑", SoftIcons.Share to "分享", SoftIcons.Copy to "复制", SoftIcons.Paste to "粘贴", SoftIcons.Upload to "上传",
        SoftIcons.OpenOut to "外部打开", SoftIcons.More to "更多", SoftIcons.MoreVertical to "更多（竖）", SoftIcons.Filter to "筛选", SoftIcons.Tune to "调节",
        SoftIcons.Send to "发送", SoftIcons.Minus to "减少", SoftIcons.AddCircle to "新增", SoftIcons.MinusCircle to "移除", SoftIcons.Done to "完成",
        SoftIcons.DoneAll to "全部完成", SoftIcons.Checkbox to "勾选框", SoftIcons.SelectAll to "全选", SoftIcons.Checklist to "清单", SoftIcons.Swap to "互换",
        SoftIcons.SwapVertical to "上下互换", SoftIcons.Sync to "同步", SoftIcons.History to "历史", SoftIcons.ZoomIn to "放大", SoftIcons.ZoomOut to "缩小",
        SoftIcons.SearchOff to "无结果", SoftIcons.Expand to "全屏", SoftIcons.Shrink to "退出全屏", SoftIcons.Grid to "网格", SoftIcons.Widgets to "组件",
        SoftIcons.Dashboard to "面板", SoftIcons.List to "列表", SoftIcons.Menu to "菜单", SoftIcons.Login to "登录", SoftIcons.Logout to "退出",
        SoftIcons.Eye to "显示", SoftIcons.EyeOff to "隐藏", SoftIcons.Lock to "锁定", SoftIcons.Unlock to "解锁", SoftIcons.Key to "钥匙",
        SoftIcons.Pushpin to "置顶", SoftIcons.Scan to "扫一扫", SoftIcons.QrCode to "二维码", SoftIcons.Translate to "翻译",
    )),
    IconGroup("状态", "Status", listOf(
        SoftIcons.Warning to "警告", SoftIcons.Shield to "保护", SoftIcons.ShieldCheck to "安全", SoftIcons.Verified to "已认证", SoftIcons.Bolt to "闪电",
        SoftIcons.Battery to "电量", SoftIcons.Wifi to "无线网", SoftIcons.Signal to "信号", SoftIcons.Cloudy to "多云", SoftIcons.CloudSync to "云同步",
        SoftIcons.CloudOff to "未连接", SoftIcons.Hourglass to "等待", SoftIcons.Timer to "计时", SoftIcons.Alarm to "闹钟",
    )),
    IconGroup("沟通", "Communication", listOf(
        SoftIcons.Chat to "聊天", SoftIcons.Comment to "评论", SoftIcons.Feedback to "反馈", SoftIcons.Chats to "讨论", SoftIcons.Megaphone to "广播通知",
        SoftIcons.At to "提到", SoftIcons.Phone to "电话", SoftIcons.Smile to "表情", SoftIcons.People to "群组", SoftIcons.PersonSearch to "找人",
        SoftIcons.PersonCheck to "已登记", SoftIcons.Account to "账号", SoftIcons.Robot to "助手", SoftIcons.Heart to "喜欢", SoftIcons.Bookmark to "书签",
        SoftIcons.Flag to "旗帜", SoftIcons.ThumbDown to "不赞成", SoftIcons.Globe to "网络",
    )),
    IconGroup("文件", "Files", listOf(
        SoftIcons.File to "文件", SoftIcons.FileText to "文档", SoftIcons.FilePdf to "PDF", SoftIcons.FileMusic to "音频文件", SoftIcons.FileVideo to "视频文件",
        SoftIcons.FileZip to "压缩包", SoftIcons.FolderOpen to "打开的文件夹", SoftIcons.Paperclip to "附件", SoftIcons.Clipboard to "作业",
        SoftIcons.ClipboardCheck to "已提交", SoftIcons.Archive to "归档", SoftIcons.Box to "包裹", SoftIcons.Layers to "图层", SoftIcons.News to "新闻",
        SoftIcons.CalendarCheck to "已排期", SoftIcons.CalendarNote to "日程备注",
    )),
    IconGroup("学习", "Study", listOf(
        SoftIcons.Book to "课本", SoftIcons.Library to "图书馆", SoftIcons.Read to "阅读", SoftIcons.Notebook to "笔记", SoftIcons.School to "学校",
        SoftIcons.Board to "教室", SoftIcons.Door to "门", SoftIcons.Quiz to "测验", SoftIcons.Flask to "实验", SoftIcons.Atom to "科研",
        SoftIcons.Sigma to "公式", SoftIcons.Calculator to "计算", SoftIcons.Code to "代码", SoftIcons.Chip to "芯片", SoftIcons.Medal to "荣誉",
        SoftIcons.HandIn to "交作业", SoftIcons.Grade to "成绩", SoftIcons.Chart to "统计", SoftIcons.Pie to "占比", SoftIcons.TrendUp to "上涨",
        SoftIcons.TrendDown to "下降", SoftIcons.Building to "楼宇", SoftIcons.Landmark to "场馆", SoftIcons.IdCard to "证件", SoftIcons.Puzzle to "插件",
    )),
    IconGroup("生活", "Daily life", listOf(
        SoftIcons.Meal to "用餐", SoftIcons.Cup to "咖啡", SoftIcons.Bag to "购物", SoftIcons.Wallet to "钱包", SoftIcons.Coin to "缴费",
        SoftIcons.Train to "地铁", SoftIcons.Plane to "飞机", SoftIcons.Bed to "住宿", SoftIcons.Map to "地图", SoftIcons.Route to "路线",
        SoftIcons.Compass to "发现", SoftIcons.Locate to "定位", SoftIcons.Sun to "晴天", SoftIcons.Moon to "深色", SoftIcons.Drop to "水滴",
        SoftIcons.Umbrella to "雨伞", SoftIcons.Tree to "公园", SoftIcons.Flower to "花", SoftIcons.Mountain to "风景", SoftIcons.Boat to "船",
        SoftIcons.Flame to "热门", SoftIcons.Run to "跑步", SoftIcons.Dumbbell to "健身", SoftIcons.Ball to "球类", SoftIcons.Gamepad to "游戏",
        SoftIcons.Dice to "抽签", SoftIcons.Party to "庆祝", SoftIcons.Shower to "洗澡", SoftIcons.Washer to "洗衣", SoftIcons.Health to "健康",
        SoftIcons.Traffic to "红绿灯",
    )),
    IconGroup("影音和设备", "Media and devices", listOf(
        SoftIcons.Photos to "相册", SoftIcons.Camera to "拍照", SoftIcons.Video to "视频", SoftIcons.Film to "电影", SoftIcons.Tv to "直播",
        SoftIcons.Music to "音乐", SoftIcons.Volume to "声音", SoftIcons.Mute to "静音", SoftIcons.Play to "播放", SoftIcons.Pause to "暂停",
        SoftIcons.PlayCircle to "点播", SoftIcons.Monitor to "电脑", SoftIcons.Cast to "投屏", SoftIcons.Brush to "主题", SoftIcons.Bug to "故障",
        SoftIcons.Wrench to "维修", SoftIcons.Fingerprint to "指纹",
    )),
    IconGroup("编辑和视图", "Editing and views", listOf(
        SoftIcons.Cut to "剪切", SoftIcons.Eraser to "擦除", SoftIcons.Rename to "重命名", SoftIcons.Crop to "裁剪", SoftIcons.RotateLeft to "向左旋转",
        SoftIcons.Merge to "合并", SoftIcons.MoreCircle to "更多操作", SoftIcons.Power to "关闭电源", SoftIcons.Update to "更新", SoftIcons.Gauge to "测速",
        SoftIcons.ShieldAlert to "风险提示", SoftIcons.Reply to "回复", SoftIcons.PersonAdd to "添加联系人", SoftIcons.PersonRemove to "移除联系人",
        SoftIcons.PersonBlock to "黑名单", SoftIcons.FolderAdd to "新建文件夹", SoftIcons.FolderMove to "移动到文件夹", SoftIcons.FileDown to "下载文件",
        SoftIcons.FileConvert to "格式转换", SoftIcons.CalendarWeek to "周视图", SoftIcons.CalendarMonth to "月视图", SoftIcons.Table to "表格",
        SoftIcons.Split to "分栏", SoftIcons.Sidebar to "侧边栏", SoftIcons.MindMap to "思维导图", SoftIcons.Voice to "录音", SoftIcons.Tape to "录音带",
        SoftIcons.MicOff to "关闭麦克风", SoftIcons.Playlist to "播放列表", SoftIcons.MagicPhoto to "智能修图",
    )),
)
