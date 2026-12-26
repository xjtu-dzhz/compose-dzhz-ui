package io.github.dzhz.ui.background

/**
 * 着色器里的平滑噪声：每个格点有一个随机方向，格子里的值由四角的方向和到四角的距离决定，再用五次曲线接起来。
 * `drift(p)` 叠四层，每层细一倍、浅一半，中间转一个角度，叠起来看不出横竖的格子。
 */
internal const val AGSL_NOISE: String = """float2 slant(float2 cell) {
    float h = fract(dot(cell, float2(0.7548776662, 0.5698402910)));
    h = fract((h + 0.317) * (h * 61.7 + 23.9));
    return float2(cos(h * 6.2831853), sin(h * 6.2831853));
}

float ripple(float2 p) {
    float2 cell = floor(p);
    float2 at = p - cell;
    float2 k = at * at * at * (at * (at * 6.0 - 15.0) + 10.0);
    float top = mix(dot(slant(cell), at), dot(slant(cell + float2(1.0, 0.0)), at - float2(1.0, 0.0)), k.x);
    float low = mix(dot(slant(cell + float2(0.0, 1.0)), at - float2(0.0, 1.0)), dot(slant(cell + float2(1.0, 1.0)), at - float2(1.0, 1.0)), k.x);
    return mix(top, low, k.y);
}

float drift(float2 p) {
    float sum = 0.0;
    float weight = 0.5;
    for (int i = 0; i < 4; i++) {
        sum += weight * ripple(p);
        p = float2(p.x * 1.6 - p.y * 1.2, p.x * 1.2 + p.y * 1.6) + 5.1;
        weight *= 0.5;
    }
    return sum;
}"""
