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
import com.example.data.BikeVisualUpgrades
import com.example.data.WheelStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BikePose(
    val wheelAngleRad: Float = 0f,
    val wheelieAngleDeg: Float = 0f,
    val riderLean: Float = 0.25f,
    val exhaustFlameIntensity: Float = 0f,
    val nitroActive: Boolean = false,
    val showHeadlightBeam: Boolean = true,
    val showRider: Boolean = true,
    val isOpponent: Boolean = false,
    val visualUpgrades: BikeVisualUpgrades = BikeVisualUpgrades(),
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
    BikeBodyStyle.MIO_KARBU -> BikeGeometry(
        rearAxleX = -45f, frontAxleX = 47f, wheelRadius = 20.5f,
        seatY = -48f, handleX = 32f, handleY = -73f, footX = 4f, footY = -20f,
        exhaustTipX = -67f, exhaustTipY = -26f, headlightX = 50f, headlightY = -61f,
        taillightX = -58f, taillightY = -49f,
    )
    BikeBodyStyle.MIO_J -> BikeGeometry(
        rearAxleX = -47f, frontAxleX = 49f, wheelRadius = 21f,
        seatY = -49f, handleX = 34f, handleY = -74f, footX = 5f, footY = -20f,
        exhaustTipX = -69f, exhaustTipY = -27f, headlightX = 54f, headlightY = -61f,
        taillightX = -61f, taillightY = -51f,
    )
    BikeBodyStyle.SUPRA_KPH -> BikeGeometry(
        rearAxleX = -52f, frontAxleX = 52f, wheelRadius = 23f,
        seatY = -51f, handleX = 34f, handleY = -76f, footX = -4f, footY = -20f,
        exhaustTipX = -75f, exhaustTipY = -28f, headlightX = 50f, headlightY = -67f,
        taillightX = -66f, taillightY = -53f,
    )
    BikeBodyStyle.VEGA_R -> BikeGeometry(
        rearAxleX = -50f, frontAxleX = 51f, wheelRadius = 22f,
        seatY = -50f, handleX = 33f, handleY = -74f, footX = -4f, footY = -20f,
        exhaustTipX = -72f, exhaustTipY = -27f, headlightX = 51f, headlightY = -64f,
        taillightX = -64f, taillightY = -52f,
    )
    BikeBodyStyle.JUPITER_Z -> BikeGeometry(
        rearAxleX = -52f, frontAxleX = 53f, wheelRadius = 22.5f,
        seatY = -51f, handleX = 35f, handleY = -75f, footX = -5f, footY = -21f,
        exhaustTipX = -75f, exhaustTipY = -29f, headlightX = 55f, headlightY = -62f,
        taillightX = -66f, taillightY = -54f,
    )
    BikeBodyStyle.F1ZR -> BikeGeometry(
        rearAxleX = -52f, frontAxleX = 53f, wheelRadius = 22f,
        seatY = -52f, handleX = 35f, handleY = -74f, footX = -6f, footY = -21f,
        exhaustTipX = -77f, exhaustTipY = -33f, headlightX = 54f, headlightY = -63f,
        taillightX = -67f, taillightY = -54f,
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
    BikeBodyStyle.AEROX -> BikeGeometry(
        rearAxleX = -58f, frontAxleX = 60f, wheelRadius = 25f,
        seatY = -54f, handleX = 38f, handleY = -78f, footX = 7f, footY = -22f,
        exhaustTipX = -82f, exhaustTipY = -34f, headlightX = 68f, headlightY = -56f,
        taillightX = -77f, taillightY = -58f,
    )
    BikeBodyStyle.NMAX -> BikeGeometry(
        rearAxleX = -61f, frontAxleX = 64f, wheelRadius = 25f,
        seatY = -52f, handleX = 39f, handleY = -81f, footX = 14f, footY = -21f,
        exhaustTipX = -85f, exhaustTipY = -31f, headlightX = 70f, headlightY = -57f,
        taillightX = -80f, taillightY = -54f,
    )
    BikeBodyStyle.PCX -> BikeGeometry(
        rearAxleX = -62f, frontAxleX = 66f, wheelRadius = 25f,
        seatY = -51f, handleX = 40f, handleY = -80f, footX = 16f, footY = -21f,
        exhaustTipX = -87f, exhaustTipY = -32f, headlightX = 72f, headlightY = -56f,
        taillightX = -82f, taillightY = -53f,
    )
    BikeBodyStyle.RX_KING -> BikeGeometry(
        rearAxleX = -57f, frontAxleX = 59f, wheelRadius = 24f,
        seatY = -55f, handleX = 34f, handleY = -80f, footX = -8f, footY = -23f,
        exhaustTipX = -86f, exhaustTipY = -31f, headlightX = 59f, headlightY = -66f,
        taillightX = -75f, taillightY = -56f,
    )
}

/**
 * Draws any of the 16 Indonesian motorcycles facing right, with visual part upgrades
 * (knalpot shape & titanium blue tint, racing rim color, wider tire + sidewall lettering).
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
    val vis = pose.visualUpgrades
    val primary = colorOption.primaryColor
    val accent = colorOption.accentColor
    val primaryLight = lightenColor(primary, 0.28f)
    val primaryDark = darkenColor(primary, 0.34f)
    val bodyBrush = Brush.verticalGradient(listOf(primaryLight, primary, primaryDark))

    // Ground shadow
    drawOval(
        color = Color(0x88000000),
        topLeft = Offset(centerX + (g.rearAxleX - g.wheelRadius * 1.15f) * scale, groundY - 5f * scale),
        size = Size(((g.frontAxleX - g.rearAxleX) + g.wheelRadius * 2.3f) * scale, 11f * scale),
    )

    withTransform({
        translate(left = centerX, top = groundY)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        if (pose.wheelieAngleDeg > 0.2f) {
            rotate(degrees = -pose.wheelieAngleDeg, pivot = Offset(g.rearAxleX, -g.wheelRadius))
        }
    }) {
        // Headlight volumetric beam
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

        // Front & Rear Wheels with visible Rim Color & Tire Width/Sidewall upgrades!
        drawWheel(g.rearAxleX, -g.wheelRadius, g.wheelRadius, bike.wheelStyle, pose.wheelAngleRad, isFront = false, vis = vis)
        drawWheel(g.frontAxleX, -g.wheelRadius, g.wheelRadius, bike.wheelStyle, pose.wheelAngleRad, isFront = true, vis = vis)

        // Front telescopic fork
        val forkColor = if (bike.bodyStyle == BikeBodyStyle.MX_KING || bike.bodyStyle == BikeBodyStyle.AEROX) {
            Color(0xFFE5B339)
        } else {
            Color(0xFF94A3B8)
        }
        drawLine(
            color = forkColor,
            start = Offset(g.frontAxleX - 2f, -g.wheelRadius),
            end = Offset(g.handleX + 8f, g.handleY + 12f),
            strokeWidth = if (bike.bodyStyle == BikeBodyStyle.PCX || bike.bodyStyle == BikeBodyStyle.NMAX || bike.bodyStyle == BikeBodyStyle.AEROX) 6.5f else 5.2f,
            cap = StrokeCap.Round,
        )

        // Rear shockbreaker
        drawLine(
            color = if (vis.rimLevel >= 3) Color(0xFFF59E0B) else Color(0xFFD93848),
            start = Offset(g.rearAxleX + 4f, -g.wheelRadius - 2f),
            end = Offset(g.rearAxleX + 14f, g.seatY + 12f),
            strokeWidth = 4.6f,
            cap = StrokeCap.Round,
        )
        if (bike.bodyStyle == BikeBodyStyle.SUPRA_KPH || bike.bodyStyle == BikeBodyStyle.PCX || bike.bodyStyle == BikeBodyStyle.NMAX || bike.bodyStyle == BikeBodyStyle.RX_KING) {
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(g.rearAxleX + 4f, -g.wheelRadius - 2f),
                end = Offset(g.rearAxleX + 14f, g.seatY + 12f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round,
            )
        }

        // Rider behind bars/shield
        if (pose.showRider) {
            drawRider(bike, g, colorOption, pose.riderLean)
        }

        // Swingarm / Engine block / CVT cover
        drawRoundRect(
            color = Color(0xFF28303F),
            topLeft = Offset(g.rearAxleX - 4f, -g.wheelRadius - 8f),
            size = Size(if (bike.transmission.isManual) 44f else 48f, 15f),
            cornerRadius = CornerRadius(7f, 7f),
        )
        if (!bike.transmission.isManual) {
            drawOval(
                color = Color(0xFF475569),
                topLeft = Offset(g.rearAxleX - 4f, -g.wheelRadius - 6f),
                size = Size(30f, 11f),
            )
        } else {
            // Exposed cooling-fin cylinder block
            drawRoundRect(
                color = if (bike.bodyStyle == BikeBodyStyle.RX_KING) Color(0xFF94A3B8) else Color(0xFF475569),
                topLeft = Offset(-6f, -40f),
                size = Size(26f, 22f),
                cornerRadius = CornerRadius(5f, 5f),
            )
            // Cooling fins for 2-stroke / classic look
            if (bike.isTwoStroke) {
                for (fi in 0..3) {
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(-4f, -36f + fi * 4.5f),
                        end = Offset(18f, -36f + fi * 4.5f),
                        strokeWidth = 1.6f,
                    )
                }
            }
            drawLine(
                color = Color(0xFF94A3B8),
                start = Offset(g.rearAxleX, -g.wheelRadius - 2f),
                end = Offset(4f, -24f),
                strokeWidth = 2.4f,
            )
        }

        // Body silhouette unique to each of the 16 bikes!
        when (bike.bodyStyle) {
            BikeBodyStyle.BEAT_KARBU -> drawBeatKarbuBody(bodyBrush, accent)
            BikeBodyStyle.MIO_KARBU -> drawMioKarbuBody(bodyBrush, accent)
            BikeBodyStyle.MIO_J -> drawMioJBody(bodyBrush, accent)
            BikeBodyStyle.SUPRA_KPH -> drawSupraKphBody(bodyBrush, accent)
            BikeBodyStyle.VEGA_R -> drawVegaRBody(bodyBrush, accent)
            BikeBodyStyle.JUPITER_Z -> drawJupiterZBody(bodyBrush, accent)
            BikeBodyStyle.F1ZR -> drawF1zrBody(bodyBrush, accent)
            BikeBodyStyle.SATRIA_FU -> drawSatriaFuBody(bodyBrush, accent)
            BikeBodyStyle.BEAT_DELUXE -> drawBeatDeluxeBody(bodyBrush, accent)
            BikeBodyStyle.MX_KING -> drawMxKingBody(bodyBrush, accent)
            BikeBodyStyle.VARIO_OLD -> drawVarioOldBody(bodyBrush, accent)
            BikeBodyStyle.VARIO_GEN2 -> drawVarioGen2Body(bodyBrush, accent)
            BikeBodyStyle.AEROX -> drawAeroxBody(bodyBrush, accent)
            BikeBodyStyle.NMAX -> drawNmaxBody(bodyBrush, accent)
            BikeBodyStyle.PCX -> drawPcxBody(bodyBrush, accent)
            BikeBodyStyle.RX_KING -> drawRxKingBody(bodyBrush, accent)
        }

        // Front fender
        drawArc(
            color = primary,
            startAngle = 215f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(g.frontAxleX - g.wheelRadius - 5f, -g.wheelRadius * 2f - 5f),
            size = Size((g.wheelRadius + 5f) * 2f, (g.wheelRadius + 5f) * 2f),
            style = Stroke(width = 5.5f, cap = StrokeCap.Round),
        )

        // Handlebar & mirror
        drawLine(
            color = Color(0xFF1F2937),
            start = Offset(g.handleX - 4f, g.handleY),
            end = Offset(g.handleX + 6f, g.handleY - 2f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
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

        // Upgraded Exhaust Pipe (Knalpot changes shape & color by level 1..5!)
        drawUpgradedExhaust(g, bike.isTwoStroke, vis.exhaustLevel)

        // Exhaust flames / Nitro jet
        if (pose.nitroActive) {
            val flameLen = 54f + (sin(pose.wheelAngleRad * 7f) * 10f)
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

        // Headlight & Taillight glows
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

private fun DrawScope.drawUpgradedExhaust(g: BikeGeometry, isTwoStroke: Boolean, level: Int) {
    val tipX = g.exhaustTipX - (if (level >= 4) 4f else 0f)
    val tipY = g.exhaustTipY - (if (level >= 3) 2f else 0f)

    // Standard thick -> Racing slim tapered!
    val topHalf = when (level) {
        1 -> 6.5f
        2 -> 5.8f
        3 -> 4.6f
        4 -> 3.9f
        else -> 3.6f
    }
    val bottomHalf = when (level) {
        1 -> 8.0f
        2 -> 7.0f
        3 -> 5.5f
        4 -> 4.8f
        else -> 4.4f
    }

    val brush = when {
        level >= 5 -> Brush.horizontalGradient(
            // Burnt blue titanium rainbow racing exhaust!
            listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFD4AF37), Color(0xFF94A3B8)),
            startX = tipX,
            endX = g.footX + 6f,
        )
        level == 4 -> Brush.horizontalGradient(
            listOf(Color(0xFF1E293B), Color(0xFF60A5FA), Color(0xFFCBD5E1), Color(0xFF475569)),
            startX = tipX,
            endX = g.footX + 6f,
        )
        level == 3 -> Brush.horizontalGradient(
            listOf(Color(0xFF475569), Color(0xFFE2E8F0), Color(0xFF64748B)),
            startX = tipX,
            endX = g.footX + 6f,
        )
        else -> Brush.horizontalGradient(
            listOf(Color(0xFF1F2937), Color(0xFF475569), Color(0xFF111827)),
            startX = tipX,
            endX = g.footX + 6f,
        )
    }

    // 2-stroke expansion chamber bulge (knalpot kolong/udang look for F1ZR & RX King!)
    if (isTwoStroke) {
        val chamber = Path().apply {
            moveTo(g.footX + 8f, -15f)
            lineTo(g.rearAxleX + 26f, tipY + 12f)
            lineTo(g.rearAxleX + 10f, tipY + 2f)
            lineTo(tipX, tipY)
            lineTo(tipX + 2f, tipY + 5f)
            lineTo(g.rearAxleX + 12f, tipY + 9f)
            lineTo(g.rearAxleX + 28f, tipY + 21f)
            close()
        }
        drawPath(chamber, brush)
    } else {
        // Header pipe
        drawLine(
            color = if (level >= 5) Color(0xFF60A5FA) else if (level >= 3) Color(0xFF94A3B8) else Color(0xFF334155),
            start = Offset(g.footX + 6f, -14f),
            end = Offset(g.rearAxleX + 12f, tipY + bottomHalf * 0.8f),
            strokeWidth = if (level >= 4) 4.2f else 3.6f,
            cap = StrokeCap.Round,
        )
        // Canister body
        val mufflerPath = Path().apply {
            moveTo(g.rearAxleX + 14f, tipY + topHalf)
            lineTo(tipX, tipY - 1f)
            lineTo(tipX + 2f, tipY + bottomHalf)
            lineTo(g.rearAxleX + 14f, tipY + bottomHalf + 4f)
            close()
        }
        drawPath(mufflerPath, brush)
    }

    // Carbon/Gold tip cap ring on racing exhausts
    drawCircle(
        color = if (level >= 5) Color(0xFF00E5FF) else if (level >= 3) Color(0xFFFDE047) else Color(0xFFE2E8F0),
        radius = if (level >= 4) 3.4f else 2.8f,
        center = Offset(tipX, tipY + 3.2f),
    )
}

private fun DrawScope.drawWheel(
    cx: Float,
    cy: Float,
    radius: Float,
    style: WheelStyle,
    angleRad: Float,
    isFront: Boolean,
    vis: BikeVisualUpgrades,
) {
    // Ban upgrade visibly widens tire wall!
    val tireThick = 5.8f + (vis.tireLevel - 1) * 0.9f
    val rimRadius = radius - tireThick * 0.48f

    // Rubber tire
    drawCircle(
        color = Color(0xFF14171F),
        radius = radius - tireThick * 0.36f,
        center = Offset(cx, cy),
        style = Stroke(width = tireThick),
    )

    // Velg upgrade visibly changes rim color: Std -> Gunmetal -> Gold -> Red -> Electric Blue!
    val rimColor = when (vis.rimLevel) {
        1 -> if (style == WheelStyle.SPOKE) Color(0xFFD8E1EC) else Color(0xFF64748B)
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFF59E0B) // Gold / Emas
        4 -> Color(0xFFEF4444) // Red / Merah
        else -> Color(0xFF38BDF8) // Electric Blue / Biru
    }

    val spokeColor = when (vis.rimLevel) {
        1 -> if (style == WheelStyle.SPOKE) Color(0xFFCBD5E1) else Color(0xFF334155)
        2 -> Color(0xFF475569)
        3 -> Color(0xFFD97706)
        4 -> Color(0xFFB91C1C)
        else -> Color(0xFF0284C7)
    }

    // Bright outer rim lip
    drawCircle(
        color = rimColor,
        radius = rimRadius - 2.4f,
        center = Offset(cx, cy),
        style = Stroke(width = if (vis.rimLevel >= 3) 3.0f else 2.2f),
    )

    rotate(degrees = (angleRad * 180f / PI).toFloat(), pivot = Offset(cx, cy)) {
        // Tire sidewall white racing lettering arcs (Ban Lv.3+!)
        if (vis.tireLevel >= 3) {
            val letterArcLen = if (vis.tireLevel >= 5) 38f else 24f
            val letterColor = if (vis.tireLevel >= 5) Color(0xFFE0F2FE) else Color(0xBBE2E8F0)
            drawArc(
                color = letterColor,
                startAngle = 25f,
                sweepAngle = letterArcLen,
                useCenter = false,
                topLeft = Offset(cx - radius + tireThick * 0.35f, cy - radius + tireThick * 0.35f),
                size = Size((radius - tireThick * 0.35f) * 2f, (radius - tireThick * 0.35f) * 2f),
                style = Stroke(width = 1.7f, cap = StrokeCap.Round),
            )
            drawArc(
                color = letterColor,
                startAngle = 205f,
                sweepAngle = letterArcLen,
                useCenter = false,
                topLeft = Offset(cx - radius + tireThick * 0.35f, cy - radius + tireThick * 0.35f),
                size = Size((radius - tireThick * 0.35f) * 2f, (radius - tireThick * 0.35f) * 2f),
                style = Stroke(width = 1.7f, cap = StrokeCap.Round),
            )
        }

        val spokeCount = when {
            vis.rimLevel >= 4 -> 6
            style == WheelStyle.SPOKE -> 12
            style == WheelStyle.CAST_5 -> 5
            else -> 6
        }
        val spokeWidth = when {
            style == WheelStyle.SPOKE && vis.rimLevel < 3 -> 1.1f
            vis.rimLevel >= 3 -> 2.7f
            else -> 2.5f
        }
        for (i in 0 until spokeCount) {
            val a = (2f * PI.toFloat() * i / spokeCount)
            val ex = cx + cos(a) * (rimRadius - 2.6f)
            val ey = cy + sin(a) * (rimRadius - 2.6f)
            drawLine(
                color = spokeColor,
                start = Offset(cx, cy),
                end = Offset(ex, ey),
                strokeWidth = spokeWidth,
                cap = StrokeCap.Round,
            )
            if (style == WheelStyle.CAST_SPORT || vis.rimLevel >= 4) {
                val a2 = a + 0.16f
                drawLine(
                    color = rimColor.copy(alpha = 0.85f),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a2) * (rimRadius - 2.6f), cy + sin(a2) * (rimRadius - 2.6f)),
                    strokeWidth = 1.7f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    if (isFront) {
        drawCircle(
            color = Color(0xFF94A3B8),
            radius = radius * 0.42f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.4f),
        )
    }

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
    val hipX = g.rearAxleX + if (bike.bodyStyle == BikeBodyStyle.PCX || bike.bodyStyle == BikeBodyStyle.NMAX) 34f else 28f
    val hipY = g.seatY - 2f
    val shoulderX = hipX + 18f + lean * 18f
    val shoulderY = hipY - 34f + lean * 10f
    val headX = shoulderX + 12f + lean * 6f
    val headY = shoulderY - 12f

    val jacketColor = Color(0xFF1F2937)
    val pantsColor = Color(0xFF111827)

    val kneeX = (hipX + g.footX) * 0.5f + 16f
    val kneeY = (hipY + g.footY) * 0.5f - 6f
    val legPath = Path().apply {
        moveTo(hipX, hipY)
        lineTo(kneeX, kneeY)
        lineTo(g.footX, g.footY)
    }
    drawPath(legPath, color = pantsColor, style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(g.footX - 6f, g.footY - 3f),
        size = Size(16f, 7f),
        cornerRadius = CornerRadius(3f, 3f),
    )

    val torsoPath = Path().apply {
        moveTo(hipX - 4f, hipY + 2f)
        lineTo(shoulderX - 6f, shoulderY - 4f)
        lineTo(shoulderX + 8f, shoulderY + 4f)
        lineTo(hipX + 10f, hipY + 4f)
        close()
    }
    drawPath(torsoPath, color = jacketColor)
    drawLine(
        color = colorOption.accentColor,
        start = Offset(hipX + 4f, hipY - 4f),
        end = Offset(shoulderX + 2f, shoulderY + 2f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round,
    )

    val armPath = Path().apply {
        moveTo(shoulderX, shoulderY + 1f)
        lineTo((shoulderX + g.handleX) * 0.5f, (shoulderY + g.handleY) * 0.5f + 6f)
        lineTo(g.handleX, g.handleY)
    }
    drawPath(armPath, color = jacketColor, style = Stroke(width = 8.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color = Color(0xFF0F172A), radius = 4.5f, center = Offset(g.handleX, g.handleY))

    drawCircle(color = colorOption.primaryColor, radius = 12.5f, center = Offset(headX, headY))
    drawCircle(
        color = Color(0xFF0B0F1A),
        radius = 12.5f,
        center = Offset(headX, headY),
        style = Stroke(width = 1.6f),
    )
    val visorPath = Path().apply {
        moveTo(headX + 2f, headY - 5f)
        lineTo(headX + 13f, headY - 1f)
        lineTo(headX + 11f, headY + 5f)
        lineTo(headX + 1f, headY + 3f)
        close()
    }
    drawPath(visorPath, color = Color(0xFF0EA5E9).copy(alpha = 0.72f))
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

// ── Original 8 body silhouettes ──
private fun DrawScope.drawBeatKarbuBody(body: Brush, accent: Color) {
    val rear = Path().apply { moveTo(-60f, -50f); lineTo(-10f, -49f); lineTo(0f, -24f); lineTo(-42f, -24f); lineTo(-56f, -38f); close() }
    drawPath(rear, body)
    drawLine(Color(0xFF1F2937), Offset(-4f, -22f), Offset(28f, -22f), strokeWidth = 7f, cap = StrokeCap.Round)
    val front = Path().apply { moveTo(22f, -22f); lineTo(31f, -66f); lineTo(52f, -64f); lineTo(44f, -36f); lineTo(30f, -22f); close() }
    drawPath(front, body)
    drawLine(accent, Offset(-50f, -42f), Offset(-14f, -42f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF111827), Offset(-48f, -56f), Size(46f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawSupraKphBody(body: Brush, accent: Color) {
    val rear = Path().apply { moveTo(-66f, -54f); lineTo(-8f, -49f); lineTo(0f, -32f); lineTo(-34f, -26f); lineTo(-58f, -42f); close() }
    drawPath(rear, body)
    val shield = Path().apply { moveTo(6f, -32f); lineTo(24f, -62f); lineTo(44f, -61f); lineTo(34f, -28f); lineTo(14f, -24f); close() }
    drawPath(shield, body)
    drawRoundRect(Color(0xFF1F2937), Offset(28f, -73f), Size(23f, 13f), CornerRadius(5f, 5f))
    drawLine(accent, Offset(-58f, -46f), Offset(-14f, -41f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(accent, Offset(18f, -50f), Offset(36f, -48f), strokeWidth = 2.5f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF111827), Offset(-55f, -58f), Size(52f, 10f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawSatriaFuBody(body: Brush, accent: Color) {
    val tail = Path().apply { moveTo(-68f, -58f); lineTo(-10f, -47f); lineTo(-2f, -38f); lineTo(-28f, -34f); lineTo(-52f, -46f); close() }
    drawPath(tail, body)
    drawLine(Color(0xFF94A3B8), Offset(-12f, -44f), Offset(28f, -50f), strokeWidth = 5f, cap = StrokeCap.Round)
    val nose = Path().apply { moveTo(30f, -66f); lineTo(59f, -60f); lineTo(48f, -51f); lineTo(32f, -54f); close() }
    drawPath(nose, body)
    val belly = Path().apply { moveTo(-4f, -19f); lineTo(24f, -20f); lineTo(30f, -28f); lineTo(6f, -27f); close() }
    drawPath(belly, body)
    drawLine(accent, Offset(-58f, -50f), Offset(-16f, -43f), strokeWidth = 3f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-54f, -58f); lineTo(-12f, -51f); lineTo(-14f, -45f); lineTo(-50f, -51f); close() }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawBeatDeluxeBody(body: Brush, accent: Color) {
    val rear = Path().apply { moveTo(-62f, -54f); lineTo(-6f, -48f); lineTo(4f, -24f); lineTo(-42f, -24f); lineTo(-58f, -40f); close() }
    drawPath(rear, body)
    drawLine(Color(0xFF1E293B), Offset(-2f, -21f), Offset(28f, -21f), strokeWidth = 7f, cap = StrokeCap.Round)
    val front = Path().apply { moveTo(22f, -21f); lineTo(30f, -67f); lineTo(58f, -60f); lineTo(48f, -34f); lineTo(30f, -21f); close() }
    drawPath(front, body)
    drawLine(accent, Offset(-54f, -45f), Offset(-10f, -42f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.45f), Offset(32f, -63f), Offset(54f, -58f), strokeWidth = 1.8f)
    drawRoundRect(Color(0xFF111827), Offset(-50f, -56f), Size(48f, 9f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawMxKingBody(body: Brush, accent: Color) {
    val rear = Path().apply { moveTo(-74f, -61f); lineTo(-10f, -50f); lineTo(-2f, -36f); lineTo(-34f, -33f); lineTo(-60f, -48f); close() }
    drawPath(rear, body)
    val fairing = Path().apply { moveTo(-4f, -24f); lineTo(14f, -54f); lineTo(52f, -64f); lineTo(63f, -59f); lineTo(46f, -31f); lineTo(24f, -22f); close() }
    drawPath(fairing, body)
    drawLine(accent, Offset(-64f, -52f), Offset(-16f, -45f), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawLine(accent, Offset(18f, -48f), Offset(50f, -56f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-58f, -62f); lineTo(-10f, -52f); lineTo(-12f, -45f); lineTo(-54f, -54f); close() }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawVarioOldBody(body: Brush, accent: Color) {
    val rear = Path().apply { moveTo(-69f, -56f); lineTo(-8f, -48f); lineTo(4f, -24f); lineTo(-42f, -25f); lineTo(-60f, -42f); close() }
    drawPath(rear, body)
    drawLine(Color(0xFF1F2937), Offset(-2f, -22f), Offset(28f, -22f), strokeWidth = 7f, cap = StrokeCap.Round)
    val front = Path().apply { moveTo(22f, -22f); lineTo(28f, -68f); lineTo(61f, -58f); lineTo(49f, -31f); lineTo(31f, -22f); close() }
    drawPath(front, body)
    drawLine(Color(0xFFE0F2FE), Offset(40f, -60f), Offset(59f, -56f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-58f, -47f), Offset(-14f, -41f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-55f, -58f), Size(50f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawVarioGen2Body(body: Brush, accent: Color) {
    val rear = Path().apply { moveTo(-71f, -58f); lineTo(-6f, -49f); lineTo(6f, -24f); lineTo(-44f, -24f); lineTo(-62f, -42f); close() }
    drawPath(rear, body)
    drawLine(Color(0xFF1F2937), Offset(-2f, -22f), Offset(30f, -22f), strokeWidth = 8f, cap = StrokeCap.Round)
    val front = Path().apply { moveTo(20f, -22f); lineTo(27f, -70f); lineTo(64f, -57f); lineTo(52f, -29f); lineTo(30f, -22f); close() }
    drawPath(front, body)
    drawLine(Color(0xFF38BDF8), Offset(38f, -62f), Offset(62f, -55f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-60f, -48f), Offset(-12f, -41f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-57f, -59f), Size(53f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawPcxBody(body: Brush, accent: Color) {
    val rear = Path().apply { moveTo(-82f, -54f); lineTo(-6f, -46f); lineTo(14f, -22f); lineTo(-50f, -22f); lineTo(-74f, -38f); close() }
    drawPath(rear, body)
    val spine = Path().apply { moveTo(-8f, -46f); lineTo(28f, -49f); lineTo(34f, -21f); lineTo(-2f, -21f); close() }
    drawPath(spine, body)
    val front = Path().apply { moveTo(22f, -21f); lineTo(30f, -72f); lineTo(66f, -66f); lineTo(74f, -52f); lineTo(58f, -28f); lineTo(36f, -21f); close() }
    drawPath(front, body)
    val shield = Path().apply { moveTo(42f, -68f); lineTo(56f, -94f); lineTo(65f, -91f); lineTo(62f, -66f); close() }
    drawPath(shield, Color(0xFF38BDF8).copy(alpha = 0.28f))
    drawPath(shield, Color(0xFF94A3B8).copy(alpha = 0.65f), style = Stroke(width = 1.6f))
    drawLine(Color(0xFFE0F2FE), Offset(48f, -63f), Offset(72f, -53f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-72f, -42f), Offset(-14f, -36f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-66f, -58f); lineTo(-32f, -57f); lineTo(-22f, -49f); lineTo(-2f, -49f); lineTo(-4f, -41f); lineTo(-64f, -47f); close() }
    drawPath(seat, Color(0xFF111827))
}

// ── 8 NEW DISTINCT MOTORCYCLE SILHOUETTES ──
private fun DrawScope.drawMioKarbuBody(body: Brush, accent: Color) {
    // Classic tiny rounded Yamaha Mio Sporty
    val rear = Path().apply { moveTo(-58f, -48f); lineTo(-12f, -47f); lineTo(0f, -23f); lineTo(-40f, -24f); lineTo(-55f, -37f); close() }
    drawPath(rear, body)
    drawLine(Color(0xFF1F2937), Offset(-4f, -21f), Offset(27f, -21f), strokeWidth = 6.5f, cap = StrokeCap.Round)
    val front = Path().apply { moveTo(22f, -22f); lineTo(29f, -62f); lineTo(49f, -61f); lineTo(43f, -34f); lineTo(30f, -22f); close() }
    drawPath(front, body)
    drawRoundRect(body, Offset(24f, -72f), Size(20f, 12f), CornerRadius(6f, 6f))
    drawLine(accent, Offset(-48f, -40f), Offset(-16f, -40f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF111827), Offset(-46f, -54f), Size(44f, 9f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawMioJBody(body: Brush, accent: Color) {
    // Slightly sharper modern Yamaha Mio J
    val rear = Path().apply { moveTo(-62f, -51f); lineTo(-9f, -48f); lineTo(2f, -23f); lineTo(-42f, -24f); lineTo(-57f, -39f); close() }
    drawPath(rear, body)
    drawLine(Color(0xFF1E293B), Offset(-3f, -21f), Offset(28f, -21f), strokeWidth = 6.5f, cap = StrokeCap.Round)
    val front = Path().apply { moveTo(22f, -21f); lineTo(30f, -65f); lineTo(55f, -59f); lineTo(46f, -33f); lineTo(30f, -21f); close() }
    drawPath(front, body)
    drawLine(accent, Offset(-53f, -44f), Offset(-12f, -41f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(accent, Offset(32f, -56f), Offset(50f, -51f), strokeWidth = 2.2f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF111827), Offset(-49f, -55f), Size(46f, 9f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawVegaRBody(body: Brush, accent: Color) {
    // Slim lightweight everyday bebek Yamaha Vega R
    val rear = Path().apply { moveTo(-64f, -52f); lineTo(-8f, -48f); lineTo(0f, -31f); lineTo(-34f, -27f); lineTo(-56f, -40f); close() }
    drawPath(rear, body)
    val shield = Path().apply { moveTo(8f, -31f); lineTo(25f, -60f); lineTo(44f, -58f); lineTo(34f, -27f); lineTo(14f, -24f); close() }
    drawPath(shield, body)
    drawRoundRect(body, Offset(27f, -72f), Size(22f, 12f), CornerRadius(5f, 5f))
    drawLine(accent, Offset(-54f, -44f), Offset(-12f, -41f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF111827), Offset(-52f, -56f), Size(49f, 9f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawJupiterZBody(body: Brush, accent: Color) {
    // Sporty iconic bebek Yamaha Jupiter Z with sharper twin-nose shield
    val rear = Path().apply { moveTo(-67f, -55f); lineTo(-8f, -48f); lineTo(2f, -31f); lineTo(-35f, -26f); lineTo(-58f, -42f); close() }
    drawPath(rear, body)
    val shield = Path().apply { moveTo(6f, -30f); lineTo(22f, -63f); lineTo(55f, -59f); lineTo(42f, -29f); lineTo(16f, -23f); close() }
    drawPath(shield, body)
    drawLine(accent, Offset(-60f, -47f), Offset(-12f, -40f), strokeWidth = 3.4f, cap = StrokeCap.Round)
    drawLine(accent, Offset(18f, -48f), Offset(48f, -52f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-55f, -57f), Size(51f, 9.5f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawF1zrBody(body: Brush, accent: Color) {
    // Classic fierce 2-stroke Yamaha F1ZR bebek sport!
    val rear = Path().apply { moveTo(-68f, -56f); lineTo(-8f, -49f); lineTo(2f, -32f); lineTo(-34f, -28f); lineTo(-58f, -42f); close() }
    drawPath(rear, body)
    val shield = Path().apply { moveTo(6f, -31f); lineTo(24f, -64f); lineTo(54f, -60f); lineTo(41f, -29f); lineTo(14f, -23f); close() }
    drawPath(shield, body)
    // Iconic racing diagonal livery stripes
    drawLine(accent, Offset(-60f, -49f), Offset(-16f, -40f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(-56f, -45f), Offset(-20f, -38f), strokeWidth = 1.8f, cap = StrokeCap.Round)
    drawLine(accent, Offset(20f, -52f), Offset(48f, -56f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-56f, -58f), Size(52f, 10f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawAeroxBody(body: Brush, accent: Color) {
    // Gambot sporty maxi-scooter Yamaha Aerox with muscular boomerang side panel & high sharp tail
    val rear = Path().apply { moveTo(-78f, -61f); lineTo(-6f, -46f); lineTo(12f, -23f); lineTo(-46f, -25f); lineTo(-70f, -44f); close() }
    drawPath(rear, body)
    val spine = Path().apply { moveTo(-8f, -47f); lineTo(26f, -50f); lineTo(32f, -22f); lineTo(-4f, -22f); close() }
    drawPath(spine, body)
    val front = Path().apply { moveTo(20f, -22f); lineTo(28f, -72f); lineTo(69f, -56f); lineTo(56f, -29f); lineTo(34f, -22f); close() }
    drawPath(front, body)
    // Boomerang accent stripe
    drawLine(accent, Offset(-68f, -52f), Offset(-10f, -41f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(Color(0xFF38BDF8), Offset(44f, -62f), Offset(67f, -53f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-64f, -62f); lineTo(-12f, -50f); lineTo(-14f, -43f); lineTo(-60f, -52f); close() }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawNmaxBody(body: Brush, accent: Color) {
    // Big bongsor touring Yamaha NMAX with tall smoked windshield & wide sofa seat
    val rear = Path().apply { moveTo(-80f, -56f); lineTo(-6f, -47f); lineTo(14f, -22f); lineTo(-48f, -23f); lineTo(-72f, -39f); close() }
    drawPath(rear, body)
    val spine = Path().apply { moveTo(-8f, -47f); lineTo(28f, -50f); lineTo(34f, -21f); lineTo(-2f, -21f); close() }
    drawPath(spine, body)
    val front = Path().apply { moveTo(22f, -21f); lineTo(30f, -74f); lineTo(64f, -68f); lineTo(72f, -54f); lineTo(56f, -27f); lineTo(36f, -21f); close() }
    drawPath(front, body)
    val shield = Path().apply { moveTo(40f, -70f); lineTo(53f, -97f); lineTo(63f, -94f); lineTo(60f, -67f); close() }
    drawPath(shield, Color(0xFF1E293B).copy(alpha = 0.58f))
    drawPath(shield, Color(0xFF94A3B8).copy(alpha = 0.7f), style = Stroke(width = 1.6f))
    drawLine(Color(0xFFE0F2FE), Offset(46f, -64f), Offset(69f, -55f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-70f, -44f), Offset(-14f, -37f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-65f, -59f); lineTo(-30f, -58f); lineTo(-20f, -49f); lineTo(-2f, -49f); lineTo(-4f, -41f); lineTo(-62f, -48f); close() }
    drawPath(seat, Color(0xFF111827))
}

private fun DrawScope.drawRxKingBody(body: Brush, accent: Color) {
    // Legendary naked sport Yamaha RX King: iconic teardrop fuel tank, round classic headlamp, flat bench seat!
    // Steel cradle frame tube
    drawLine(Color(0xFF334155), Offset(-16f, -46f), Offset(34f, -56f), strokeWidth = 4.5f, cap = StrokeCap.Round)
    // Iconic RX King boxy/teardrop gas tank
    val tank = Path().apply {
        moveTo(-6f, -52f)
        lineTo(12f, -68f)
        lineTo(36f, -66f)
        lineTo(40f, -52f)
        lineTo(12f, -46f)
        close()
    }
    drawPath(tank, body)
    drawLine(accent, Offset(4f, -59f), Offset(34f, -58f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.5f), Offset(10f, -64f), Offset(32f, -63f), strokeWidth = 1.6f)
    // Side battery box cover
    drawRoundRect(body, Offset(-32f, -50f), Size(26f, 16f), CornerRadius(4f, 4f))
    // Classic flat bench seat + chrome tail grab bar
    drawRoundRect(Color(0xFF0F172A), Offset(-68f, -60f), Size(66f, 11f), CornerRadius(4f, 4f))
    drawArc(
        color = Color(0xFFD8E1EC),
        startAngle = 150f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(-78f, -64f),
        size = Size(18f, 14f),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
    )
    // Classic round headlamp bucket + chrome bezel
    drawCircle(Color(0xFF1F2937), radius = 9.5f, center = Offset(52f, -66f))
    drawCircle(Color(0xFFE2E8F0), radius = 9.5f, center = Offset(52f, -66f), style = Stroke(width = 1.8f))
    // Rear chrome fender tip
    drawLine(Color(0xFFD8E1EC), Offset(-68f, -50f), Offset(-78f, -42f), strokeWidth = 4f, cap = StrokeCap.Round)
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
