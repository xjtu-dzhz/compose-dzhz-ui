package io.github.dzhz.ui.background

import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.dzhz.ui.motion.rememberAmbientSeconds
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import io.github.dzhz.ui.glass.base.RuntimeShader
import io.github.dzhz.ui.glass.base.asComposeShader
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.platform.Log
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 可复用的 Mesh 渐变背景。 */
@Composable
fun MeshBackground(
    modifier: Modifier = Modifier,
    lightVertexColors: List<List<Color>>,
    darkVertexColors: List<List<Color>>,
    periodMillis: Int = 12000,
    animated: Boolean = true,
    runForMillis: Long = Long.MAX_VALUE,
) {
    val dark = LocalIsDarkTheme.current
    val vertexColors = if (dark) darkVertexColors else lightVertexColors
    val gridRows = vertexColors.size
    val gridColumns = vertexColors.firstOrNull()?.size ?: 0
    require(gridRows >= 2 && gridColumns >= 2 && vertexColors.all { it.size == gridColumns }) {
        "MeshBackground 需要一个至少 2x2 的矩形顶点网格，且 light/dark 两套颜色形状要一致"
    }
    // 着色器只做 3x3（现在唯一的用法就是 3x3）；别的形状、没有显卡加速时画静止的
    val shader = if (gridRows == 3 && gridColumns == 3 && glassEffectsSupported) rememberMeshShader() else null
    if (shader == null) return StaticMeshBackground(modifier, vertexColors)
    var expired by remember { mutableStateOf(false) }
    val seconds = rememberAmbientSeconds(animated && !expired)
    if (runForMillis != Long.MAX_VALUE) LaunchedEffect(runForMillis) { snapshotFlow { seconds.floatValue * 1000f >= runForMillis }.first { it }; expired = true }
    // 只在绘制阶段读相位：动画只触发这一小块图层重画，不重组
    ShaderMesh(shader, modifier, vertexColors) { seconds.floatValue * 1000f / periodMillis * TWO_PI % TWO_PI }
}

/** 静止的 Mesh 渐变：Android 用 MeshGradientPainter，其余端是 [LinearMeshBackground]。 */
@Composable
internal expect fun StaticMeshBackground(modifier: Modifier, vertexColors: List<List<Color>>)

/** 把顶点颜色压平成一个线性渐变。 */
@Composable
internal fun LinearMeshBackground(modifier: Modifier, vertexColors: List<List<Color>>) {
    val flat = vertexColors.flatten()
    val brush = remember(flat) {
        if (flat.size >= 2) Brush.linearGradient(flat) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Box(modifier.fillMaxSize().background(brush))
}

private const val TWO_PI = (2 * PI).toFloat()

/** 3x3 网格的 Mesh 渐变：先按中心顶点的漂移把坐标平滑地扭一下（扭曲量在四边为 0，所以边框上的顶点纹丝不动、四周不露底色），再在网格里做平滑的双线性插值。 */
private const val MESH_AGSL = """
uniform float2 size;
uniform float2 drift;
uniform half4 c00; uniform half4 c01; uniform half4 c02;
uniform half4 c10; uniform half4 c11; uniform half4 c12;
uniform half4 c20; uniform half4 c21; uniform half4 c22;

half4 main(float2 coord) {
    float2 uv = coord / size;
    // 中心鼓、四边为 0 的扭曲：中心顶点移到 0.5 + drift，边框不动
    float bump = sin(3.14159265 * uv.x) * sin(3.14159265 * uv.y);
    float2 q = clamp(uv - drift * bump, 0.0, 1.0) * 2.0;
    float2 f = fract(q);
    if (q.x >= 2.0) { f.x = 1.0; }
    if (q.y >= 2.0) { f.y = 1.0; }
    f = f * f * (3.0 - 2.0 * f);
    bool right = q.x >= 1.0;
    bool bottom = q.y >= 1.0;
    half4 a; half4 b; half4 c; half4 d;
    if (!bottom && !right) { a = c00; b = c01; c = c10; d = c11; }
    else if (!bottom) { a = c01; b = c02; c = c11; d = c12; }
    else if (!right) { a = c10; b = c11; c = c20; d = c21; }
    else { a = c11; b = c12; c = c21; d = c22; }
    return mix(mix(a, b, half(f.x)), mix(c, d, half(f.x)), half(f.y));
}
"""

@Composable
internal fun rememberMeshShader(): RuntimeShader? = remember {
    runCatching { RuntimeShader(MESH_AGSL) }
        .onFailure { Log.w("MeshBackground", "网格渐变着色器编译失败，退回静止渐变", it) }
        .getOrNull()
}

@Composable
internal fun ShaderMesh(
    shader: RuntimeShader,
    modifier: Modifier,
    colors: List<List<Color>>,
    phase: () -> Float,
) {
    Box(
        modifier
            .fillMaxSize()
            // 声明这块只要 60Hz：12 秒一圈的缓慢漂移用不着 120Hz。页面上只要有东西在连续动，
            // 渲染线程每帧都得把整个窗口重新合成一遍；
            // 支持自适应刷新率的屏幕会据此把整屏降到 60Hz，省下的是整屏的合成，而不只是这张卡
            .then(shaderFrameRate ?: Modifier)
            // 独立图层：页面滚动只挪这一层的位置，不触发重画
            .graphicsLayer()
            .drawWithCache {
                shader.setFloatUniform("size", size.width, size.height)
                // RuntimeShader 的颜色逐个传（颜色都不透明，不涉及预乘）
                for (row in 0..2) for (col in 0..2) {
                    val c = colors[row][col]
                    shader.setFloatUniform("c$row$col", c.red, c.green, c.blue, c.alpha)
                }
                onDrawBehind {
                    val p = phase()
                    // 中心顶点漂移：幅度是短边的 12%，横竖两个方向频率错开，走的是一条李萨如曲线而不是来回直线
                    val amp = 0.12f * minOf(size.width, size.height)
                    shader.setFloatUniform("drift", amp * cos(p) / size.width, amp * sin(p * 1.3f) / size.height)
                    // Skiko 在 makeShader 时快照 uniform，必须先更新漂移量
                    drawRect(ShaderBrush(shader.asComposeShader()))
                }
            },
    )
}
