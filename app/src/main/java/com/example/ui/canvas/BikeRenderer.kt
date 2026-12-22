package com.example.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.BikeBodyStyle
import com.example.data.BikeColorOption
import com.example.data.BikeDefinition
import com.example.data.WheelStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BikePose(
    val wheelAngleRad: Float = 0f,
    val wheelieAngleDeg: Float = 0f,
    val riderLean: Float = 0.25f, // 0 upright .. 1 tucked
    val exhaustFlameIntensity: Float = 0f, // 0..1
    val nitroActive: Boolean = false,
    val showHeadlightBeam: Boolean = true,
    val showRider: Boolean = true,
    val isOpponent: Boolean = false,
)

private data class BikeGeometry(
    val rearAxleX: Float,
    val frontAxleX: Float,
    val wheelRadius: Float,
    val seatY: Float,
    val handleX: Float,
    val handleY: Float,
    val footX: Float,
    val footY: Float,
    val exhaustTipX: Float,
    val exhaustTipY: Float,
    val headlightX: Float,
    val headlightY: Float,
    val taillightX: Float,
    val taillightY: Float,
)

private fun geometryFor(style: BikeBodyStyle): BikeGeometry = when (style) {
    BikeBodyStyle.BEAT_KARBU -> BikeGeometry(
        rearAxleX = -46f, frontAxleX = 48f, wheelRadius = 21f,
        seatY = -49f, handleX = 33f, handleY = -74f, footX = 4f, footY = -21f,
        exhaustTipX = -68f, exhaustTipY = -27f, headlightX = 52f, headlightY = -62f,
        taillightX = -60f, taillightY = -50f,
    )
    BikeBodyStyle.SUPRA_KPH -> BikeGeometry(
        rearAxleX = -52f, frontAxleX = 52f, wheelRadius = 23f,
        seatY = -51f, handleX = 34f, handleY = -76f, footX = -4f, footY = -20f,
        exhaustTipX = -75f, exhaustTipY = -28f, headlightX = 50f, headlightY = -67f,
        taillightX = -66f, taillightY = -53f,
    )
    BikeBodyStyle.SATRIA_FU -> BikeGeometry(
        rearAxleX = -53f, frontAxleX = 56f, wheelRadius = 22f,
        seatY = -53f, handleX = 39f, handleY = -69f, footX = -10f, footY = -23f,
        exhaustTipX = -75f, exhaustTipY = -36f, headlightX = 58f, headlightY = -60f,
        taillightX = -68f, taillightY = -57f,
    )
    BikeBodyStyle.BEAT_DELUXE -> BikeGeometry(
        rearAxleX = -48f, frontAxleX = 50f, wheelRadius = 21f,
        seatY = -50f, handleX = 35f, handleY = -74f, footX = 5f, footY = -20f,
        exhaustTipX = -70f, exhaustTipY = -27f, headlightX = 56f, headlightY = -60f,
        taillightX = -62f, taillightY = -52f,
    )
    BikeBodyStyle.MX_KING -> BikeGeometry(
        rearAxleX = -56f, frontAxleX = 58f, wheelRadius = 24f,
        seatY = -55f, handleX = 39f, handleY = -75f, footX = -12f, footY = -24f,
        exhaustTipX = -80f, exhaustTipY = -36f, headlightX = 62f, headlightY = -61f,
        taillightX = -73f, taillightY = -59f,
    )
    BikeBodyStyle.VARIO_OLD -> BikeGeometry(
        rearAxleX = -52f, frontAxleX = 53f, wheelRadius = 22f,
        seatY = -52f, handleX = 36f, handleY = -76f, footX = 6f, footY = -21f,
        exhaustTipX = -74f, exhaustTipY = -28f, headlightX = 59f, headlightY = -59f,
        taillightX = -68f, taillightY = -54f,
    )
    BikeBodyStyle.VARIO_GEN2 -> BikeGeometry(
        rearAxleX = -54f, frontAxleX = 56f, wheelRadius = 23f,
        seatY = -53f, handleX = 37f, handleY = -77f, footX = 5f, footY = -21f,
        exhaustTipX = -77f, exhaustTipY = -29f, headlightX = 63f, headlightY = -58f,
        taillightX = -70f, taillightY = -55f,
    )
    BikeBodyStyle.PCX -> BikeGeometry(
        rearAxleX = -62f, frontAxleX = 66f, wheelRadius = 25f,
        seatY = -51f, handleX = 40f, handleY = -80f, footX = 16f, footY = -21f,
        exhaustTipX = -87f, exhaustTipY = -32f, headlightX = 72f, headlightY = -56f,
        taillightX = -82f, taillightY = -53f,
    )
}

/**
 * Draws any of the 8 Indonesian motorcycles facing right, with ground contact at (centerX, groundY).
 */
fun DrawScope.drawDetailedBike(
    bike: BikeDefinition,
    colorOption: BikeColorOption,
    centerX: Float,
    groundY: Float,
    scale: Float,
    pose: BikePose,
) {
    val g = geometryFor(bike.bodyStyle)
    val primary = colorOption.primaryColor
    val accent = colorOption.accentColor
    val primaryLight = lightenColor(primary, 0.28f)
    val primaryDark = darkenColor(primary, 0.34f)
    val bodyBrush = Brush.verticalGradient(listOf(primaryLight, primary, primaryDark))

    // Soft elliptical ground shadow beneath the bike
    drawOval(
        color = Color(0x88000000),
        topLeft = Offset(centerX + (g.rearAxleX - g.wheelRadius * 1.15f) * scale, groundY - 5f * scale),
        size = Size(((g.frontAxleX - g.rearAxleX) + g.wheelRadius * 2.3f) * scale, 11f * scale),
    )

    withTransform({
        translate(left = centerX, top = groundY)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        // Rotate around rear axle for wheelie!
        if (pose.wheelieAngleDeg > 0.2f) {
            rotate(degrees = -pose.wheelieAngleDeg, pivot = Offset(g.rearAxleX, -g.wheelRadius))
        }
    }) {
        // Headlight volumetric night beam
        if (pose.showHeadlightBeam) {
            val beamColor = if (pose.isOpponent) Color(0x38FFF1B0) else Color(0x46E6F7FF)
            val beamPath = Path().apply {
                moveTo(g.headlightX, g.headlightY - 3f)
                lineTo(g.headlightX + 195f, g.headlightY - 34f)
                lineTo(g.headlightX + 195f, g.headlightY + 38f)
                lineTo(g.headlightX, g.headlightY + 6f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(beamColor, Color.Transparent),
                    startX = g.headlightX,
                    endX = g.headlightX + 195f,
                ),
            )
        }

        // Front & Rear Wheels
        drawWheel(g.rearAxleX, -g.wheelRadius, g.wheelRadius, bike.wheelStyle, pose.wheelAngleRad, isFront = false)
        drawWheel(g.frontAxleX, -g.wheelRadius, g.wheelRadius, bike.wheelStyle, pose.wheelAngleRad, isFront = true)

        // Front telescopic fork & rear shockbreaker
        val forkColor = if (bike.bodyStyle == BikeBodyStyle.MX_KING) Color(0xFFE5B339) else Color(0xFF94A3B8)
        drawLine(
            color = forkColor,
            start = Offset(g.frontAxleX - 2f, -g.wheelRadius),
            end = Offset(g.handleX + 8f, g.handleY + 12f),
            strokeWidth = if (bike.bodyStyle == BikeBodyStyle.PCX || bike.bodyStyle == BikeBodyStyle.MX_KING) 6.5f else 5.2f,
            cap = StrokeCap.Round,
        )
        // Rear shock
        drawLine(
            color = Color(0xFFD93848),
            start = Offset(g.rearAxleX + 4f, -g.wheelRadius - 2f),
            end = Offset(g.rearAxleX + 14f, g.seatY + 12f),
            strokeWidth = 4.6f,
            cap = StrokeCap.Round,
        )
        if (bike.bodyStyle == BikeBodyStyle.SUPRA_KPH || bike.bodyStyle == BikeBodyStyle.PCX) {
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(g.rearAxleX + 4f, -g.wheelRadius - 2f),
                end = Offset(g.rearAxleX + 14f, g.seatY + 12f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round,
            )
        }

        // Draw Rider behind handlebars/leg shield if desired
        if (pose.showRider) {
            drawRider(bike, g, colorOption, pose.riderLean)
        }

        // Draw Swingarm / CVT crankcase block
        drawRoundRect(
            color = Color(0xFF28303F),
            topLeft = Offset(g.rearAxleX - 4f, -g.wheelRadius - 8f),
            size = Size(if (bike.transmission.isManual) 44f else 48f, 15f),
            cornerRadius = CornerRadius(7f, 7f),
        )
        if (!bike.transmission.isManual) {
            // CVT cover highlight
            drawOval(
                color = Color(0xFF475569),
                topLeft = Offset(g.rearAxleX - 4f, -g.wheelRadius - 6f),
                size = Size(30f, 11f),
            )
        } else {
            // Chain & engine cylinder fins
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset(-6f, -38f),
                size = Size(24f, 20f),
                cornerRadius = CornerRadius(5f, 5f),
            )
            drawLine(
                color = Color(0xFF94A3B8),
                start = Offset(g.rearAxleX, -g.wheelRadius - 2f),
                end = Offset(4f, -24f),
                strokeWidth = 2.4f,
            )
        }

        // Body silhouette unique to each motorcycle!
        when (bike.bodyStyle) {
            BikeBodyStyle.BEAT_KARBU -> drawBeatKarbuBody(bodyBrush, accent)
            BikeBodyStyle.SUPRA_KPH -> drawSupraKphBody(bodyBrush, accent)
            BikeBodyStyle.SATRIA_FU -> drawSatriaFuBody(bodyBrush, accent)
            BikeBodyStyle.BEAT_DELUXE -> drawBeatDeluxeBody(bodyBrush, accent)
            BikeBodyStyle.MX_KING -> drawMxKingBody(bodyBrush, accent)
            BikeBodyStyle.VARIO_OLD -> drawVarioOldBody(bodyBrush, accent)
            BikeBodyStyle.VARIO_GEN2 -> drawVarioGen2Body(bodyBrush, accent)
            BikeBodyStyle.PCX -> drawPcxBody(bodyBrush, accent)
        }

        // Front & Rear fenders
        drawArc(
            color = primary,
            startAngle = 215f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(g.frontAxleX - g.wheelRadius - 5f, -g.wheelRadius * 2f - 5f),
            size = Size((g.wheelRadius + 5f) * 2f, (g.wheelRadius + 5f) * 2f),
            style = Stroke(width = 5.5f, cap = StrokeCap.Round),
        )

        // Handlebar + Grip + Mirror (spion)
        drawLine(
            color = Color(0xFF1F2937),
            start = Offset(g.handleX - 4f, g.handleY),
            end = Offset(g.handleX + 6f, g.handleY - 2f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
        // Mirror stalk & mirror
        drawLine(
            color = Color(0xFF64748B),
            start = Offset(g.handleX + 2f, g.handleY - 2f),
            end = Offset(g.handleX + 8f, g.handleY - 14f),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(g.handleX + 3f, g.handleY - 18f),
            size = Size(12f, 6f),
            cornerRadius = CornerRadius(3f, 3f),
        )

        // Exhaust pipe (knalpot) with stainless/titanium accent
        val mufflerPath = Path().apply {
            moveTo(g.footX + 6f, -14f)
            lineTo(g.rearAxleX + 12f, g.exhaustTipY + 8f)
            lineTo(g.exhaustTipX, g.exhaustTipY)
            lineTo(g.exhaustTipX + 2f, g.exhaustTipY + 8f)
            lineTo(g.rearAxleX + 14f, g.exhaustTipY + 14f)
            close()
        }
        drawPath(
            path = mufflerPath,
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF334155), Color(0xFF94A3B8), Color(0xFF1E293B)),
                startX = g.exhaustTipX,
                endX = g.footX + 6f,
            ),
        )
        // Muffler tip ring
        drawCircle(
            color = Color(0xFFE2E8F0),
            radius = 3.2f,
            center = Offset(g.exhaustTipX, g.exhaustTipY + 3.5f),
        )

        // Exhaust flame / nitro jet at tip!
        if (pose.nitroActive) {
            val flameLen = 52f + (sin(pose.wheelAngleRad * 7f) * 10f)
            val jet = Path().apply {
                moveTo(g.exhaustTipX, g.exhaustTipY - 2f)
                lineTo(g.exhaustTipX - flameLen, g.exhaustTipY + 4f)
                lineTo(g.exhaustTipX, g.exhaustTipY + 10f)
                close()
            }
            drawPath(
                jet,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xFF0088FF), Color(0xFF00E5FF), Color.White),
                    startX = g.exhaustTipX - flameLen,
                    endX = g.exhaustTipX,
                ),
            )
        } else if (pose.exhaustFlameIntensity > 0.05f) {
            val flameLen = 28f * pose.exhaustFlameIntensity + 8f
            val flame = Path().apply {
                moveTo(g.exhaustTipX, g.exhaustTipY - 1f)
                lineTo(g.exhaustTipX - flameLen, g.exhaustTipY + 4f)
                lineTo(g.exhaustTipX, g.exhaustTipY + 9f)
                close()
            }
            drawPath(
                flame,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xFFFF3D00), Color(0xFFFFC400), Color.White),
                    startX = g.exhaustTipX - flameLen,
                    endX = g.exhaustTipX,
                ),
            )
        }

        // Glowing Headlight & Taillight
        drawOval(
            color = Color(0xFFFFFBEB),
            topLeft = Offset(g.headlightX - 4f, g.headlightY - 4f),
            size = Size(9f, 8f),
        )
        drawCircle(
            color = Color(0x6600E5FF),
            radius = 8f,
            center = Offset(g.headlightX + 1f, g.headlightY),
        )
        drawOval(
            color = Color(0xFFFF2244),
            topLeft = Offset(g.taillightX - 4f, g.taillightY - 3f),
            size = Size(8f, 6f),
        )
        drawCircle(
            color = Color(0x55FF1744),
            radius = 8f,
            center = Offset(g.taillightX, g.taillightY),
        )
    }
}

private fun DrawScope.drawWheel(
    cx: Float,
    cy: Float,
    radius: Float,
    style: WheelStyle,
    angleRad: Float,
    isFront: Boolean,
) {
    val tireThick = 6.5f
    val rimRadius = radius - tireThick * 0.5f

    // Rubber tire
    drawCircle(
        color = Color(0xFF14171F),
        radius = radius - tireThick * 0.4f,
        center = Offset(cx, cy),
        style = Stroke(width = tireThick),
    )
    // Rim inner ring
    val rimColor = when (style) {
        WheelStyle.SPOKE -> Color(0xFFD8E1EC)
        WheelStyle.CAST_5 -> Color(0xFF64748B)
        WheelStyle.CAST_SPORT -> Color(0xFFF59E0B).copy(alpha = 0.85f)
    }
    drawCircle(
        color = rimColor,
        radius = rimRadius - 2.6f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4f),
    )

    // Rotating spokes
    rotate(degrees = (angleRad * 180f / PI).toFloat(), pivot = Offset(cx, cy)) {
        val spokeCount = when (style) {
            WheelStyle.SPOKE -> 12
            WheelStyle.CAST_5 -> 5
            WheelStyle.CAST_SPORT -> 6
        }
        val spokeWidth = when (style) {
            WheelStyle.SPOKE -> 1.1f
            WheelStyle.CAST_5 -> 3.0f
            WheelStyle.CAST_SPORT -> 2.3f
        }
        for (i in 0 until spokeCount) {
            val a = (2f * PI.toFloat() * i / spokeCount)
            val ex = cx + cos(a) * (rimRadius - 2.8f)
            val ey = cy + sin(a) * (rimRadius - 2.8f)
            drawLine(
                color = if (style == WheelStyle.SPOKE) Color(0xFFCBD5E1) else Color(0xFF334155),
                start = Offset(cx, cy),
                end = Offset(ex, ey),
                strokeWidth = spokeWidth,
                cap = StrokeCap.Round,
            )
            if (style == WheelStyle.CAST_SPORT) {
                val a2 = a + 0.16f
                drawLine(
                    color = Color(0xFF475569),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a2) * (rimRadius - 2.8f), cy + sin(a2) * (rimRadius - 2.8f)),
                    strokeWidth = 1.9f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    // Front brake disc (cakram depan)
    if (isFront) {
        drawCircle(
            color = Color(0xFF94A3B8),
            radius = radius * 0.42f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.4f),
        )
    }

    // Hub axle
    drawCircle(
        color = Color(0xFFE2E8F0),
        radius = 4.2f,
        center = Offset(cx, cy),
    )
}

private fun DrawScope.drawRider(
    bike: BikeDefinition,
    g: BikeGeometry,
    colorOption: BikeColorOption,
    lean: Float,
) {
    val hipX = g.rearAxleX + if (bike.bodyStyle == BikeBodyStyle.PCX) 34f else 28f
    val hipY = g.seatY - 2f
    val shoulderX = hipX + 18f + lean * 18f
    val shoulderY = hipY - 34f + lean * 10f
    val headX = shoulderX + 12f + lean * 6f
    val headY = shoulderY - 12f

    // Rider jacket dark racing tone with subtle bike accent stripe
    val jacketColor = Color(0xFF1F2937)
    val pantsColor = Color(0xFF111827)

    // Back leg
    val kneeX = (hipX + g.footX) * 0.5f + 16f
    val kneeY = (hipY + g.footY) * 0.5f - 6f
    val legPath = Path().apply {
        moveTo(hipX, hipY)
        lineTo(kneeX, kneeY)
        lineTo(g.footX, g.footY)
    }
    drawPath(legPath, color = pantsColor, style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Sneaker
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(g.footX - 6f, g.footY - 3f),
        size = Size(16f, 7f),
        cornerRadius = CornerRadius(3f, 3f),
    )

    // Torso / Jacket
    val torsoPath = Path().apply {
        moveTo(hipX - 4f, hipY + 2f)
        lineTo(shoulderX - 6f, shoulderY - 4f)
        lineTo(shoulderX + 8f, shoulderY + 4f)
        lineTo(hipX + 10f, hipY + 4f)
        close()
    }
    drawPath(torsoPath, color = jacketColor)
    // Accent shoulder stripe
    drawLine(
        color = colorOption.accentColor,
        start = Offset(hipX + 4f, hipY - 4f),
        end = Offset(shoulderX + 2f, shoulderY + 2f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round,
    )

    // Arm reaching handlebar
    val armPath = Path().apply {
        moveTo(shoulderX, shoulderY + 1f)
        lineTo((shoulderX + g.handleX) * 0.5f, (shoulderY + g.handleY) * 0.5f + 6f)
        lineTo(g.handleX, g.handleY)
    }
    drawPath(armPath, color = jacketColor, style = Stroke(width = 8.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Glove
    drawCircle(color = Color(0xFF0F172A), radius = 4.5f, center = Offset(g.handleX, g.handleY))

    // Helmet with glossy shell and tinted visor
    drawCircle(color = colorOption.primaryColor, radius = 12.5f, center = Offset(headX, headY))
    drawCircle(
        color = Color(0xFF0B0F1A),
        radius = 12.5f,
        center = Offset(headX, headY),
        style = Stroke(width = 1.6f),
    )
    // Visor
    val visorPath = Path().apply {
        moveTo(headX + 2f, headY - 5f)
        lineTo(headX + 13f, headY - 1f)
        lineTo(headX + 11f, headY + 5f)
        lineTo(headX + 1f, headY + 3f)
        close()
    }
    drawPath(visorPath, color = Color(0xFF0EA5E9).copy(alpha = 0.72f))
    // Helmet highlight
    drawArc(
        color = Color.White.copy(alpha = 0.55f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(headX - 10f, headY - 10f),
        size = Size(20f, 20f),
        style = Stroke(width = 2.0f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawBeatKarbuBody(body: Brush, accent: Color) {
    // Compact slim scooter body + flat deck
    val rear = Path().apply {
        moveTo(-60f, -50f)
        lineTo(-10f, -49f)
        lineTo(0f, -24f)
        lineTo(-42f, -24f)
        lineTo(-56f, -38f)
        close()
    }
    drawPath(rear, body)
    // Footboard
    drawLine(Color(0xFF1F2937), Offset(-4f, -22f), Offset(28f, -22f), strokeWidth = 7f, cap = StrokeCap.Round)
    // Front retro apron
    val front = Path().apply {
        moveTo(22f, -22f)
        lineTo(31f, -66f)
        lineTo(52f, -64f)
        lineTo(44f, -36f)
        lineTo(30f, -22f)
        close()
    }
    drawPath(front, body)
    // Gloss stripe
    drawLine(accent, Offset(-50f, -42f), Offset(-14f, -42f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    // Compact seat
    drawRoundRect(Color(0xFF111827), Offset(-48f, -56f), Size(46f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawSupraKphBody(body: Brush, accent: Color) {
    // Classic underbone bebek silhouette with curved leg shield
    val rear = Path().apply {
        moveTo(-66f, -54f)
        lineTo(-8f, -49f)
        lineTo(0f, -32f)
        lineTo(-34f, -26f)
        lineTo(-58f, -42f)
        close()
    }
    drawPath(rear, body)
    // Curved classic leg shield (sayap)
    val shield = Path().apply {
        moveTo(6f, -32f)
        lineTo(24f, -62f)
        lineTo(44f, -61f)
        lineTo(34f, -28f)
        lineTo(14f, -24f)
        close()
    }
    drawPath(shield, body)
    // Headlight cowl
    drawRoundRect(Color(0xFF1F2937), Offset(28f, -73f), Size(23f, 13f), CornerRadius(5f, 5f))
    // Classic side stripe
    drawLine(accent, Offset(-58f, -46f), Offset(-14f, -41f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(accent, Offset(18f, -50f), Offset(36f, -48f), strokeWidth = 2.5f, cap = StrokeCap.Round)
    // Flat long bebek seat
    drawRoundRect(Color(0xFF111827), Offset(-55f, -58f), Size(52f, 10f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawSatriaFuBody(body: Brush, accent: Color) {
    // Razor-sharp hyper-underbone "Ayam Jago"
    val tail = Path().apply {
        moveTo(-68f, -58f)
        lineTo(-10f, -47f)
        lineTo(-2f, -38f)
        lineTo(-28f, -34f)
        lineTo(-52f, -46f)
        close()
    }
    drawPath(tail, body)
    // Exposed slim frame rail
    drawLine(Color(0xFF94A3B8), Offset(-12f, -44f), Offset(28f, -50f), strokeWidth = 5f, cap = StrokeCap.Round)
    // Sharp lancip nose headlamp
    val nose = Path().apply {
        moveTo(30f, -66f)
        lineTo(59f, -60f)
        lineTo(48f, -51f)
        lineTo(32f, -54f)
        close()
    }
    drawPath(nose, body)
    // Under engine belly cowl
    val belly = Path().apply {
        moveTo(-4f, -19f)
        lineTo(24f, -20f)
        lineTo(30f, -28f)
        lineTo(6f, -27f)
        close()
    }
    drawPath(belly, body)
    drawLine(accent, Offset(-58f, -50f), Offset(-16f, -43f), strokeWidth = 3f, cap = StrokeCap.Round)
    // Sporty stepped slim seat
    val seat = Path().apply {
        moveTo(-54f, -58f)
        lineTo(-12f, -51f)
        lineTo(-14f, -45f)
        lineTo(-50f, -51f)
        close()
    }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawBeatDeluxeBody(body: Brush, accent: Color) {
    // Sleek modern matte scooter with sharp LED creases
    val rear = Path().apply {
        moveTo(-62f, -54f)
        lineTo(-6f, -48f)
        lineTo(4f, -24f)
        lineTo(-42f, -24f)
        lineTo(-58f, -40f)
        close()
    }
    drawPath(rear, body)
    drawLine(Color(0xFF1E293B), Offset(-2f, -21f), Offset(28f, -21f), strokeWidth = 7f, cap = StrokeCap.Round)
    val front = Path().apply {
        moveTo(22f, -21f)
        lineTo(30f, -67f)
        lineTo(58f, -60f)
        lineTo(48f, -34f)
        lineTo(30f, -21f)
        close()
    }
    drawPath(front, body)
    drawLine(accent, Offset(-54f, -45f), Offset(-10f, -42f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.45f), Offset(32f, -63f), Offset(54f, -58f), strokeWidth = 1.8f)
    drawRoundRect(Color(0xFF111827), Offset(-50f, -56f), Size(48f, 9f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawMxKingBody(body: Brush, accent: Color) {
    // Sporty wide super-moped with aggressive side fairing
    val rear = Path().apply {
        moveTo(-74f, -61f)
        lineTo(-10f, -50f)
        lineTo(-2f, -36f)
        lineTo(-34f, -33f)
        lineTo(-60f, -48f)
        close()
    }
    drawPath(rear, body)
    // Aggressive side fairing
    val fairing = Path().apply {
        moveTo(-4f, -24f)
        lineTo(14f, -54f)
        lineTo(52f, -64f)
        lineTo(63f, -59f)
        lineTo(46f, -31f)
        lineTo(24f, -22f)
        close()
    }
    drawPath(fairing, body)
    // Sharp racing stripes
    drawLine(accent, Offset(-64f, -52f), Offset(-16f, -45f), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawLine(accent, Offset(18f, -48f), Offset(50f, -56f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.45f), Offset(18f, -52f), Offset(52f, -60f), strokeWidth = 1.8f)
    // Split sport seat
    val seat = Path().apply {
        moveTo(-58f, -62f)
        lineTo(-10f, -52f)
        lineTo(-12f, -45f)
        lineTo(-54f, -54f)
        close()
    }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawVarioOldBody(body: Brush, accent: Color) {
    // Sharp twin-eye angular Vario LED Old
    val rear = Path().apply {
        moveTo(-69f, -56f)
        lineTo(-8f, -48f)
        lineTo(4f, -24f)
        lineTo(-42f, -25f)
        lineTo(-60f, -42f)
        close()
    }
    drawPath(rear, body)
    drawLine(Color(0xFF1F2937), Offset(-2f, -22f), Offset(28f, -22f), strokeWidth = 7f, cap = StrokeCap.Round)
    val front = Path().apply {
        moveTo(22f, -22f)
        lineTo(28f, -68f)
        lineTo(61f, -58f)
        lineTo(49f, -31f)
        lineTo(31f, -22f)
        close()
    }
    drawPath(front, body)
    // Angular DRL brow line
    drawLine(Color(0xFFE0F2FE), Offset(40f, -60f), Offset(59f, -56f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-58f, -47f), Offset(-14f, -41f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-55f, -58f), Size(50f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawVarioGen2Body(body: Brush, accent: Color) {
    // Wider aggressive Vario Gen 2 with muscular lines
    val rear = Path().apply {
        moveTo(-71f, -58f)
        lineTo(-6f, -49f)
        lineTo(6f, -24f)
        lineTo(-44f, -24f)
        lineTo(-62f, -42f)
        close()
    }
    drawPath(rear, body)
    drawLine(Color(0xFF1F2937), Offset(-2f, -22f), Offset(30f, -22f), strokeWidth = 8f, cap = StrokeCap.Round)
    val front = Path().apply {
        moveTo(20f, -22f)
        lineTo(27f, -70f)
        lineTo(64f, -57f)
        lineTo(52f, -29f)
        lineTo(30f, -22f)
        close()
    }
    drawPath(front, body)
    // Twin DRL strip
    drawLine(Color(0xFF38BDF8), Offset(38f, -62f), Offset(62f, -55f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-60f, -48f), Offset(-12f, -41f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.42f), Offset(-56f, -51f), Offset(-14f, -45f), strokeWidth = 1.6f)
    drawRoundRect(Color(0xFF0F172A), Offset(-57f, -59f), Size(53f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawPcxBody(body: Brush, accent: Color) {
    // Big, bongsor maxi-scooter Honda PCX with tall windshield & plush stepped seat
    val rear = Path().apply {
        moveTo(-82f, -54f)
        lineTo(-6f, -46f)
        lineTo(14f, -22f)
        lineTo(-50f, -22f)
        lineTo(-74f, -38f)
        close()
    }
    drawPath(rear, body)
    // Center tunnel maxi-scooter spine
    val spine = Path().apply {
        moveTo(-8f, -46f)
        lineTo(28f, -49f)
        lineTo(34f, -21f)
        lineTo(-2f, -21f)
        close()
    }
    drawPath(spine, body)
    // Massive sculpted front fairing
    val front = Path().apply {
        moveTo(22f, -21f)
        lineTo(30f, -72f)
        lineTo(66f, -66f)
        lineTo(74f, -52f)
        lineTo(58f, -28f)
        lineTo(36f, -21f)
        close()
    }
    drawPath(front, body)
    // Tall smoked windshield
    val shield = Path().apply {
        moveTo(42f, -68f)
        lineTo(56f, -94f)
        lineTo(65f, -91f)
        lineTo(62f, -66f)
        close()
    }
    drawPath(shield, Color(0xFF38BDF8).copy(alpha = 0.28f))
    drawPath(shield, Color(0xFF94A3B8).copy(alpha = 0.65f), style = Stroke(width = 1.6f))
    // Big curved DRL signature
    drawLine(Color(0xFFE0F2FE), Offset(48f, -63f), Offset(72f, -53f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-72f, -42f), Offset(-14f, -36f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.50f), Offset(-68f, -46f), Offset(-14f, -41f), strokeWidth = 1.8f)
    // Plush stepped sofa seat
    val seat = Path().apply {
        moveTo(-66f, -58f)
        lineTo(-32f, -57f)
        lineTo(-22f, -49f)
        lineTo(-2f, -49f)
        lineTo(-4f, -41f)
        lineTo(-64f, -47f)
        close()
    }
    drawPath(seat, Color(0xFF111827))
}

private fun lightenColor(c: Color, factor: Float): Color = Color(
    red = (c.red + (1f - c.red) * factor).coerceIn(0f, 1f),
    green = (c.green + (1f - c.green) * factor).coerceIn(0f, 1f),
    blue = (c.blue + (1f - c.blue) * factor).coerceIn(0f, 1f),
    alpha = c.alpha,
)

private fun darkenColor(c: Color, factor: Float): Color = Color(
    red = (c.red * (1f - factor)).coerceIn(0f, 1f),
    green = (c.green * (1f - factor)).coerceIn(0f, 1f),
    blue = (c.blue * (1f - factor)).coerceIn(0f, 1f),
    alpha = c.alpha,
)
