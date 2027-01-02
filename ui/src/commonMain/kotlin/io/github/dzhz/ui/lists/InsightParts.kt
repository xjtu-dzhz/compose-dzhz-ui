package io.github.dzhz.ui.lists

import io.github.dzhz.ui.surface.bleed
import io.github.dzhz.ui.controls.AppIconButton
import io.github.dzhz.ui.controls.TextLink
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.glass.live.SpotlightPreset
import androidx.compose.foundation.interaction.MutableInteractionSource
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.fields.SendKey
import io.github.dzhz.ui.fields.MessageField
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.Glyphs
import io.github.dzhz.ui.motion.SkeletonBlock
import io.github.dzhz.ui.motion.rememberLoopPhase
import io.github.dzhz.ui.surface.ContinuousCapsule

/**
 * 一张结论卡的正文：头部（徽标、标题、[status] 一行小字、重新生成、[trailing]）→ [controls]（条件、输入）→ [content] → [primary]。
 * [busy] 时徽标转光弧；还没有结果（[content] 为 null）就画骨架，有旧结果就把它变淡，这一批马上要被换掉。
 */
@Composable
fun InsightPanel(
    title: String,
    modifier: Modifier = Modifier,
    status: String = "",
    busy: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    controls: (@Composable ColumnScope.() -> Unit)? = null,
    /** 结果下面唯一的主按钮。 */
    primary: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)?,
) {
    val primaryColor = DzhzTheme.colors.accent
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InsightBadge(thinking = busy)
            Column(Modifier.padding(start = 8.dp).weight(1f)) {
                Text(title, style = DzhzTheme.type.title, fontWeight = FontWeight.Bold)
                if (status.isNotBlank()) {
                    SoftSwap(status, align = Alignment.CenterStart, blur = 5.dp) { s ->
                        Text(
                            s,
                            style = DzhzTheme.type.note,
                            color = if (busy) primaryColor else DzhzTheme.colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (onRefresh != null && !busy) InsightIconAction(Glyphs.Refresh, LocalUiWords.current.regenerate, onClick = onRefresh)
            trailing?.invoke()
        }
        if (controls != null) Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = controls)
        // 高度动画只管结果：筛选条件展开时自己有动画，包在一起会叠成两层，底边追不上
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            if (content != null) Column(
                // 重新生成时旧结果也不再接触摸
                Modifier.padding(top = 14.dp).alpha(if (busy) 0.45f else 1f).then(if (busy) Modifier.swallowTouches() else Modifier),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            ) else if (busy) Box(Modifier.padding(top = 14.dp)) { InsightShimmer() }
            if (content != null && !busy && primary != null) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.End) { primary() }
        }
    }
}

private fun Modifier.swallowTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

/** 徽标：淡主色底 + 主色星光（实心蓝圆留给发送键，免得徽标看着像按钮）；思考时外圈一道光弧绕着转。外圈位置常留，转起来不挤动标题。 */
@Composable
fun InsightBadge(thinking: Boolean = false, size: Dp = 26.dp) {
    val primary = DzhzTheme.colors.accent
    val phase = if (thinking) rememberLoopPhase(1200L) else null
    Box(Modifier.size(size + 8.dp), contentAlignment = Alignment.Center) {
        if (phase != null) {
            // 光弧的渐变只随主色变，不必每帧新建
            val arc = remember(primary) { Brush.sweepGradient(listOf(Color.Transparent, primary)) }
            Canvas(Modifier.size(size + 8.dp)) {
                val stroke = 1.6.dp.toPx()
                rotate(phase.value * 360f) {
                    drawArc(
                        arc,
                        startAngle = 0f, sweepAngle = 300f, useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(this.size.width - stroke, this.size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
        Box(
            Modifier.size(size).clip(CircleShape).background(primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Glyphs.Spark, contentDescription = null, tint = primary, modifier = Modifier.size(size * 0.58f))
        }
    }
}

/** 一组会折行的筛选项。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightChipFlow(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/**
 * 条件一句话：[lead] + 加粗的 [emphasis] + [tail]，例如「二楼南区 · 按 **靠窗 · 安静** 挑」。
 * 给了 [filters] 尾巴就是「调整」，点开在下面原地展开筛选，「完成」收起。
 */
@Composable
fun InsightContextLine(lead: String, emphasis: String = "", tail: String = "", filters: (@Composable ColumnScope.() -> Unit)? = null) {
    var editing by rememberSaveable { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                buildAnnotatedString {
                    append(lead)
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = DzhzTheme.colors.ink)) { append(emphasis) }
                    append(tail)
                },
                style = DzhzTheme.type.note,
                color = DzhzTheme.colors.muted,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (filters != null) {
                TextLink(LocalUiWords.current.let { if (editing) it.finish else it.adjust }, { editing = !editing }, expanded = editing)
            }
        }
        // 间距算在展开的那一段里，跟着一起收；留在外面的话，收完那一刻会突然少掉一截
        if (filters != null) ExpandBody(editing) { Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = filters) }
    }
}

/** 结果的一句总括。 */
@Composable
fun InsightSummary(text: String?) {
    if (text.isNullOrBlank()) return
    Text(text, style = DzhzTheme.type.body, fontWeight = FontWeight.Medium)
}

/** 结果列表：一条接一条，靠留白分开。行的按压底比文字宽出 [ROW_INSET]，文字仍和上下的正文左右对齐。 */
@Composable
fun <T> InsightList(items: List<T>, row: @Composable (T) -> Unit) {
    if (items.isEmpty()) return
    Column(Modifier.bleed(ROW_INSET)) {
        for (item in items) row(item)
    }
}

private val ROW_INSET = 8.dp

/** 行尾的图标动作；[done] 后变 ✓ 且不能再点。 */
@Composable
fun InsightIconAction(icon: ImageVector, contentDescription: String, onClick: () -> Unit, emphasized: Boolean = false, done: Boolean = false) {
    val tint = when {
        done -> DzhzTheme.colors.muted.copy(alpha = 0.6f)
        emphasized -> DzhzTheme.colors.accent
        else -> DzhzTheme.colors.muted
    }
    AppIconButton(onClick, Modifier.size(36.dp), enabled = !done) {
        SoftSwap(done, blur = 4.dp) { Icon(if (it) Glyphs.Check else icon, contentDescription, Modifier.size(20.dp), tint = tint) }
    }
}

/** 提醒：灯泡 + 一句话。 */
@Composable
fun InsightTip(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Glyphs.Idea, contentDescription = null, tint = InsightAmber, modifier = Modifier.padding(top = 1.dp).size(16.dp))
        Text(text, style = DzhzTheme.type.note, color = DzhzTheme.colors.muted)
    }
}

private val InsightAmber = Color(0xFFE9A23B)

/**
 * 问一句的输入框：圆角的一体输入，[leading] 放内嵌标记（如日期），右侧是发送键，跑的时候呼吸。
 * 发送键画什么、念什么由 [submitIcon]、[submitLabel] 定：要生成内容的用 ✦，转进对话的用箭头，一眼分得开。
 * 空着时在下面浮出 [suggestions]，点一下填进去；[showSuggestions] 为假时要聚焦才出。
 */
@Composable
fun InsightComposer(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit,
    busy: Boolean = false,
    suggestions: List<String> = emptyList(),
    showSuggestions: Boolean = false,
    submitIcon: ImageVector = Glyphs.Spark,
    submitLabel: String = LocalUiWords.current.send,
    /** 为假时发送键变淡、点不动（空着不该发的输入框用）。 */
    submitEnabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val send = { if (!busy && submitEnabled) onSubmit() }
    Column(Modifier.onFocusChanged { focused = it.hasFocus }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MessageField(
            value, onValueChange, placeholder, maxLines = 1,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }),
            leading = leading?.let { slot -> { Box(Modifier.align(Alignment.CenterVertically).padding(start = 4.dp)) { slot() } } },
            trailing = { SendKey(send, enabled = submitEnabled && !busy, icon = submitIcon, label = submitLabel) },
        )
        if ((focused || showSuggestions) && value.isBlank() && suggestions.isNotEmpty()) InsightChipFlow {
            suggestions.forEach { s -> PillButton(s, { onValueChange(s) }, small = true) }
        }
    }
}

/** 输入框里的内嵌标记：内嵌色底、主色字 + ▾。 */
@Composable
fun InsightToken(text: String, onClick: () -> Unit) {
    val touch = rememberTouch(light = SpotlightPreset.OpaqueSmall1, follow = false)
    Row(
        Modifier.heightIn(min = 32.dp).touchable(touch).solidSurface(touch, ContinuousCapsule, LayerColors.button)
            .clickable(remember { MutableInteractionSource() }, null, role = Role.DropdownList, onClick = onClick).padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text, style = DzhzTheme.type.note, fontWeight = FontWeight.Medium, color = DzhzTheme.colors.accent, maxLines = 1)
        Icon(Glyphs.ExpandDown, contentDescription = null, tint = DzhzTheme.colors.accent, modifier = Modifier.size(16.dp))
    }
}

/** 一句灰字说明。 */
@Composable
fun InsightHint(text: String) {
    Text(text, style = DzhzTheme.type.note, color = DzhzTheme.colors.muted)
}

/** 加载骨架：三行长短不一的 [SkeletonBlock]。 */
@Composable
private fun InsightShimmer() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1f, 0.86f, 0.62f).forEach { w ->
            SkeletonBlock(Modifier.fillMaxWidth(w).height(14.dp), cornerRadius = 7.dp)
        }
    }
}
