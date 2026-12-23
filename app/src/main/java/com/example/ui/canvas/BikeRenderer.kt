package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.BikeBodyStyle
import com.example.data.BikeColorOption
import com.example.data.BikeDefinition
import com.example.data.BikeVisualUpgrades
import com.example.data.DecalStyle
import com.example.data.ExhaustBrand
import com.example.data.ExhaustModelOverride
import com.example.data.RimOverride
import com.example.data.TireWidthStyle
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
    val isGhost: Boolean = false,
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
    BikeBodyStyle.NSR_150 -> BikeGeometry(
        rearAxleX = -58f, frontAxleX = 62f, wheelRadius = 24.5f,
        seatY = -58f, handleX = 38f, handleY = -72f, footX = -14f, footY = -25f,
        exhaustTipX = -85f, exhaustTipY = -44f, headlightX = 68f, headlightY = -62f,
        taillightX = -78f, taillightY = -62f,
    )
    // ── 6 Low-Stretched Sleep Engine (Rangka Rebah) Drag Silhouettes ──
    BikeBodyStyle.SLEEP_MIO_200 -> BikeGeometry(
        rearAxleX = -68f, frontAxleX = 66f, wheelRadius = 22f,
        seatY = -36f, handleX = 42f, handleY = -55f, footX = -14f, footY = -16f,
        exhaustTipX = -96f, exhaustTipY = -20f, headlightX = 56f, headlightY = -48f,
        taillightX = -74f, taillightY = -38f,
    )
    BikeBodyStyle.SLEEP_BEAT_200 -> BikeGeometry(
        rearAxleX = -69f, frontAxleX = 67f, wheelRadius = 22f,
        seatY = -36f, handleX = 43f, handleY = -55f, footX = -14f, footY = -16f,
        exhaustTipX = -97f, exhaustTipY = -21f, headlightX = 58f, headlightY = -47f,
        taillightX = -75f, taillightY = -39f,
    )
    BikeBodyStyle.SLEEP_JUPITER_200 -> BikeGeometry(
        rearAxleX = -70f, frontAxleX = 68f, wheelRadius = 22.5f,
        seatY = -37f, handleX = 43f, handleY = -54f, footX = -18f, footY = -16f,
        exhaustTipX = -98f, exhaustTipY = -21f, headlightX = 59f, headlightY = -47f,
        taillightX = -77f, taillightY = -39f,
    )
    BikeBodyStyle.SLEEP_MIO_250 -> BikeGeometry(
        rearAxleX = -72f, frontAxleX = 70f, wheelRadius = 23f,
        seatY = -35f, handleX = 44f, handleY = -53f, footX = -18f, footY = -15f,
        exhaustTipX = -102f, exhaustTipY = -20f, headlightX = 61f, headlightY = -46f,
        taillightX = -79f, taillightY = -37f,
    )
    BikeBodyStyle.SLEEP_SATRIA_250 -> BikeGeometry(
        rearAxleX = -73f, frontAxleX = 71f, wheelRadius = 23f,
        seatY = -36f, handleX = 46f, handleY = -52f, footX = -20f, footY = -15f,
        exhaustTipX = -103f, exhaustTipY = -21f, headlightX = 63f, headlightY = -46f,
        taillightX = -80f, taillightY = -38f,
    )
    BikeBodyStyle.SLEEP_FFA_300 -> BikeGeometry(
        rearAxleX = -76f, frontAxleX = 74f, wheelRadius = 23.5f,
        seatY = -34f, handleX = 48f, handleY = -50f, footX = -22f, footY = -15f,
        exhaustTipX = -108f, exhaustTipY = -19f, headlightX = 66f, headlightY = -44f,
        taillightX = -84f, taillightY = -36f,
    )
    BikeBodyStyle.BIG_SPORT -> BikeGeometry(
        rearAxleX = -62f, frontAxleX = 64f, wheelRadius = 26f,
        seatY = -60f, handleX = 39f, handleY = -74f, footX = -14f, footY = -27f,
        exhaustTipX = -88f, exhaustTipY = -40f, headlightX = 72f, headlightY = -64f,
        taillightX = -80f, taillightY = -68f,
    )
    BikeBodyStyle.BIG_NAKED -> BikeGeometry(
        rearAxleX = -60f, frontAxleX = 62f, wheelRadius = 26f,
        seatY = -61f, handleX = 34f, handleY = -82f, footX = -12f, footY = -27f,
        exhaustTipX = -84f, exhaustTipY = -34f, headlightX = 64f, headlightY = -68f,
        taillightX = -78f, taillightY = -66f,
    )
    BikeBodyStyle.BIG_SUPERBIKE -> BikeGeometry(
        rearAxleX = -64f, frontAxleX = 67f, wheelRadius = 26.5f,
        seatY = -61f, handleX = 43f, handleY = -71f, footX = -18f, footY = -29f,
        exhaustTipX = -92f, exhaustTipY = -43f, headlightX = 76f, headlightY = -61f,
        taillightX = -84f, taillightY = -70f,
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
    val baseG = geometryFor(bike.bodyStyle)
    val vis = pose.visualUpgrades
    val custom = vis.custom
    val fm = vis.frameMod
    val g = if (fm.isModified) {
        baseG.copy(
            rearAxleX = baseG.rearAxleX - fm.swingArmStretch * 18f,
            frontAxleX = baseG.frontAxleX + (fm.forkAngleDeg.coerceAtLeast(0f) * 0.55f),
            seatY = baseG.seatY + fm.seatOffsetY + fm.frameCut * 7f,
            handleY = baseG.handleY + fm.handleOffsetY + fm.frameCut * 5f,
            exhaustTipX = baseG.exhaustTipX - fm.swingArmStretch * 8f,
        )
    } else baseG
    val alphaMod = if (pose.isGhost) 0.42f else 1f
    val restFade = if (vis.restorationStage < 5 && !pose.isGhost) {
        (5 - vis.restorationStage) * 0.11f
    } else 0f
    val basePrimary = when {
        pose.isGhost -> Color(0xFF00E5FF)
        custom.customPaintHex != null -> Color(custom.customPaintHex)
        else -> colorOption.primaryColor
    }.let { c ->
        if (restFade > 0f) Color(
            red = c.red * (1f - restFade) + 0.42f * restFade,
            green = c.green * (1f - restFade) + 0.25f * restFade,
            blue = c.blue * (1f - restFade) + 0.14f * restFade,
            alpha = c.alpha,
        ) else c
    }
    val baseAccent = if (pose.isGhost) Color(0xFFE0F2FE) else colorOption.accentColor
    val primary = basePrimary.copy(alpha = basePrimary.alpha * alphaMod)
    val accent = baseAccent.copy(alpha = baseAccent.alpha * alphaMod)
    val primaryLight = lightenColor(basePrimary, 0.30f).copy(alpha = alphaMod)
    val primaryDark = darkenColor(basePrimary, 0.36f).copy(alpha = alphaMod)
    val bodyBrush = Brush.verticalGradient(listOf(primaryLight, primary, primaryDark))
    val effectiveWheelStyle = when (custom.rimOverride) {
        RimOverride.DEFAULT -> bike.wheelStyle
        RimOverride.SPOKE -> WheelStyle.SPOKE
        RimOverride.RACING -> WheelStyle.CAST_SPORT
    }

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

        // Front & Rear Wheels (Sleep Engine uses wide rear drag slick + skinny front; Ban Cacing makes tires skinny!)
        val cacingThick = if (custom.tireWidthStyle == TireWidthStyle.CACING) 3.4f else null
        if (bike.isSleepEngine) {
            drawWheel(g.rearAxleX, -g.wheelRadius, g.wheelRadius, WheelStyle.CAST_SPORT, pose.wheelAngleRad, isFront = false, vis = vis, isGhost = pose.isGhost, customTireThick = if (custom.tireWidthStyle == TireWidthStyle.CACING) 6.5f else 9.8f)
            drawWheel(g.frontAxleX, -16.5f, 16.5f, WheelStyle.SPOKE, pose.wheelAngleRad * 1.32f, isFront = true, vis = vis, isGhost = pose.isGhost, customTireThick = 3.2f)
        } else {
            drawWheel(g.rearAxleX, -g.wheelRadius, g.wheelRadius, effectiveWheelStyle, pose.wheelAngleRad, isFront = false, vis = vis, isGhost = pose.isGhost, customTireThick = cacingThick)
            drawWheel(g.frontAxleX, -g.wheelRadius, g.wheelRadius, effectiveWheelStyle, pose.wheelAngleRad, isFront = true, vis = vis, isGhost = pose.isGhost, customTireThick = cacingThick)
        }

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

        // Rider behind bars/shield (with custom jockey helmet/shirt colors if hired!)
        if (pose.showRider) {
            if (vis.showPillionPassenger && !pose.isGhost) {
                val pHelmet = Color(vis.riderHelmetHex ?: 0xFF22C55E)
                val pShirt = Color(vis.riderShirtHex ?: 0xFF15803D)
                // Simple tucked pillion passenger sitting behind player
                drawLine(Color(0xFF1E293B), Offset(g.rearAxleX + 12f, g.seatY + 2f), Offset(g.rearAxleX + 24f, g.footY), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(pShirt, Offset(g.rearAxleX + 8f, g.seatY - 2f), Offset(g.rearAxleX + 22f, g.seatY - 26f), strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(pShirt, Offset(g.rearAxleX + 18f, g.seatY - 22f), Offset(g.rearAxleX + 34f, g.seatY - 18f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawCircle(pHelmet, radius = 9.5f, center = Offset(g.rearAxleX + 20f, g.seatY - 37f))
                drawRoundRect(Color(0xFF0F172A), Offset(g.rearAxleX + 22f, g.seatY - 40f), Size(7f, 4f), CornerRadius(2f, 2f))
            }
            drawRider(bike, g, colorOption, pose.riderLean, vis.riderHelmetHex, vis.riderShirtHex)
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
            BikeBodyStyle.NSR_150 -> drawNsr150Body(bodyBrush, accent)
            BikeBodyStyle.SLEEP_MIO_200,
            BikeBodyStyle.SLEEP_BEAT_200,
            BikeBodyStyle.SLEEP_JUPITER_200,
            BikeBodyStyle.SLEEP_MIO_250,
            BikeBodyStyle.SLEEP_SATRIA_250,
            BikeBodyStyle.SLEEP_FFA_300,
            -> drawSleepEngineBody(g, bike.bodyStyle, bodyBrush, accent, primary)
            BikeBodyStyle.BIG_SPORT,
            BikeBodyStyle.BIG_NAKED,
            BikeBodyStyle.BIG_SUPERBIKE,
            -> drawBigBikeBody(g, bike.bodyStyle, bodyBrush, accent, primary)
        }

        // Custom seat color overlay
        if (custom.seatColor.key != "black" || pose.isGhost) {
            val seatTint = if (pose.isGhost) Color(0xFF00E5FF).copy(alpha = 0.5f) else custom.seatColor.color
            drawRoundRect(
                color = seatTint,
                topLeft = Offset(g.rearAxleX - 4f, g.seatY - (if (bike.isSleepEngine) 4f else 8f)),
                size = Size(if (bike.isSleepEngine) 56f else 50f, if (bike.isSleepEngine) 6f else 10f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }

        // Custom Body Decal / Striping overlay (no team text sticker stamped on bike body!)
        drawCustomDecal(g, custom.decal, accent)

        // Frame crack warning line if extreme frame cracked during crash
        if (fm.isCracked && !pose.isGhost) {
            drawLine(Color(0xFFFF1744), Offset(-14f, g.seatY + 12f), Offset(-4f, g.seatY + 26f), strokeWidth = 2.6f, cap = StrokeCap.Round)
            drawLine(Color(0xFFFF1744), Offset(-4f, g.seatY + 26f), Offset(-10f, g.seatY + 34f), strokeWidth = 2.0f, cap = StrokeCap.Round)
        }

        // Rust speckles for unfinished restoration junker bikes
        if (vis.restorationStage < 5 && !pose.isGhost) {
            val rustCount = (5 - vis.restorationStage) * 4
            for (ri in 0 until rustCount) {
                val rx = -38f + ((ri * 19) % 78)
                val ry = g.seatY + 8f + ((ri * 11) % 24)
                drawCircle(Color(0xAA78350F), radius = 3.2f + (ri % 3), center = Offset(rx, ry))
            }
        }

        // Sponsor decal badge ONLY when a sponsor contract is active!
        if (vis.sponsorStickerText.isNotBlank() && !pose.isGhost) {
            drawRoundRect(
                color = Color(0xCC0F172A),
                topLeft = Offset(-24f, g.seatY + 10f),
                size = Size(44f, 10f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawContext.canvas.nativeCanvas.drawText(
                vis.sponsorStickerText.take(10),
                -2f,
                g.seatY + 17.5f,
                Paint().apply {
                    color = android.graphics.Color.parseColor("#FBBF24")
                    textSize = 6.2f
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    typeface = Typeface.DEFAULT_BOLD
                },
            )
        }

        // Front fender (minimal/absent on stripped Sleep Engine dragsters)
        if (!bike.isSleepEngine) {
            drawArc(
                color = primary,
                startAngle = 215f,
                sweepAngle = 82f,
                useCenter = false,
                topLeft = Offset(g.frontAxleX - g.wheelRadius - 5f, -g.wheelRadius * 2f - 5f),
                size = Size((g.wheelRadius + 5f) * 2f, (g.wheelRadius + 5f) * 2f),
                style = Stroke(width = 5.5f, cap = StrokeCap.Round),
            )
        }

        // Handlebar & optional Mirrors (toggleable in Kustom Bodi!)
        drawLine(
            color = if (pose.isGhost) Color(0x8800E5FF) else Color(0xFF1F2937),
            start = Offset(g.handleX - 4f, g.handleY),
            end = Offset(g.handleX + 6f, g.handleY - 2f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
        if (custom.showMirrors && !pose.isGhost) {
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
        }

        // Upgraded / Custom Branded Exhaust Pipe
        drawUpgradedExhaust(g, bike.isTwoStroke, vis.exhaustLevel, custom.exhaustOverride, custom.exhaustBrand)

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

private fun DrawScope.drawUpgradedExhaust(
    g: BikeGeometry,
    isTwoStroke: Boolean,
    level: Int,
    override: ExhaustModelOverride = ExhaustModelOverride.DEFAULT,
    brand: ExhaustBrand = ExhaustBrand.STANDAR,
) {
    val effectiveLevel = when {
        brand.isRare -> 5
        brand != ExhaustBrand.STANDAR -> maxOf(level, 4)
        override == ExhaustModelOverride.RACING -> maxOf(level, 4)
        else -> level
    }
    val useKolong = override == ExhaustModelOverride.KOLONG || (override == ExhaustModelOverride.DEFAULT && isTwoStroke)
    val useDual = override == ExhaustModelOverride.DUAL

    val tipX = g.exhaustTipX - (if (effectiveLevel >= 4) 5f else 0f)
    val tipY = g.exhaustTipY - (if (effectiveLevel >= 3) 2f else 0f)
    val tipAccent = Color(brand.tipTintHex)

    val brush = when {
        brand.isRare || effectiveLevel >= 5 -> Brush.horizontalGradient(
            listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFD4AF37), Color(0xFF94A3B8)),
            startX = tipX,
            endX = g.footX + 6f,
        )
        effectiveLevel == 4 -> Brush.horizontalGradient(
            listOf(Color(0xFF1E293B), tipAccent, Color(0xFFCBD5E1), Color(0xFF475569)),
            startX = tipX,
            endX = g.footX + 6f,
        )
        effectiveLevel == 3 -> Brush.horizontalGradient(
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

    if (useKolong) {
        // Authentic fat curved 2-stroke expansion chamber ("perut gembung" + slim silencer stinger!)
        val chamber = Path().apply {
            moveTo(g.footX + 12f, -19f)
            quadraticTo(g.footX + 10f, -6f, -18f, -10f)
            quadraticTo(g.rearAxleX + 16f, -12f, g.rearAxleX + 14f, tipY + 12f)
            lineTo(g.rearAxleX + 6f, tipY + 6f)
            quadraticTo(-8f, -25f, g.footX + 6f, -22f)
            close()
        }
        drawPath(chamber, brush)
        drawPath(chamber, Color(0x55FFFFFF), style = Stroke(width = 1.0f))
        // Silencer canister
        drawLine(
            color = tipAccent,
            start = Offset(g.rearAxleX + 8f, tipY + 7f),
            end = Offset(tipX, tipY + 1f),
            strokeWidth = 7.4f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0xFF0F172A),
            start = Offset(tipX + 2f, tipY + 2f),
            end = Offset(tipX - 3f, tipY),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round,
        )
    } else {
        drawLine(
            color = if (effectiveLevel >= 5) Color(0xFF60A5FA) else if (effectiveLevel >= 3) Color(0xFF94A3B8) else Color(0xFF334155),
            start = Offset(g.footX + 6f, -15f),
            end = Offset(g.rearAxleX + 12f, tipY + 7f),
            strokeWidth = if (effectiveLevel >= 4) 4.2f else 3.6f,
            cap = StrokeCap.Round,
        )
        val mufflerPath = Path().apply {
            moveTo(g.rearAxleX + 14f, tipY + 3f)
            lineTo(tipX, tipY - 2f)
            lineTo(tipX + 2f, tipY + 6.5f)
            lineTo(g.rearAxleX + 14f, tipY + 11f)
            close()
        }
        drawPath(mufflerPath, brush)
        if (brand != ExhaustBrand.STANDAR) {
            drawLine(tipAccent, Offset(tipX + 1f, tipY - 1f), Offset(tipX + 3f, tipY + 6f), strokeWidth = 3.0f, cap = StrokeCap.Round)
        }
        if (useDual) {
            val upper = Path().apply {
                moveTo(g.rearAxleX + 14f, tipY - 5f)
                lineTo(tipX + 2f, tipY - 10f)
                lineTo(tipX + 4f, tipY - 2.5f)
                lineTo(g.rearAxleX + 14f, tipY + 2f)
                close()
            }
            drawPath(upper, brush)
            drawCircle(color = tipAccent, radius = 2.8f, center = Offset(tipX + 2f, tipY - 6.5f))
        }
    }

    drawCircle(
        color = if (brand.isRare || effectiveLevel >= 5) Color(0xFF00E5FF) else if (effectiveLevel >= 3) Color(0xFFFDE047) else Color(0xFFE2E8F0),
        radius = if (effectiveLevel >= 4) 3.4f else 2.8f,
        center = Offset(tipX, tipY + 2.5f),
    )
}

private fun DrawScope.drawCustomDecal(g: BikeGeometry, decal: DecalStyle, accent: Color) {
    when (decal) {
        DecalStyle.NONE -> Unit
        DecalStyle.RACING -> {
            drawLine(
                color = accent,
                start = Offset(g.rearAxleX - 4f, g.seatY + 8f),
                end = Offset(g.handleX + 12f, g.seatY + 2f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round,
            )
        }
        DecalStyle.FLAME -> {
            val flame = Path().apply {
                moveTo(g.frontAxleX - 18f, g.seatY - 4f)
                lineTo(g.frontAxleX - 38f, g.seatY + 8f)
                lineTo(g.frontAxleX - 28f, g.seatY + 12f)
                lineTo(g.frontAxleX - 48f, g.seatY + 18f)
                lineTo(g.frontAxleX - 24f, g.seatY + 18f)
                close()
            }
            drawPath(flame, color = Color(0xFFFF6D00).copy(alpha = 0.85f))
            drawPath(flame, color = Color(0xFFFFD54F).copy(alpha = 0.7f), style = Stroke(width = 1.2f))
        }
        DecalStyle.TRIBAL -> {
            drawLine(Color.White.copy(alpha = 0.82f), Offset(g.rearAxleX + 4f, g.seatY + 14f), Offset(g.rearAxleX + 26f, g.seatY + 3f), strokeWidth = 2.6f, cap = StrokeCap.Round)
            drawLine(accent, Offset(g.rearAxleX + 10f, g.seatY + 18f), Offset(g.rearAxleX + 34f, g.seatY + 6f), strokeWidth = 2.0f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.72f), Offset(g.rearAxleX + 20f, g.seatY + 20f), Offset(g.rearAxleX + 42f, g.seatY + 9f), strokeWidth = 1.6f, cap = StrokeCap.Round)
        }
        DecalStyle.NUMBER -> {
            drawOval(
                color = Color.White,
                topLeft = Offset(g.rearAxleX + 2f, g.seatY + 4f),
                size = Size(20f, 14f),
            )
            drawOval(
                color = Color(0xFF0F172A),
                topLeft = Offset(g.rearAxleX + 2f, g.seatY + 4f),
                size = Size(20f, 14f),
                style = Stroke(width = 1.6f),
            )
            drawLine(Color(0xFF0F172A), Offset(g.rearAxleX + 12f, g.seatY + 7f), Offset(g.rearAxleX + 12f, g.seatY + 15f), strokeWidth = 2.2f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawWheel(
    cx: Float,
    cy: Float,
    radius: Float,
    style: WheelStyle,
    angleRad: Float,
    isFront: Boolean,
    vis: BikeVisualUpgrades,
    isGhost: Boolean = false,
    customTireThick: Float? = null,
) {
    val gAlpha = if (isGhost) 0.45f else 1f
    val tireThick = customTireThick ?: (5.8f + (vis.tireLevel - 1) * 0.9f)
    val rimRadius = radius - tireThick * 0.48f

    drawCircle(
        color = (if (isGhost) Color(0xFF00E5FF) else Color(0xFF14171F)).copy(alpha = gAlpha),
        radius = radius - tireThick * 0.36f,
        center = Offset(cx, cy),
        style = Stroke(width = tireThick),
    )

    val customRimHex = vis.custom.customRimColorHex
    val rimColor = when {
        isGhost -> Color(0xFF00E5FF).copy(alpha = 0.6f)
        customRimHex != null -> Color(customRimHex)
        else -> when (vis.rimLevel) {
            1 -> if (style == WheelStyle.SPOKE) Color(0xFFD8E1EC) else Color(0xFF64748B)
            2 -> Color(0xFF94A3B8)
            3 -> Color(0xFFF59E0B)
            4 -> Color(0xFFEF4444)
            else -> Color(0xFF38BDF8)
        }
    }

    val spokeColor = when {
        isGhost -> Color(0xFF00E5FF).copy(alpha = 0.5f)
        customRimHex != null -> darkenColor(Color(customRimHex), 0.16f)
        else -> when (vis.rimLevel) {
            1 -> if (style == WheelStyle.SPOKE) Color(0xFFCBD5E1) else Color(0xFF334155)
            2 -> Color(0xFF475569)
            3 -> Color(0xFFD97706)
            4 -> Color(0xFFB91C1C)
            else -> Color(0xFF0284C7)
        }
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
    helmetHex: Long? = null,
    shirtHex: Long? = null,
) {
    val hipX = g.rearAxleX + if (bike.bodyStyle == BikeBodyStyle.PCX || bike.bodyStyle == BikeBodyStyle.NMAX) 34f else 28f
    val hipY = g.seatY - 2f
    val shoulderX = hipX + 18f + lean * 18f
    val shoulderY = hipY - 34f + lean * 10f
    val headX = shoulderX + 12f + lean * 6f
    val headY = shoulderY - 12f

    val jacketColor = shirtHex?.let { Color(it) } ?: Color(0xFF1F2937)
    val helmetColor = helmetHex?.let { Color(it) } ?: colorOption.primaryColor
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

    drawCircle(color = helmetColor, radius = 12.5f, center = Offset(headX, headY))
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

// ── Redesigned High-Clarity Silhouettes (Matic, Bebek, Ayago, 2-Stroke Classic, Sport Fairing!) ──
private fun DrawScope.drawBeatKarbuBody(body: Brush, accent: Color) {
    // Rounded compact Honda Beat Karbu with clean step-through deck & long flat seat
    val rear = Path().apply {
        moveTo(-60f, -49f)
        quadraticTo(-34f, -52f, -6f, -45f)
        quadraticTo(0f, -34f, -2f, -22f)
        lineTo(-42f, -23f)
        quadraticTo(-54f, -30f, -60f, -49f)
        close()
    }
    drawPath(rear, body)
    drawPath(rear, Color(0x44000000), style = Stroke(width = 1.1f))
    // Flat step-through deck
    drawRoundRect(Color(0xFF1E293B), Offset(-4f, -25f), Size(32f, 7f), CornerRadius(3f, 3f))
    // Rounded front leg shield / apron
    val front = Path().apply {
        moveTo(22f, -22f)
        quadraticTo(24f, -48f, 29f, -66f)
        quadraticTo(45f, -68f, 52f, -58f)
        quadraticTo(50f, -39f, 31f, -22f)
        close()
    }
    drawPath(front, body)
    drawPath(front, Color(0x44000000), style = Stroke(width = 1.1f))
    drawLine(accent, Offset(-50f, -40f), Offset(-14f, -39f), strokeWidth = 3.0f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-52f, -56f), Size(48f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawSupraKphBody(body: Brush, accent: Color) {
    // Iconic Indonesian bebek Supra X 125 with clear side leg shield wings & rear body
    val rear = Path().apply {
        moveTo(-66f, -53f)
        quadraticTo(-36f, -54f, -8f, -47f)
        lineTo(-2f, -32f)
        lineTo(-34f, -26f)
        quadraticTo(-54f, -36f, -66f, -53f)
        close()
    }
    drawPath(rear, body)
    drawPath(rear, Color(0x44000000), style = Stroke(width = 1.1f))
    // Bebek leg-shield wing fairing
    val shield = Path().apply {
        moveTo(8f, -32f)
        quadraticTo(14f, -56f, 28f, -63f)
        lineTo(47f, -59f)
        quadraticTo(42f, -40f, 32f, -26f)
        lineTo(14f, -24f)
        close()
    }
    drawPath(shield, body)
    drawPath(shield, Color(0x44000000), style = Stroke(width = 1.1f))
    drawRoundRect(Color(0xFF1F2937), Offset(28f, -73f), Size(23f, 12f), CornerRadius(5f, 5f))
    drawLine(accent, Offset(-58f, -45f), Offset(-14f, -40f), strokeWidth = 3.0f, cap = StrokeCap.Round)
    drawLine(accent, Offset(16f, -48f), Offset(38f, -45f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-56f, -59f), Size(54f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawSatriaFuBody(body: Brush, accent: Color) {
    // Sleek Ayago Suzuki Satria FU with exposed twin-spar frame, slim tail & aggressive nose
    drawLine(Color(0xFFCBD5E1), Offset(-16f, -44f), Offset(28f, -52f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(Color(0xFF94A3B8), Offset(-12f, -36f), Offset(24f, -28f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val tail = Path().apply {
        moveTo(-69f, -59f)
        quadraticTo(-38f, -55f, -8f, -46f)
        lineTo(-4f, -38f)
        lineTo(-32f, -36f)
        quadraticTo(-54f, -45f, -69f, -59f)
        close()
    }
    drawPath(tail, body)
    drawPath(tail, Color(0x44000000), style = Stroke(width = 1.0f))
    // Sculpted small belly pan under DOHC engine
    val belly = Path().apply {
        moveTo(-2f, -19f); lineTo(24f, -19f); lineTo(32f, -29f); lineTo(4f, -29f); close()
    }
    drawPath(belly, body)
    // Sharp hyper-underbone headlamp cowl
    val nose = Path().apply {
        moveTo(28f, -67f)
        quadraticTo(46f, -68f, 60f, -58f)
        lineTo(48f, -49f)
        lineTo(30f, -54f)
        close()
    }
    drawPath(nose, body)
    drawLine(accent, Offset(-58f, -51f), Offset(-16f, -43f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    // Stepped sport seat
    val seat = Path().apply {
        moveTo(-58f, -61f); lineTo(-12f, -51f); lineTo(-14f, -45f); lineTo(-54f, -53f); close()
    }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawBeatDeluxeBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-63f, -53f)
        quadraticTo(-34f, -54f, -6f, -46f)
        lineTo(2f, -23f)
        lineTo(-42f, -24f)
        quadraticTo(-55f, -33f, -63f, -53f)
        close()
    }
    drawPath(rear, body)
    drawRoundRect(Color(0xFF1E293B), Offset(-3f, -24f), Size(32f, 7f), CornerRadius(3f, 3f))
    val front = Path().apply {
        moveTo(22f, -21f)
        quadraticTo(24f, -48f, 30f, -68f)
        quadraticTo(48f, -67f, 58f, -56f)
        quadraticTo(50f, -36f, 31f, -21f)
        close()
    }
    drawPath(front, body)
    drawLine(accent, Offset(-54f, -44f), Offset(-10f, -40f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.45f), Offset(32f, -63f), Offset(54f, -56f), strokeWidth = 1.8f)
    drawRoundRect(Color(0xFF0F172A), Offset(-52f, -57f), Size(49f, 9.5f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawMxKingBody(body: Brush, accent: Color) {
    // Sporty MX King: sharp tail, fuel tank hump feel, aggressive side fairing wings!
    drawLine(Color(0xFF475569), Offset(-18f, -42f), Offset(26f, -48f), strokeWidth = 4.6f)
    val rear = Path().apply {
        moveTo(-74f, -61f)
        quadraticTo(-42f, -57f, -8f, -48f)
        lineTo(-4f, -36f)
        lineTo(-34f, -33f)
        quadraticTo(-58f, -45f, -74f, -61f)
        close()
    }
    drawPath(rear, body)
    // Flowing sport side fairing & nose cowl
    val fairing = Path().apply {
        moveTo(-2f, -23f)
        quadraticTo(6f, -46f, 22f, -56f)
        quadraticTo(42f, -66f, 64f, -57f)
        quadraticTo(58f, -37f, 32f, -22f)
        close()
    }
    drawPath(fairing, body)
    drawPath(fairing, Color(0x44000000), style = Stroke(width = 1.1f))
    // Side intake vent
    val vent = Path().apply { moveTo(18f, -41f); lineTo(38f, -46f); lineTo(32f, -35f); lineTo(16f, -34f); close() }
    drawPath(vent, Color(0xFF0F172A))
    drawLine(accent, Offset(-64f, -52f), Offset(-16f, -44f), strokeWidth = 3.4f, cap = StrokeCap.Round)
    drawLine(accent, Offset(18f, -50f), Offset(52f, -55f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val seat = Path().apply {
        moveTo(-60f, -62f); lineTo(-10f, -52f); lineTo(-12f, -45f); lineTo(-56f, -54f); close()
    }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawVarioOldBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-69f, -56f)
        quadraticTo(-38f, -54f, -8f, -46f)
        lineTo(3f, -23f)
        lineTo(-42f, -25f)
        quadraticTo(-58f, -38f, -69f, -56f)
        close()
    }
    drawPath(rear, body)
    drawRoundRect(Color(0xFF1F2937), Offset(-2f, -25f), Size(32f, 7.5f), CornerRadius(3f, 3f))
    val front = Path().apply {
        moveTo(22f, -22f)
        quadraticTo(23f, -50f, 29f, -68f)
        quadraticTo(49f, -66f, 62f, -55f)
        quadraticTo(53f, -34f, 31f, -22f)
        close()
    }
    drawPath(front, body)
    drawLine(Color(0xFFE0F2FE), Offset(40f, -59f), Offset(59f, -54f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-58f, -46f), Offset(-14f, -40f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-56f, -59f), Size(51f, 10f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawVarioGen2Body(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-71f, -58f)
        quadraticTo(-38f, -56f, -6f, -47f)
        lineTo(5f, -23f)
        lineTo(-44f, -24f)
        quadraticTo(-60f, -38f, -71f, -58f)
        close()
    }
    drawPath(rear, body)
    drawRoundRect(Color(0xFF1F2937), Offset(-2f, -25f), Size(34f, 8f), CornerRadius(3f, 3f))
    val front = Path().apply {
        moveTo(21f, -22f)
        quadraticTo(22f, -52f, 28f, -70f)
        quadraticTo(50f, -66f, 64f, -54f)
        quadraticTo(56f, -32f, 30f, -22f)
        close()
    }
    drawPath(front, body)
    drawLine(Color(0xFF38BDF8), Offset(38f, -61f), Offset(62f, -53f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-60f, -47f), Offset(-12f, -40f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-58f, -60f), Size(54f, 10.5f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawPcxBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-82f, -54f)
        quadraticTo(-42f, -50f, -6f, -45f)
        lineTo(14f, -22f)
        lineTo(-50f, -22f)
        quadraticTo(-70f, -34f, -82f, -54f)
        close()
    }
    drawPath(rear, body)
    // Maxi-scooter central spine tunnel
    val spine = Path().apply { moveTo(-8f, -46f); quadraticTo(12f, -51f, 30f, -48f); lineTo(34f, -21f); lineTo(-2f, -21f); close() }
    drawPath(spine, body)
    val front = Path().apply {
        moveTo(22f, -21f)
        quadraticTo(24f, -56f, 32f, -72f)
        quadraticTo(58f, -71f, 74f, -52f)
        quadraticTo(62f, -30f, 36f, -21f)
        close()
    }
    drawPath(front, body)
    val shield = Path().apply { moveTo(42f, -68f); quadraticTo(52f, -86f, 60f, -94f); lineTo(67f, -90f); lineTo(62f, -66f); close() }
    drawPath(shield, Color(0xFF38BDF8).copy(alpha = 0.28f))
    drawPath(shield, Color(0xFF94A3B8).copy(alpha = 0.65f), style = Stroke(width = 1.6f))
    drawLine(Color(0xFFE0F2FE), Offset(48f, -62f), Offset(72f, -52f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-72f, -42f), Offset(-14f, -36f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-66f, -58f); lineTo(-32f, -57f); lineTo(-22f, -49f); lineTo(-2f, -49f); lineTo(-4f, -41f); lineTo(-64f, -47f); close() }
    drawPath(seat, Color(0xFF111827))
}

private fun DrawScope.drawMioKarbuBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-58f, -48f)
        quadraticTo(-34f, -50f, -10f, -45f)
        lineTo(0f, -23f)
        lineTo(-40f, -24f)
        quadraticTo(-52f, -33f, -58f, -48f)
        close()
    }
    drawPath(rear, body)
    drawRoundRect(Color(0xFF1F2937), Offset(-4f, -24f), Size(31f, 6.5f), CornerRadius(3f, 3f))
    val front = Path().apply {
        moveTo(22f, -22f)
        quadraticTo(24f, -46f, 29f, -62f)
        quadraticTo(44f, -64f, 50f, -55f)
        quadraticTo(46f, -36f, 30f, -22f)
        close()
    }
    drawPath(front, body)
    drawRoundRect(body, Offset(24f, -72f), Size(20f, 12f), CornerRadius(6f, 6f))
    drawLine(accent, Offset(-48f, -40f), Offset(-16f, -39f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-48f, -54f), Size(46f, 9f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawMioJBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-62f, -51f)
        quadraticTo(-36f, -51f, -9f, -46f)
        lineTo(2f, -23f)
        lineTo(-42f, -24f)
        quadraticTo(-54f, -35f, -62f, -51f)
        close()
    }
    drawPath(rear, body)
    drawRoundRect(Color(0xFF1E293B), Offset(-3f, -24f), Size(31f, 6.5f), CornerRadius(3f, 3f))
    val front = Path().apply {
        moveTo(22f, -21f)
        quadraticTo(24f, -48f, 30f, -65f)
        quadraticTo(46f, -64f, 55f, -56f)
        quadraticTo(48f, -34f, 30f, -21f)
        close()
    }
    drawPath(front, body)
    drawLine(accent, Offset(-53f, -43f), Offset(-12f, -40f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawLine(accent, Offset(32f, -55f), Offset(50f, -50f), strokeWidth = 2.2f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-50f, -55f), Size(47f, 9.5f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawVegaRBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-64f, -52f)
        quadraticTo(-36f, -51f, -8f, -46f)
        lineTo(0f, -31f)
        lineTo(-34f, -27f)
        quadraticTo(-52f, -37f, -64f, -52f)
        close()
    }
    drawPath(rear, body)
    val shield = Path().apply {
        moveTo(8f, -31f)
        quadraticTo(14f, -54f, 26f, -61f)
        lineTo(45f, -57f)
        quadraticTo(40f, -38f, 32f, -27f)
        lineTo(14f, -24f)
        close()
    }
    drawPath(shield, body)
    drawRoundRect(body, Offset(27f, -72f), Size(22f, 12f), CornerRadius(5f, 5f))
    drawLine(accent, Offset(-54f, -43f), Offset(-12f, -40f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-54f, -56f), Size(51f, 9.5f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawJupiterZBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-67f, -55f)
        quadraticTo(-38f, -52f, -8f, -47f)
        lineTo(2f, -31f)
        lineTo(-35f, -26f)
        quadraticTo(-54f, -38f, -67f, -55f)
        close()
    }
    drawPath(rear, body)
    val shield = Path().apply {
        moveTo(6f, -30f)
        quadraticTo(12f, -54f, 24f, -63f)
        lineTo(56f, -57f)
        quadraticTo(48f, -36f, 38f, -28f)
        lineTo(16f, -23f)
        close()
    }
    drawPath(shield, body)
    drawLine(accent, Offset(-60f, -46f), Offset(-12f, -39f), strokeWidth = 3.4f, cap = StrokeCap.Round)
    drawLine(accent, Offset(18f, -48f), Offset(48f, -51f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-56f, -58f), Size(52f, 9.5f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawF1zrBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-68f, -56f)
        quadraticTo(-38f, -53f, -8f, -47f)
        lineTo(2f, -32f)
        lineTo(-34f, -28f)
        quadraticTo(-54f, -38f, -68f, -56f)
        close()
    }
    drawPath(rear, body)
    val shield = Path().apply {
        moveTo(6f, -31f)
        quadraticTo(14f, -54f, 24f, -64f)
        lineTo(54f, -58f)
        quadraticTo(46f, -38f, 38f, -29f)
        lineTo(14f, -23f)
        close()
    }
    drawPath(shield, body)
    drawLine(accent, Offset(-60f, -48f), Offset(-16f, -39f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(-56f, -44f), Offset(-20f, -37f), strokeWidth = 1.8f, cap = StrokeCap.Round)
    drawLine(accent, Offset(20f, -51f), Offset(48f, -55f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawRoundRect(Color(0xFF0F172A), Offset(-57f, -58f), Size(53f, 10f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawAeroxBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-78f, -61f)
        quadraticTo(-42f, -54f, -6f, -45f)
        lineTo(12f, -23f)
        lineTo(-46f, -25f)
        quadraticTo(-64f, -40f, -78f, -61f)
        close()
    }
    drawPath(rear, body)
    val spine = Path().apply { moveTo(-8f, -47f); quadraticTo(10f, -52f, 27f, -49f); lineTo(32f, -22f); lineTo(-4f, -22f); close() }
    drawPath(spine, body)
    val front = Path().apply {
        moveTo(20f, -22f)
        quadraticTo(22f, -54f, 29f, -72f)
        quadraticTo(52f, -69f, 70f, -54f)
        quadraticTo(60f, -33f, 34f, -22f)
        close()
    }
    drawPath(front, body)
    drawLine(accent, Offset(-68f, -51f), Offset(-10f, -40f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawLine(Color(0xFF38BDF8), Offset(44f, -61f), Offset(67f, -52f), strokeWidth = 2.8f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-64f, -62f); lineTo(-12f, -50f); lineTo(-14f, -43f); lineTo(-60f, -52f); close() }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawNmaxBody(body: Brush, accent: Color) {
    val rear = Path().apply {
        moveTo(-80f, -56f)
        quadraticTo(-42f, -52f, -6f, -46f)
        lineTo(14f, -22f)
        lineTo(-48f, -23f)
        quadraticTo(-68f, -36f, -80f, -56f)
        close()
    }
    drawPath(rear, body)
    val spine = Path().apply { moveTo(-8f, -47f); quadraticTo(12f, -52f, 29f, -49f); lineTo(34f, -21f); lineTo(-2f, -21f); close() }
    drawPath(spine, body)
    val front = Path().apply {
        moveTo(22f, -21f)
        quadraticTo(24f, -56f, 31f, -74f)
        quadraticTo(55f, -73f, 72f, -54f)
        quadraticTo(60f, -30f, 36f, -21f)
        close()
    }
    drawPath(front, body)
    val shield = Path().apply { moveTo(40f, -70f); quadraticTo(50f, -88f, 57f, -97f); lineTo(64f, -93f); lineTo(60f, -67f); close() }
    drawPath(shield, Color(0xFF1E293B).copy(alpha = 0.58f))
    drawPath(shield, Color(0xFF94A3B8).copy(alpha = 0.7f), style = Stroke(width = 1.6f))
    drawLine(Color(0xFFE0F2FE), Offset(46f, -64f), Offset(69f, -54f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(accent, Offset(-70f, -44f), Offset(-14f, -37f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    val seat = Path().apply { moveTo(-65f, -59f); lineTo(-30f, -58f); lineTo(-20f, -49f); lineTo(-2f, -49f); lineTo(-4f, -41f); lineTo(-62f, -48f); close() }
    drawPath(seat, Color(0xFF111827))
}

private fun DrawScope.drawRxKingBody(body: Brush, accent: Color) {
    // Legendary naked 2-stroke Yamaha RX King: curved teardrop tank, chrome round headlight, flat bench seat!
    drawLine(Color(0xFF334155), Offset(-16f, -46f), Offset(34f, -56f), strokeWidth = 4.6f, cap = StrokeCap.Round)
    val tank = Path().apply {
        moveTo(-6f, -52f)
        quadraticTo(2f, -69f, 22f, -69f)
        quadraticTo(38f, -68f, 41f, -53f)
        quadraticTo(20f, -46f, -6f, -52f)
        close()
    }
    drawPath(tank, body)
    drawPath(tank, Color(0x44000000), style = Stroke(width = 1.1f))
    drawLine(accent, Offset(3f, -59f), Offset(35f, -58f), strokeWidth = 3.4f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.55f), Offset(10f, -64f), Offset(32f, -63f), strokeWidth = 1.8f)
    drawRoundRect(body, Offset(-32f, -50f), Size(26f, 16f), CornerRadius(5f, 5f))
    drawRoundRect(Color(0xFF0F172A), Offset(-69f, -60f), Size(67f, 11f), CornerRadius(5f, 5f))
    drawArc(
        color = Color(0xFFD8E1EC),
        startAngle = 150f, sweepAngle = 110f, useCenter = false,
        topLeft = Offset(-78f, -64f), size = Size(18f, 14f),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
    )
    // Chrome twin gauge pods
    drawRoundRect(Color(0xFF334155), Offset(36f, -82f), Size(14f, 8f), CornerRadius(3f, 3f))
    // Classic round headlamp bucket + chrome bezel
    drawCircle(Color(0xFF1F2937), radius = 10f, center = Offset(52f, -66f))
    drawCircle(Color(0xFFE2E8F0), radius = 10f, center = Offset(52f, -66f), style = Stroke(width = 2.0f))
    drawLine(Color(0xFFD8E1EC), Offset(-68f, -50f), Offset(-78f, -42f), strokeWidth = 4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawNsr150Body(body: Brush, accent: Color) {
    // Redesigned iconic Honda NSR 150 SP: smooth sculpted tank, twin-spar frame, Pro-Arm swingarm, full curved GP fairing & sleek tail!
    // Aluminum Pro-Arm swingarm
    drawLine(Color(0xFFCBD5E1), Offset(-58f, -24f), Offset(-10f, -30f), strokeWidth = 6.5f, cap = StrokeCap.Round)
    drawLine(Color(0xFF64748B), Offset(-58f, -24f), Offset(-10f, -30f), strokeWidth = 2.0f)
    // Aluminum twin-spar frame beam
    drawLine(Color(0xFFE2E8F0), Offset(-14f, -46f), Offset(34f, -58f), strokeWidth = 6.2f, cap = StrokeCap.Round)

    // Sleek tapered GP tail section
    val tail = Path().apply {
        moveTo(-79f, -63f)
        quadraticTo(-52f, -60f, -14f, -50f)
        lineTo(-8f, -40f)
        quadraticTo(-34f, -38f, -64f, -50f)
        close()
    }
    drawPath(tail, body)
    drawPath(tail, Color(0x44000000), style = Stroke(width = 1.0f))

    // Sculpted rounded fuel tank hump
    val tank = Path().apply {
        moveTo(-14f, -52f)
        quadraticTo(-2f, -73f, 18f, -72f)
        quadraticTo(34f, -70f, 38f, -56f)
        lineTo(-10f, -48f)
        close()
    }
    drawPath(tank, body)
    drawPath(tank, Color(0x44000000), style = Stroke(width = 1.0f))

    // Curved full aerodynamic fairing + lower belly pan (NO ugly triangle!)
    val fairing = Path().apply {
        moveTo(-6f, -20f)
        quadraticTo(10f, -20f, 36f, -20f)
        quadraticTo(58f, -28f, 67f, -48f)
        quadraticTo(70f, -61f, 56f, -69f)
        quadraticTo(38f, -72f, 26f, -61f)
        quadraticTo(8f, -44f, -6f, -20f)
        close()
    }
    drawPath(fairing, body)
    drawPath(fairing, Color(0x44000000), style = Stroke(width = 1.2f))

    // Dark side radiator cooling vent inside fairing
    val vent = Path().apply {
        moveTo(18f, -46f)
        quadraticTo(30f, -50f, 44f, -46f)
        lineTo(38f, -32f)
        lineTo(14f, -33f)
        close()
    }
    drawPath(vent, Color(0xFF0F172A))
    drawLine(Color(0xFF475569), Offset(18f, -40f), Offset(40f, -40f), strokeWidth = 1.4f)

    // Tinted GP bubble windscreen
    val screen = Path().apply {
        moveTo(36f, -69f)
        quadraticTo(48f, -86f, 59f, -80f)
        quadraticTo(63f, -72f, 58f, -65f)
        close()
    }
    drawPath(screen, Color(0xFF38BDF8).copy(alpha = 0.38f))
    drawPath(screen, Color.White.copy(alpha = 0.65f), style = Stroke(width = 1.5f))

    // Clean GP livery stripes
    drawLine(accent, Offset(-68f, -56f), Offset(-18f, -47f), strokeWidth = 3.8f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(2f, -60f), Offset(28f, -62f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(accent, Offset(10f, -28f), Offset(52f, -34f), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.9f), Offset(24f, -53f), Offset(58f, -59f), strokeWidth = 2.8f, cap = StrokeCap.Round)

    // Single racing seat pad
    val seat = Path().apply {
        moveTo(-54f, -63f); lineTo(-12f, -54f); lineTo(-14f, -48f); lineTo(-50f, -55f); close()
    }
    drawPath(seat, Color(0xFF0F172A))
}

private fun DrawScope.drawSleepEngineBody(
    g: BikeGeometry,
    style: BikeBodyStyle,
    body: Brush,
    accent: Color,
    primary: Color,
) {
    val isFfa = style == BikeBodyStyle.SLEEP_FFA_300
    val is250 = style == BikeBodyStyle.SLEEP_MIO_250 || style == BikeBodyStyle.SLEEP_SATRIA_250 || isFfa
    val frameColor = if (isFfa) Color(0xFFF59E0B) else Color(0xFFE2E8F0)

    // Rear wheelie bar extending far back with small caster wheel
    drawLine(Color(0xFF94A3B8), Offset(g.rearAxleX, -g.wheelRadius), Offset(g.rearAxleX - 38f, -9f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(Color(0xFF64748B), Offset(g.rearAxleX + 10f, g.seatY + 6f), Offset(g.rearAxleX - 36f, -9f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    drawCircle(Color(0xFF0F172A), radius = 4.6f, center = Offset(g.rearAxleX - 38f, -6f))
    drawCircle(accent, radius = 2.0f, center = Offset(g.rearAxleX - 38f, -6f))

    // Low stretched tubular truss frame (rangka rebah)
    drawLine(frameColor, Offset(g.rearAxleX, -g.wheelRadius), Offset(8f, -26f), strokeWidth = 4.6f, cap = StrokeCap.Round)
    drawLine(frameColor, Offset(g.rearAxleX + 10f, g.seatY + 2f), Offset(g.handleX, g.handleY + 12f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(frameColor, Offset(-20f, g.seatY + 4f), Offset(28f, -24f), strokeWidth = 4.0f, cap = StrokeCap.Round)
    drawLine(frameColor, Offset(28f, -24f), Offset(g.handleX + 4f, g.handleY + 12f), strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Exposed laid-down horizontal racing engine block + oversized carb/throttle velocity stack
    drawRoundRect(
        color = Color(0xFF94A3B8),
        topLeft = Offset(-24f, -28f),
        size = Size(if (is250) 48f else 42f, 18f),
        cornerRadius = CornerRadius(4f, 4f),
    )
    for (i in 0..4) {
        drawLine(Color(0xFF1E293B), Offset(-20f + i * 8f, -28f), Offset(-20f + i * 8f, -10f), strokeWidth = 1.6f)
    }
    // Red/gold CNC velocity stack funnel pointing back
    drawRoundRect(
        color = if (isFfa) Color(0xFF00E5FF) else Color(0xFFEF4444),
        topLeft = Offset(-32f, -34f),
        size = Size(12f, 9f),
        cornerRadius = CornerRadius(3f, 3f),
    )

    // Tiny drag fuel cell / tank
    val tank = Path().apply {
        moveTo(-6f, g.seatY + 2f)
        lineTo(14f, g.seatY - 12f)
        lineTo(36f, g.seatY - 10f)
        lineTo(38f, g.seatY + 2f)
        close()
    }
    drawPath(tank, body)
    drawLine(accent, Offset(2f, g.seatY - 5f), Offset(32f, g.seatY - 5f), strokeWidth = 2.6f, cap = StrokeCap.Round)

    // Minimalist side fairing / number cowling depending on model
    if (style == BikeBodyStyle.SLEEP_BEAT_200 || style == BikeBodyStyle.SLEEP_MIO_200 || style == BikeBodyStyle.SLEEP_MIO_250) {
        val cowl = Path().apply {
            moveTo(28f, -28f)
            lineTo(38f, -52f)
            lineTo(54f, -49f)
            lineTo(44f, -24f)
            close()
        }
        drawPath(cowl, body)
    } else {
        val nose = Path().apply {
            moveTo(32f, -42f)
            lineTo(58f, -48f)
            lineTo(62f, -38f)
            lineTo(38f, -32f)
            close()
        }
        drawPath(nose, body)
    }

    // Flat ultra-thin drag seat flush on top of stretched rails
    drawRoundRect(
        color = Color(0xFF0B0F19),
        topLeft = Offset(g.rearAxleX - 4f, g.seatY - 4f),
        size = Size(60f, 6.5f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    // Color accent rail stripe along seat tail
    drawLine(primary, Offset(g.rearAxleX - 4f, g.seatY + 2f), Offset(g.rearAxleX + 26f, g.seatY + 2f), strokeWidth = 3f, cap = StrokeCap.Round)
    // Short drag clip-on bar stem
    drawLine(Color(0xFFCBD5E1), Offset(g.handleX + 2f, g.handleY + 12f), Offset(g.handleX, g.handleY), strokeWidth = 4f, cap = StrokeCap.Round)

    // Exposed oil cooler / mini radiator up front for 250cc & FFA 300cc++
    if (is250) {
        drawRoundRect(Color(0xFF60A5FA).copy(alpha = 0.78f), Offset(32f, -29f), Size(10f, 16f), CornerRadius(2f, 2f))
    }
}

private fun DrawScope.drawBigBikeBody(
    g: BikeGeometry,
    style: BikeBodyStyle,
    bodyBrush: Brush,
    accent: Color,
    primary: Color,
) {
    val isNaked = style == BikeBodyStyle.BIG_NAKED
    val isSuperbike = style == BikeBodyStyle.BIG_SUPERBIKE
    // Heavy twin-spar aluminum frame
    drawLine(Color(0xFF94A3B8), Offset(g.rearAxleX + 18f, -44f), Offset(g.handleX - 6f, -62f), strokeWidth = 9f, cap = StrokeCap.Round)
    // Aggressive swingarm
    drawLine(Color(0xFF475569), Offset(g.rearAxleX, -g.wheelRadius), Offset(-14f, -31f), strokeWidth = 8.5f, cap = StrokeCap.Round)
    // Sculpted fuel tank
    val tankPath = Path().apply {
        moveTo(-18f, -54f)
        quadraticTo(6f, -86f, 34f, -73f)
        lineTo(38f, -52f)
        lineTo(-14f, -46f)
        close()
    }
    drawPath(tankPath, bodyBrush)
    drawPath(tankPath, accent.copy(alpha = 0.55f), style = Stroke(width = 1.6f))
    // Massive radiator behind front wheel
    drawRoundRect(Color(0xFF334155), Offset(28f, -48f), Size(11f, 28f), CornerRadius(2f, 2f))
    // Engine block casing
    drawRoundRect(Color(0xFF1E293B), Offset(-18f, -48f), Size(44f, 26f), CornerRadius(5f, 5f))
    drawRoundRect(Color(0xFF64748B), Offset(-10f, -42f), Size(22f, 12f), CornerRadius(3f, 3f))
    if (!isNaked) {
        // Full aero fairing + belly pan
        val fairingPath = Path().apply {
            moveTo(-16f, -24f)
            lineTo(38f, -22f)
            lineTo(if (isSuperbike) 74f else 68f, -56f)
            lineTo(44f, -76f)
            lineTo(14f, -58f)
            close()
        }
        drawPath(fairingPath, bodyBrush)
        // Winglet aero fin for superbike
        if (isSuperbike) {
            drawLine(accent, Offset(52f, -54f), Offset(72f, -48f), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.8f), Offset(40f, -76f), Offset(58f, -88f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        }
        // Racing windshield bubble
        val screen = Path().apply {
            moveTo(34f, -74f)
            quadraticTo(50f, -94f, 64f, -70f)
            close()
        }
        drawPath(screen, Color(0x8893C5FD))
    } else {
        // Streetfighter headlight cowl & upright bar riser
        drawRoundRect(primary, Offset(52f, -76f), Size(16f, 14f), CornerRadius(5f, 5f))
        drawLine(Color(0xFFE2E8F0), Offset(g.handleX, g.handleY + 12f), Offset(g.handleX - 4f, g.handleY), strokeWidth = 4.5f, cap = StrokeCap.Round)
    }
    // High-swept sharp tail cowl
    val tail = Path().apply {
        moveTo(-18f, -55f)
        lineTo(g.taillightX, g.taillightY - 4f)
        lineTo(g.taillightX + 6f, g.taillightY + 6f)
        lineTo(-14f, -46f)
        close()
    }
    drawPath(tail, bodyBrush)
    drawLine(accent, Offset(-16f, -53f), Offset(g.taillightX + 4f, g.taillightY), strokeWidth = 2.6f, cap = StrokeCap.Round)
    // Two-piece racing seat
    drawRoundRect(Color(0xFF0B0F19), Offset(-48f, g.seatY - 4f), Size(38f, 7f), CornerRadius(3f, 3f))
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
