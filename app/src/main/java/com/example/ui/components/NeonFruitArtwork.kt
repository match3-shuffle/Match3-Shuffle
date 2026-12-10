package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.FruitType
import com.example.game.SpecialPower
import com.example.ui.theme.FruitBlueberry
import com.example.ui.theme.FruitBlueberryGlow
import com.example.ui.theme.FruitDragonfruit
import com.example.ui.theme.FruitDragonfruitGlow
import com.example.ui.theme.FruitGrape
import com.example.ui.theme.FruitGrapeGlow
import com.example.ui.theme.FruitLemon
import com.example.ui.theme.FruitLemonGlow
import com.example.ui.theme.FruitLime
import com.example.ui.theme.FruitLimeGlow
import com.example.ui.theme.FruitStrawberry
import com.example.ui.theme.FruitStrawberryGlow
import com.example.ui.theme.FruitTangerine
import com.example.ui.theme.FruitTangerineGlow
import com.example.ui.theme.LaserLime
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarGold
import kotlin.math.cos
import kotlin.math.sin

fun FruitType.primaryColor(): Color = when (this) {
    FruitType.STRAWBERRY -> FruitStrawberry
    FruitType.LEMON -> FruitLemon
    FruitType.LIME -> FruitLime
    FruitType.BLUEBERRY -> FruitBlueberry
    FruitType.GRAPE -> FruitGrape
    FruitType.TANGERINE -> FruitTangerine
    FruitType.DRAGONFRUIT -> FruitDragonfruit
}

fun FruitType.glowColor(): Color = when (this) {
    FruitType.STRAWBERRY -> FruitStrawberryGlow
    FruitType.LEMON -> FruitLemonGlow
    FruitType.LIME -> FruitLimeGlow
    FruitType.BLUEBERRY -> FruitBlueberryGlow
    FruitType.GRAPE -> FruitGrapeGlow
    FruitType.TANGERINE -> FruitTangerineGlow
    FruitType.DRAGONFRUIT -> FruitDragonfruitGlow
}

@Composable
fun NeonFruitPiece(
    fruit: FruitType,
    special: SpecialPower,
    isSelected: Boolean,
    specialPulseProvider: () -> Float = { 1f },
    specialSpinProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val pulse = if (special != SpecialPower.NONE) specialPulseProvider() else 1f
        val spin = if (special != SpecialPower.NONE) specialSpinProvider() else 0f
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.43f

        // Subtle jewel radiance behind gem
        val haloAlpha = if (isSelected) 0.52f else 0.22f
        val haloRadius = r * 1.30f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    fruit.primaryColor().copy(alpha = haloAlpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy)
        )

        // Special Power back-glow
        when (special) {
            SpecialPower.FLAME -> {
                drawCircle(
                    color = FruitTangerine.copy(alpha = 0.55f),
                    radius = r * 1.08f * pulse,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.06f)
                )
            }
            SpecialPower.STARBURST -> {
                rotate(spin, pivot = Offset(cx, cy)) {
                    val beamLen = r * 1.28f
                    drawLine(
                        color = NeonCyan.copy(alpha = 0.85f),
                        start = Offset(cx - beamLen, cy),
                        end = Offset(cx + beamLen, cy),
                        strokeWidth = w * 0.065f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = NeonCyan.copy(alpha = 0.85f),
                        start = Offset(cx, cy - beamLen),
                        end = Offset(cx, cy + beamLen),
                        strokeWidth = w * 0.065f,
                        cap = StrokeCap.Round
                    )
                }
            }
            SpecialPower.HYPERNOVA -> {
                drawHypernovaCore(cx, cy, r, spin, pulse)
                return@Canvas
            }
            SpecialPower.NONE -> Unit
        }

        // Draw 7 distinct realistic faceted gems
        when (fruit) {
            FruitType.STRAWBERRY -> drawRubyOctagon(cx, cy, r)
            FruitType.LEMON -> drawCitrineDiamond(cx, cy, r)
            FruitType.LIME -> drawEmeraldHexagon(cx, cy, r)
            FruitType.BLUEBERRY -> drawSapphireTrilliant(cx, cy, r)
            FruitType.GRAPE -> drawAmethystTeardrop(cx, cy, r)
            FruitType.TANGERINE -> drawAmberBrilliantCircle(cx, cy, r)
            FruitType.DRAGONFRUIT -> drawTourmalinePentagon(cx, cy, r)
        }

        // Special foreground emblem badge
        if (special == SpecialPower.FLAME) {
            drawCircle(
                color = SolarGold.copy(alpha = 0.92f),
                radius = r * 0.22f,
                center = Offset(cx + r * 0.58f, cy - r * 0.58f)
            )
            drawCircle(
                color = Color.White,
                radius = r * 0.10f,
                center = Offset(cx + r * 0.58f, cy - r * 0.58f)
            )
        } else if (special == SpecialPower.STARBURST) {
            drawCircle(
                color = Color.White,
                radius = r * 0.19f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = NeonCyan,
                radius = r * 0.33f,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.08f)
            )
        }
    }
}

private fun buildPolyPath(points: List<Offset>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            lineTo(points[i].x, points[i].y)
        }
        close()
    }
}

private fun DrawScope.drawFacetedPolyGem(
    outer: List<Offset>,
    table: List<Offset>,
    brightColor: Color,
    midColor: Color,
    deepColor: Color,
    tableCenter: Offset,
    radius: Float,
    catchlightOffset: Offset
) {
    val outerPath = buildPolyPath(outer)
    val tablePath = buildPolyPath(table)

    // Base jewel body gradient (top-left lit -> bottom-right deep pavilion)
    drawPath(
        path = outerPath,
        brush = Brush.linearGradient(
            colors = listOf(brightColor, midColor, deepColor),
            start = Offset(tableCenter.x - radius, tableCenter.y - radius),
            end = Offset(tableCenter.x + radius, tableCenter.y + radius)
        )
    )

    // Directional crown bevel facets connecting outer girdle to inner table
    val n = outer.size
    for (i in 0 until n) {
        val next = (i + 1) % n
        val p1 = outer[i]
        val p2 = outer[next]
        val t2 = table[next]
        val t1 = table[i]
        val mx = (p1.x + p2.x) * 0.5f - tableCenter.x
        val my = (p1.y + p2.y) * 0.5f - tableCenter.y
        // Top-left normals get bright refraction; bottom-right get rich dark shadow
        val lightDot = (-mx - my) / (radius * 1.4f + 0.001f)
        val facetOverlay = when {
            lightDot > 0.32f -> Color.White.copy(alpha = 0.28f)
            lightDot > 0.0f -> brightColor.copy(alpha = 0.22f)
            lightDot > -0.32f -> deepColor.copy(alpha = 0.32f)
            else -> Color.Black.copy(alpha = 0.36f)
        }
        drawPath(
            path = buildPolyPath(listOf(p1, p2, t2, t1)),
            color = facetOverlay
        )
        // Subtle bevel ridge line
        drawLine(
            color = Color.White.copy(alpha = 0.34f),
            start = p1,
            end = t1,
            strokeWidth = radius * 0.042f,
            cap = StrokeCap.Round
        )
    }

    // Inner flat jewel table with internal light fire
    drawPath(
        path = tablePath,
        brush = Brush.linearGradient(
            colors = listOf(
                brightColor.copy(alpha = 0.92f),
                midColor,
                deepColor.copy(alpha = 0.95f)
            ),
            start = Offset(tableCenter.x - radius * 0.45f, tableCenter.y - radius * 0.45f),
            end = Offset(tableCenter.x + radius * 0.55f, tableCenter.y + radius * 0.55f)
        )
    )
    drawPath(
        path = tablePath,
        color = Color.White.copy(alpha = 0.48f),
        style = Stroke(width = radius * 0.045f, join = StrokeJoin.Round)
    )

    // Crisp outer rim
    drawPath(
        path = outerPath,
        color = brightColor.copy(alpha = 0.85f),
        style = Stroke(width = radius * 0.055f, join = StrokeJoin.Round)
    )

    // Specular glass catchlight
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = radius * 0.11f,
        center = catchlightOffset
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.055f,
        center = Offset(catchlightOffset.x + radius * 0.14f, catchlightOffset.y - radius * 0.08f)
    )
}

// 1. Crimson Ruby — Chamfered Emerald-Cut Square/Octagon
private fun DrawScope.drawRubyOctagon(cx: Float, cy: Float, r: Float) {
    val a = r * 0.92f
    val k = r * 0.44f
    val outer = listOf(
        Offset(cx - k, cy - a),
        Offset(cx + k, cy - a),
        Offset(cx + a, cy - k),
        Offset(cx + a, cy + k),
        Offset(cx + k, cy + a),
        Offset(cx - k, cy + a),
        Offset(cx - a, cy + k),
        Offset(cx - a, cy - k)
    )
    val ia = r * 0.53f
    val ik = r * 0.25f
    val table = listOf(
        Offset(cx - ik, cy - ia),
        Offset(cx + ik, cy - ia),
        Offset(cx + ia, cy - ik),
        Offset(cx + ia, cy + ik),
        Offset(cx + ik, cy + ia),
        Offset(cx - ik, cy + ia),
        Offset(cx - ia, cy + ik),
        Offset(cx - ia, cy - ik)
    )
    drawFacetedPolyGem(
        outer = outer,
        table = table,
        brightColor = FruitStrawberryGlow,
        midColor = FruitStrawberry,
        deepColor = Color(0xFF7D001E),
        tableCenter = Offset(cx, cy),
        radius = r,
        catchlightOffset = Offset(cx - r * 0.34f, cy - r * 0.34f)
    )
}

// 2. Golden Citrine — Classic 4-Point Diamond / Rhombus Cut
private fun DrawScope.drawCitrineDiamond(cx: Float, cy: Float, r: Float) {
    val rx = r * 0.96f
    val ry = r * 1.02f
    val outer = listOf(
        Offset(cx, cy - ry),
        Offset(cx + rx, cy),
        Offset(cx, cy + ry),
        Offset(cx - rx, cy)
    )
    val table = listOf(
        Offset(cx, cy - ry * 0.54f),
        Offset(cx + rx * 0.54f, cy),
        Offset(cx, cy + ry * 0.54f),
        Offset(cx - rx * 0.54f, cy)
    )
    drawFacetedPolyGem(
        outer = outer,
        table = table,
        brightColor = FruitLemonGlow,
        midColor = FruitLemon,
        deepColor = Color(0xFF9C5D00),
        tableCenter = Offset(cx, cy),
        radius = r,
        catchlightOffset = Offset(cx - r * 0.22f, cy - r * 0.26f)
    )
    // Extra star facet crosslines across the table for authentic diamond brilliance
    drawLine(
        color = Color.White.copy(alpha = 0.24f),
        start = table[0],
        end = table[2],
        strokeWidth = r * 0.032f
    )
    drawLine(
        color = Color.White.copy(alpha = 0.24f),
        start = table[3],
        end = table[1],
        strokeWidth = r * 0.032f
    )
}

// 3. Royal Emerald — Sharp 6-Sided Hexagon Cut
private fun DrawScope.drawEmeraldHexagon(cx: Float, cy: Float, r: Float) {
    val outer = (0 until 6).map { i ->
        val angle = Math.toRadians((i * 60 - 90).toDouble())
        Offset(
            cx + (cos(angle) * r * 0.98f).toFloat(),
            cy + (sin(angle) * r * 0.98f).toFloat()
        )
    }
    val table = (0 until 6).map { i ->
        val angle = Math.toRadians((i * 60 - 90).toDouble())
        Offset(
            cx + (cos(angle) * r * 0.55f).toFloat(),
            cy + (sin(angle) * r * 0.55f).toFloat()
        )
    }
    drawFacetedPolyGem(
        outer = outer,
        table = table,
        brightColor = FruitLimeGlow,
        midColor = FruitLime,
        deepColor = Color(0xFF005226),
        tableCenter = Offset(cx, cy),
        radius = r,
        catchlightOffset = Offset(cx - r * 0.26f, cy - r * 0.28f)
    )
}

// 4. Ice Sapphire — 3-Sided Trilliant Cut
private fun DrawScope.drawSapphireTrilliant(cx: Float, cy: Float, r: Float) {
    val cyShift = cy + r * 0.14f
    val outer = (0 until 3).map { i ->
        val angle = Math.toRadians((i * 120 - 90).toDouble())
        Offset(
            cx + (cos(angle) * r * 1.06f).toFloat(),
            cyShift + (sin(angle) * r * 1.06f).toFloat()
        )
    }
    val table = (0 until 3).map { i ->
        val angle = Math.toRadians((i * 120 - 90).toDouble())
        Offset(
            cx + (cos(angle) * r * 0.55f).toFloat(),
            cyShift + (sin(angle) * r * 0.55f).toFloat()
        )
    }
    drawFacetedPolyGem(
        outer = outer,
        table = table,
        brightColor = FruitBlueberryGlow,
        midColor = FruitBlueberry,
        deepColor = Color(0xFF002975),
        tableCenter = Offset(cx, cyShift),
        radius = r,
        catchlightOffset = Offset(cx - r * 0.14f, cyShift - r * 0.34f)
    )
}

// 5. Violet Amethyst — Faceted Pear / Teardrop Cut
private fun DrawScope.drawAmethystTeardrop(cx: Float, cy: Float, r: Float) {
    val deepViolet = Color(0xFF3E0075)
    val outer = Path().apply {
        moveTo(cx, cy - r * 1.02f)
        cubicTo(
            cx + r * 0.55f, cy - r * 0.42f,
            cx + r * 0.98f, cy + r * 0.16f,
            cx + r * 0.72f, cy + r * 0.64f
        )
        cubicTo(
            cx + r * 0.42f, cy + r * 1.04f,
            cx - r * 0.42f, cy + r * 1.04f,
            cx - r * 0.72f, cy + r * 0.64f
        )
        cubicTo(
            cx - r * 0.98f, cy + r * 0.16f,
            cx - r * 0.55f, cy - r * 0.42f,
            cx, cy - r * 1.02f
        )
        close()
    }
    drawPath(
        path = outer,
        brush = Brush.linearGradient(
            colors = listOf(FruitGrapeGlow, FruitGrape, deepViolet),
            start = Offset(cx - r * 0.8f, cy - r),
            end = Offset(cx + r * 0.8f, cy + r)
        )
    )
    // Left lit wing facet & right shadow wing facet for 3D teardrop volume
    val leftWing = Path().apply {
        moveTo(cx, cy - r * 1.02f)
        cubicTo(
            cx - r * 0.55f, cy - r * 0.42f,
            cx - r * 0.98f, cy + r * 0.16f,
            cx - r * 0.72f, cy + r * 0.64f
        )
        lineTo(cx, cy + r * 0.25f)
        close()
    }
    drawPath(leftWing, color = Color.White.copy(alpha = 0.22f))

    val rightShadow = Path().apply {
        moveTo(cx + r * 0.72f, cy + r * 0.64f)
        cubicTo(
            cx + r * 0.42f, cy + r * 1.04f,
            cx - r * 0.42f, cy + r * 1.04f,
            cx - r * 0.72f, cy + r * 0.64f
        )
        lineTo(cx, cy + r * 0.25f)
        close()
    }
    drawPath(rightShadow, color = Color.Black.copy(alpha = 0.30f))

    // Inner pear table facet
    val inner = Path().apply {
        moveTo(cx, cy - r * 0.55f)
        cubicTo(
            cx + r * 0.34f, cy - r * 0.16f,
            cx + r * 0.54f, cy + r * 0.18f,
            cx + r * 0.40f, cy + r * 0.48f
        )
        cubicTo(
            cx + r * 0.22f, cy + r * 0.72f,
            cx - r * 0.22f, cy + r * 0.72f,
            cx - r * 0.40f, cy + r * 0.48f
        )
        cubicTo(
            cx - r * 0.54f, cy + r * 0.18f,
            cx - r * 0.34f, cy - r * 0.16f,
            cx, cy - r * 0.55f
        )
        close()
    }
    drawPath(
        path = inner,
        brush = Brush.linearGradient(
            colors = listOf(FruitGrapeGlow.copy(alpha = 0.9f), FruitGrape, deepViolet),
            start = Offset(cx - r * 0.4f, cy - r * 0.4f),
            end = Offset(cx + r * 0.4f, cy + r * 0.6f)
        )
    )
    drawPath(
        path = inner,
        color = Color.White.copy(alpha = 0.5f),
        style = Stroke(width = r * 0.045f, join = StrokeJoin.Round)
    )
    // Radial facet lines from apex and shoulders
    drawLine(Color.White.copy(alpha = 0.38f), Offset(cx, cy - r * 1.02f), Offset(cx, cy - r * 0.55f), strokeWidth = r * 0.04f)
    drawLine(Color.White.copy(alpha = 0.30f), Offset(cx - r * 0.72f, cy + r * 0.64f), Offset(cx - r * 0.40f, cy + r * 0.48f), strokeWidth = r * 0.04f)
    drawLine(Color.White.copy(alpha = 0.24f), Offset(cx + r * 0.72f, cy + r * 0.64f), Offset(cx + r * 0.40f, cy + r * 0.48f), strokeWidth = r * 0.04f)

    drawPath(
        path = outer,
        color = FruitGrapeGlow.copy(alpha = 0.85f),
        style = Stroke(width = r * 0.055f, join = StrokeJoin.Round)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = r * 0.105f,
        center = Offset(cx - r * 0.20f, cy + r * 0.05f)
    )
}

// 6. Fire Amber — 8-Faceted Round Brilliant Cut
private fun DrawScope.drawAmberBrilliantCircle(cx: Float, cy: Float, r: Float) {
    val deepAmber = Color(0xFF8A2700)
    val rad = r * 0.94f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(FruitTangerineGlow, FruitTangerine, deepAmber),
            center = Offset(cx - rad * 0.28f, cy - rad * 0.28f),
            radius = rad * 1.35f
        ),
        radius = rad,
        center = Offset(cx, cy)
    )

    // 8 crown star facets around an octagonal table
    val outerPts = (0 until 8).map { i ->
        val ang = Math.toRadians((i * 45 - 90).toDouble())
        Offset(cx + (cos(ang) * rad).toFloat(), cy + (sin(ang) * rad).toFloat())
    }
    val tablePts = (0 until 8).map { i ->
        val ang = Math.toRadians((i * 45 - 67.5).toDouble())
        Offset(cx + (cos(ang) * rad * 0.54f).toFloat(), cy + (sin(ang) * rad * 0.54f).toFloat())
    }

    for (i in 0 until 8) {
        val next = (i + 1) % 8
        val mid = Offset((outerPts[i].x + outerPts[next].x) * 0.5f, (outerPts[i].y + outerPts[next].y) * 0.5f)
        val dot = (-(mid.x - cx) - (mid.y - cy)) / (rad * 1.4f + 0.001f)
        val tint = when {
            dot > 0.28f -> Color.White.copy(alpha = 0.26f)
            dot > -0.1f -> FruitTangerineGlow.copy(alpha = 0.18f)
            else -> Color.Black.copy(alpha = 0.30f)
        }
        drawPath(
            path = buildPolyPath(listOf(outerPts[i], outerPts[next], tablePts[i])),
            color = tint
        )
        drawLine(
            color = Color.White.copy(alpha = 0.34f),
            start = outerPts[i],
            end = tablePts[i],
            strokeWidth = r * 0.036f
        )
        drawLine(
            color = Color.White.copy(alpha = 0.26f),
            start = outerPts[next],
            end = tablePts[i],
            strokeWidth = r * 0.036f
        )
    }

    val tablePath = buildPolyPath(tablePts)
    drawPath(
        path = tablePath,
        brush = Brush.linearGradient(
            colors = listOf(FruitTangerineGlow, FruitTangerine, Color(0xFFB33B00)),
            start = Offset(cx - rad * 0.4f, cy - rad * 0.4f),
            end = Offset(cx + rad * 0.5f, cy + rad * 0.5f)
        )
    )
    drawPath(
        path = tablePath,
        color = Color.White.copy(alpha = 0.52f),
        style = Stroke(width = r * 0.045f, join = StrokeJoin.Round)
    )
    drawCircle(
        color = FruitTangerineGlow.copy(alpha = 0.85f),
        radius = rad,
        center = Offset(cx, cy),
        style = Stroke(width = r * 0.055f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.90f),
        radius = r * 0.12f,
        center = Offset(cx - r * 0.28f, cy - r * 0.28f)
    )
}

// 7. Prism Tourmaline — Crisp 5-Sided Royal Pentagon / Shield Cut
private fun DrawScope.drawTourmalinePentagon(cx: Float, cy: Float, r: Float) {
    val cyShift = cy + r * 0.06f
    val outer = (0 until 5).map { i ->
        val angle = Math.toRadians((i * 72 - 90).toDouble())
        Offset(
            cx + (cos(angle) * r * 0.98f).toFloat(),
            cyShift + (sin(angle) * r * 0.98f).toFloat()
        )
    }
    val table = (0 until 5).map { i ->
        val angle = Math.toRadians((i * 72 - 90).toDouble())
        Offset(
            cx + (cos(angle) * r * 0.54f).toFloat(),
            cyShift + (sin(angle) * r * 0.54f).toFloat()
        )
    }
    drawFacetedPolyGem(
        outer = outer,
        table = table,
        brightColor = FruitDragonfruitGlow,
        midColor = FruitDragonfruit,
        deepColor = Color(0xFF700041),
        tableCenter = Offset(cx, cyShift),
        radius = r,
        catchlightOffset = Offset(cx - r * 0.22f, cyShift - r * 0.28f)
    )
}

private fun DrawScope.drawHypernovaCore(
    cx: Float,
    cy: Float,
    r: Float,
    spin: Float,
    pulse: Float
) {
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(NeonCyan, NeonMagenta, SolarGold, LaserLime, NeonCyan),
            center = Offset(cx, cy)
        ),
        radius = r * 0.94f * pulse,
        center = Offset(cx, cy)
    )
    rotate(spin, pivot = Offset(cx, cy)) {
        for (i in 0 until 6) {
            rotate(i * 60f, pivot = Offset(cx, cy)) {
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(cx, cy - r * 0.35f),
                    end = Offset(cx, cy - r * 1.05f),
                    strokeWidth = r * 0.09f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
    drawCircle(
        color = ObsidianBg,
        radius = r * 0.42f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White,
        radius = r * 0.24f,
        center = Offset(cx, cy)
    )
}
