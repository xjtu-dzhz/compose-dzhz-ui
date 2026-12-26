package io.github.dzhz.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import io.github.dzhz.ui.surface.CardLight
import io.github.dzhz.ui.surface.liftedGlow
import kotlin.math.roundToInt

/** 压在顶栏与所有卡片之上。 */
private const val GHOST_Z_INDEX = 20f

/** 拖动中略微放大、略透，读作「被拿起来了」；落位途中补回真身的比例与不透明，换真身那一下才不跳。 */
private const val GHOST_DRAG_SCALE = 1.04f
private const val GHOST_DRAG_ALPHA = 0.92f

/**
 * 跟手的那一张：和真卡一模一样，画在最上层；松手后飞向落点（或飞回起手位置）再消失。
 * 只在移动卡片时出现，改大小时是被改的那块自己跟手。
 */
@Composable
internal fun BoardDragGhost(board: BoardState, faces: Map<String, CardFace>, look: BoardLook, light: CardLight) {
    val session = board.session
    val settling = board.ghostSettling
    if (!session.draggingTile && !settling) return
    val face = session.faceKey?.let { faces[it] } ?: return
    val geometry = board.dragGeometry
    if (!geometry.ready) return
    val density = LocalDensity.current
    val gap = with(density) { BoardTileGap.toPx() }
    val width = (session.sizeCells.x * geometry.colUnit - gap).coerceAtLeast(1f)
    val height = (session.sizeCells.y * geometry.rowUnit - gap).coerceAtLeast(1f)
    val corner = look.corner.coerceAtMost(with(density) { minOf(width, height).toDp() } / 2)
    val editProgress = board.motion.editProgress
    val path = board.ghostPath
    fun landing(): Offset = if (board.ghostArmed) board.ghostSettle.value else path[0]

    // 两头都要和真身对上：拿起时从真身此刻的比例起步，松手后一边飞向落点、一边变回真身的比例与不透明，
    // 位置、缩放、透明度共用一个进度
    val startScale = remember { 1f - (1f - EDIT_TILE_SCALE) * editProgress() }
    val pickup = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pickup.animateTo(1f, BoardGrabMotion) }

    Box(
        Modifier
            // 跟手阶段：手指 − 抓取点（视口坐标）。结算阶段的位置在下面的图层里给
            .offset { (if (settling) Offset.Zero else session.ghostOrigin).let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } }
            .size(with(density) { width.toDp() }, with(density) { height.toDp() })
            .zIndex(GHOST_Z_INDEX)
            .graphicsLayer {
                // 落位走完了多少：按离落点还剩的距离算，和位置同一根弹簧、同时到位
                val whole = (path[1] - path[0]).getDistance()
                val full = when {
                    !settling -> 0f
                    whole < 1f -> 1f
                    else -> (1f - (path[1] - landing()).getDistance() / whole).coerceIn(0f, 1f)
                }
                val lift = pickup.value
                val held = startScale + (GHOST_DRAG_SCALE - startScale) * lift
                // 画在整页缩放的外面：自己乘上同一个比例，并把「绕中心缩」换成「绕左上角缩」
                val page = session.boardScale
                // 落位动画的当前值是板内坐标，画的时候才换到页面上：读到的是页面这一帧的真实位置，途中被滚走也跟得上
                val at = if (settling) session.viewportNow(landing()) else Offset.Zero
                translationX = at.x + (page - 1f) * size.width / 2f
                translationY = at.y + (page - 1f) * size.height / 2f
                val rest = 1f - (1f - EDIT_TILE_SCALE) * editProgress()
                scaleX = (held + (rest - held) * full) * page
                scaleY = scaleX
                val dim = 1f + (GHOST_DRAG_ALPHA - 1f) * lift.coerceIn(0f, 1f)
                alpha = dim + (1f - dim) * full
            }
            .liftedGlow(light, RoundedCornerShape(corner), corner),
    ) {
        BoardCard(face, session.sizeCells.x, session.sizeCells.y, look, cornerRadius = corner, modifier = Modifier.fillMaxSize())
    }
}
