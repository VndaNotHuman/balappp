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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.ParticleType
import com.example.game.RaceParticle
import com.example.game.RacePhase
import com.example.game.RaceSnapshot
import kotlin.math.sin
import kotlin.random.Random

private val signPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.parseColor("#FFF8E1")
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
}

private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.parseColor("#F8FAFC")
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
}

/**
 * Renders the full Indonesian night street drag racing world:
 * Sky, moon, stars, skyline, power poles, warungs, spectators, streetlamps,
 * wet-sheen asphalt, distance boards, Christmas tree drag lights, both bikes,
 * exhaust/nitro particles, speed lines, and camera shake.
 */
fun DrawScope.drawRaceWorld(snapshot: RaceSnapshot) {
    val w = size.width
    val h = size.height
    val pixelsPerMeter = (w / 13.5f).coerceIn(48f, 110f)
    val bikeScale = (h / 390f).coerceIn(0.85f, 1.65f)

    // Camera anchor places player bike around 26% from left edge
    val playerAnchorX = w * 0.27f
    val camMeters = snapshot.cameraDistanceM

    // Subtle screen shake
    val shakeAmp = snapshot.screenShake * 10f
    val shakeX = if (shakeAmp > 0.2f) (Random.nextFloat() - 0.5f) * shakeAmp else 0f
    val shakeY = if (shakeAmp > 0.2f) (Random.nextFloat() - 0.5f) * shakeAmp else 0f

    val horizonY = h * 0.50f
    val sidewalkY = h * 0.56f
    val oppLaneGroundY = h * 0.69f
    val playerLaneGroundY = h * 0.80f
    val roadBottomY = h

    withTransform({
        translate(left = shakeX, top = shakeY)
    }) {
        // 1. Night Sky Gradient (themed per map/distance!)
        val skyTop = Color(snapshot.distance.skyTopHex)
        val skyBottom = Color(snapshot.distance.skyBottomHex)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyTop, skyBottom),
                startY = 0f,
                endY = horizonY,
            ),
            size = Size(w, horizonY + 10f),
        )

        // Stars
        for (i in 0 until 26) {
            val sx = ((i * 97f + 31f) % w)
            val sy = ((i * 53f + 19f) % (horizonY * 0.62f))
            val alpha = 0.35f + 0.45f * ((sin(snapshot.raceTimeSec * 2.5f + i) + 1f) * 0.5f)
            drawCircle(Color.White.copy(alpha = alpha), radius = if (i % 5 == 0) 2.2f else 1.2f, center = Offset(sx, sy))
        }

        // Warm hazy moon
        val moonX = w * 0.80f - (camMeters * 0.3f)
        val moonY = h * 0.16f
        drawCircle(Color(0x22FEF08A), radius = h * 0.12f, center = Offset(moonX, moonY))
        drawCircle(Color(0xFFFEF3C7), radius = h * 0.048f, center = Offset(moonX, moonY))

        // 2. Distant City Skyline (slow parallax)
        val skylineSpan = 96f
        val skylineOffset = -((camMeters * 3.5f) % skylineSpan)
        var bx = skylineOffset - skylineSpan
        var bIdx = ((camMeters * 3.5f) / skylineSpan).toInt()
        while (bx < w + skylineSpan) {
            val bh = 42f + ((kotlin.math.abs(bIdx * 37) % 5) * 18f)
            val bw = skylineSpan - 10f
            drawRect(
                color = Color(0xFF111829),
                topLeft = Offset(bx, horizonY - bh),
                size = Size(bw, bh + 8f),
            )
            // Tiny lit windows
            for (wy in 0 until 3) {
                for (wx in 0 until 3) {
                    if ((bIdx + wx * 3 + wy * 7) % 3 == 0) {
                        drawRect(
                            color = Color(0x55FBBF24),
                            topLeft = Offset(bx + 12f + wx * 22f, horizonY - bh + 12f + wy * 16f),
                            size = Size(6f, 8f),
                        )
                    }
                }
            }
            bx += skylineSpan
            bIdx++
        }

        // 3. Mid-ground sidewalk & night street props (utility poles, warungs, spectators, lamps)
        drawRect(
            color = Color(0xFF1E2534),
            topLeft = Offset(0f, horizonY),
            size = Size(w, sidewalkY - horizonY),
        )

        drawUtilityPolesAndWires(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.55f)
        drawWarungs(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.72f)
        drawSpectators(w, sidewalkY, camMeters * pixelsPerMeter * 0.85f, snapshot.raceTimeSec)
        drawStreetLamps(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.92f)

        // 4. Wet Night Asphalt Road
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF181E2B), Color(0xFF101520), Color(0xFF0A0D15)),
                startY = sidewalkY,
                endY = roadBottomY,
            ),
            topLeft = Offset(0f, sidewalkY),
            size = Size(w, roadBottomY - sidewalkY),
        )

        // Curb stripe
        val curbPeriod = 44f
        val curbShift = -((camMeters * pixelsPerMeter) % curbPeriod)
        var cx = curbShift - curbPeriod
        var cIdx = ((camMeters * pixelsPerMeter) / curbPeriod).toInt()
        while (cx < w + curbPeriod) {
            drawRect(
                color = if (cIdx % 2 == 0) Color(0xFFD9DEE7) else Color(0xFF111827),
                topLeft = Offset(cx, sidewalkY - 3f),
                size = Size(curbPeriod * 0.8f, 6f),
            )
            cx += curbPeriod
            cIdx++
        }

        // Dashed lane divider between opponent & player
        val dashPeriod = 76f
        val dashShift = -((camMeters * pixelsPerMeter) % dashPeriod)
        var dx = dashShift - dashPeriod
        val dividerY = (oppLaneGroundY + playerLaneGroundY) * 0.5f + 6f
        while (dx < w + dashPeriod) {
            drawRect(
                color = Color(0x88E2E8F0),
                topLeft = Offset(dx, dividerY),
                size = Size(40f, 3.5f),
            )
            dx += dashPeriod
        }

        // Dynamic distance marker boards & finish line for 201m, 401m, 800m, 1km, 2km
        val goalM = snapshot.distance.meters
        val stepM = when {
            goalM <= 250f -> 50f
            goalM <= 500f -> 100f
            goalM <= 1100f -> 200f
            else -> 250f
        }
        val markers = buildList {
            add(0f to "START")
            var m = stepM
            while (m < goalM - 25f) {
                val txt = if (m >= 1000f && m % 1000f == 0f) "${(m / 1000f).toInt()}km" else "${m.toInt()}m"
                add(m to txt)
                m += stepM
            }
            add(goalM to "${snapshot.distance.label} FINISH")
        }
        for ((distM, label) in markers) {
            val sx = playerAnchorX + (distM - camMeters) * pixelsPerMeter
            if (sx in -140f..(w + 140f)) {
                val isFinish = distM == goalM
                // Painted strip across road
                drawLine(
                    color = if (isFinish) Color(0xFFFFFFFF) else Color(0x55FFB020),
                    start = Offset(sx, sidewalkY + 4f),
                    end = Offset(sx, roadBottomY),
                    strokeWidth = if (isFinish) 12f else 5f,
                )
                if (isFinish) {
                    // Checkered squares on finish line
                    val sq = 12f
                    var fy = sidewalkY + 4f
                    var fi = 0
                    while (fy < roadBottomY) {
                        drawRect(
                            color = if (fi % 2 == 0) Color(0xFF0F172A) else Color.White,
                            topLeft = Offset(sx - sq * 0.5f, fy),
                            size = Size(sq, sq),
                        )
                        drawRect(
                            color = if (fi % 2 == 1) Color(0xFF0F172A) else Color.White,
                            topLeft = Offset(sx + sq * 0.5f, fy),
                            size = Size(sq, sq),
                        )
                        fy += sq
                        fi++
                    }
                    // Finish arch pole
                    drawRect(Color(0xFF334155), Offset(sx - 4f, horizonY - 58f), Size(8f, sidewalkY - horizonY + 58f))
                    drawRoundRect(
                        color = Color(0xFFFFB020),
                        topLeft = Offset(sx - 56f, horizonY - 68f),
                        size = Size(112f, 26f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    markerPaint.textSize = 16f
                    markerPaint.color = android.graphics.Color.parseColor("#0B0E17")
                    drawContext.canvas.nativeCanvas.drawText(label, sx, horizonY - 49f, markerPaint)
                } else {
                    // Small roadside distance board
                    drawRect(Color(0xFF475569), Offset(sx - 2f, sidewalkY - 30f), Size(4f, 30f))
                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(sx - 26f, sidewalkY - 46f),
                        size = Size(52f, 20f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    drawRoundRect(
                        color = Color(0xFFFFB020),
                        topLeft = Offset(sx - 26f, sidewalkY - 46f),
                        size = Size(52f, 20f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 1.6f),
                    )
                    markerPaint.textSize = 12f
                    markerPaint.color = android.graphics.Color.parseColor("#FDE047")
                    drawContext.canvas.nativeCanvas.drawText(label, sx, sidewalkY - 32f, markerPaint)
                }
            }
        }

        // 5. Drag Racing Christmas Tree (Lampu Drag) near start line!
        val treeX = playerAnchorX + (1.4f - camMeters) * pixelsPerMeter
        if (treeX in -120f..(w + 180f)) {
            drawDragLightTree(treeX, sidewalkY + 12f, snapshot.phase)
        }

        // 6. Particles behind bikes (opponent layer)
        drawParticles(snapshot.particles.filter { !it.isPlayer }, playerAnchorX, camMeters, pixelsPerMeter, oppLaneGroundY, bikeScale)

        // 7. Opponent Bike (slightly smaller for depth perspective)
        val oppScreenX = playerAnchorX + (snapshot.opponent.distanceM - camMeters) * pixelsPerMeter
        if (oppScreenX in -260f..(w + 260f)) {
            drawDetailedBike(
                bike = snapshot.opponentSetup.bike,
                colorOption = snapshot.opponentSetup.color,
                centerX = oppScreenX,
                groundY = oppLaneGroundY,
                scale = bikeScale * 0.88f,
                pose = BikePose(
                    wheelAngleRad = snapshot.opponent.wheelAngleRad,
                    wheelieAngleDeg = snapshot.opponent.wheelieAngleDeg,
                    riderLean = (snapshot.opponent.speedMs / 36f).coerceIn(0.25f, 0.95f),
                    exhaustFlameIntensity = (snapshot.opponent.exhaustFlameTimer * 3f).coerceIn(0f, 1f),
                    nitroActive = snapshot.opponent.nitroActiveTimer > 0f,
                    showHeadlightBeam = true,
                    showRider = true,
                    isOpponent = true,
                    visualUpgrades = snapshot.opponentSetup.visualUpgrades,
                ),
            )
        }

        // 8. Player particles
        drawParticles(snapshot.particles.filter { it.isPlayer }, playerAnchorX, camMeters, pixelsPerMeter, playerLaneGroundY, bikeScale)

        // 9. Player Bike
        val playerScreenX = playerAnchorX + (snapshot.player.distanceM - camMeters) * pixelsPerMeter
        drawDetailedBike(
            bike = snapshot.playerBike,
            colorOption = snapshot.playerColor,
            centerX = playerScreenX,
            groundY = playerLaneGroundY,
            scale = bikeScale,
            pose = BikePose(
                wheelAngleRad = snapshot.player.wheelAngleRad,
                wheelieAngleDeg = snapshot.player.wheelieAngleDeg,
                riderLean = (snapshot.player.speedMs / 36f).coerceIn(0.25f, 1.0f),
                exhaustFlameIntensity = (snapshot.player.exhaustFlameTimer * 3f).coerceIn(0f, 1f),
                nitroActive = snapshot.player.nitroActiveTimer > 0f,
                showHeadlightBeam = true,
                showRider = true,
                isOpponent = false,
                visualUpgrades = snapshot.playerVisualUpgrades,
            ),
        )

        // 10. Nitro Speed Lines overlay!
        if (snapshot.player.nitroActiveTimer > 0f) {
            val lineCount = 24
            for (i in 0 until lineCount) {
                val seedY = ((i * 71f + snapshot.raceTimeSec * 40f) % h)
                val speedScroll = ((snapshot.raceTimeSec * 2200f + i * 193f) % (w + 260f))
                val lx = w - speedScroll
                val len = 90f + (i % 4) * 55f
                drawLine(
                    color = if (i % 3 == 0) Color(0xAA00E5FF) else Color(0x55E0F7FA),
                    start = Offset(lx, seedY),
                    end = Offset(lx + len, seedY),
                    strokeWidth = if (i % 4 == 0) 3.2f else 1.8f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawUtilityPolesAndWires(w: Float, horizonY: Float, sidewalkY: Float, scrollPx: Float) {
    val span = 260f
    val shift = -(scrollPx % span)
    var x = shift - span
    var prevTop: Offset? = null
    while (x < w + span) {
        val poleTopY = horizonY - 78f
        drawRect(
            color = Color(0xFF0C101A),
            topLeft = Offset(x - 3f, poleTopY),
            size = Size(6f, sidewalkY - poleTopY),
        )
        // Crossbar
        drawRect(
            color = Color(0xFF151C2C),
            topLeft = Offset(x - 16f, poleTopY + 10f),
            size = Size(32f, 4f),
        )
        val currTop = Offset(x, poleTopY + 12f)
        if (prevTop != null) {
            val wire = Path().apply {
                moveTo(prevTop.x, prevTop.y)
                quadraticTo((prevTop.x + currTop.x) * 0.5f, prevTop.y + 22f, currTop.x, currTop.y)
            }
            drawPath(wire, Color(0x66080B12), style = Stroke(width = 1.6f))
        }
        prevTop = currTop
        x += span
    }
}

private fun DrawScope.drawWarungs(w: Float, horizonY: Float, sidewalkY: Float, scrollPx: Float) {
    val span = 340f
    val labels = listOf("WARKOP", "ES TEH", "TAMBAL BAN", "WARUNG")
    val shift = -(scrollPx % span)
    var idx = (scrollPx / span).toInt()
    var x = shift - span
    while (x < w + span) {
        val label = labels[kotlin.math.abs(idx) % labels.size]
        val wWidth = 112f
        val wHeight = 56f
        val topY = sidewalkY - wHeight
        // Warm interior glow
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3E2914), Color(0xFF1D1610))),
            topLeft = Offset(x, topY),
            size = Size(wWidth, wHeight),
        )
        // Bright warm doorway bulb
        drawCircle(Color(0x44FFB020), radius = 34f, center = Offset(x + wWidth * 0.5f, topY + 20f))
        drawCircle(Color(0xFFFEF08A), radius = 4f, center = Offset(x + wWidth * 0.5f, topY + 18f))

        // Striped awning / spanduk
        val awningColor = when (kotlin.math.abs(idx) % 3) {
            0 -> Color(0xFFDC2626)
            1 -> Color(0xFF0284C7)
            else -> Color(0xFFD97706)
        }
        drawRect(awningColor, Offset(x - 6f, topY - 12f), Size(wWidth + 12f, 16f))
        drawRect(Color(0x44FFFFFF), Offset(x - 6f, topY + 1f), Size(wWidth + 12f, 3f))

        signPaint.textSize = 11f
        drawContext.canvas.nativeCanvas.drawText(label, x + wWidth * 0.5f, topY, signPaint)

        // Small counter stool silhouettes
        drawRect(Color(0xFF5A3B20), Offset(x + 12f, sidewalkY - 14f), Size(wWidth - 24f, 6f))

        x += span
        idx++
    }
}

private fun DrawScope.drawSpectators(w: Float, sidewalkY: Float, scrollPx: Float, timeSec: Float) {
    val span = 34f
    val shift = -(scrollPx % span)
    var idx = (scrollPx / span).toInt()
    var x = shift - span
    while (x < w + span) {
        if ((kotlin.math.abs(idx * 17) % 5) < 3) {
            val hOffset = (kotlin.math.abs(idx * 13) % 8).toFloat()
            val bounce = if ((kotlin.math.abs(idx) % 3) == 0) sin(timeSec * 6f + idx).toFloat() * 2.5f else 0f
            val bodyColor = when (kotlin.math.abs(idx) % 4) {
                0 -> Color(0xFF1E293B)
                1 -> Color(0xFF334155)
                2 -> Color(0xFF3F1D2E)
                else -> Color(0xFF1E3A5F)
            }
            // Body
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(x, sidewalkY - 24f - hOffset + bounce),
                size = Size(12f, 24f + hOffset),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Head
            drawCircle(
                color = Color(0xFF0F172A),
                radius = 5f,
                center = Offset(x + 6f, sidewalkY - 29f - hOffset + bounce),
            )
            // Occasional camera flash pop!
            if (kotlin.math.abs(idx) % 11 == 0 && sin(timeSec * 4.5f + idx) > 0.96f) {
                drawCircle(Color(0xCCFFFFFF), radius = 14f, center = Offset(x + 6f, sidewalkY - 22f))
            }
        }
        x += span
        idx++
    }
}

private fun DrawScope.drawStreetLamps(w: Float, horizonY: Float, sidewalkY: Float, scrollPx: Float) {
    val span = 290f
    val shift = -(scrollPx % span)
    var x = shift - span
    while (x < w + span) {
        val topY = horizonY - 56f
        // Lamp pole
        drawRect(Color(0xFF28344E), Offset(x - 2.5f, topY), Size(5f, sidewalkY - topY))
        drawLine(Color(0xFF334155), Offset(x, topY), Offset(x + 18f, topY - 4f), strokeWidth = 4f, cap = StrokeCap.Round)
        // Warm sodium glow cone spilling onto asphalt
        val cone = Path().apply {
            moveTo(x + 12f, topY - 2f)
            lineTo(x + 88f, sidewalkY + 120f)
            lineTo(x - 52f, sidewalkY + 120f)
            close()
        }
        drawPath(
            cone,
            brush = Brush.verticalGradient(
                listOf(Color(0x30FFB020), Color(0x10FFB020), Color.Transparent),
                startY = topY,
                endY = sidewalkY + 120f,
            ),
        )
        drawCircle(Color(0xFFFFF3C4), radius = 4.5f, center = Offset(x + 18f, topY - 2f))
        x += span
    }
}

private fun DrawScope.drawDragLightTree(x: Float, baseY: Float, phase: RacePhase) {
    // Tall metal post
    drawRect(Color(0xFF334155), Offset(x - 4f, baseY - 122f), Size(8f, 122f))
    // Housing box
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(x - 16f, baseY - 124f),
        size = Size(32f, 92f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(x - 16f, baseY - 124f),
        size = Size(32f, 92f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 2f),
    )

    val redOn = phase == RacePhase.COUNTDOWN_RED || phase == RacePhase.FALSE_START
    val y1On = phase == RacePhase.COUNTDOWN_YELLOW_1
    val y2On = phase == RacePhase.COUNTDOWN_YELLOW_2
    val greenOn = phase == RacePhase.RACING

    drawTreeLamp(x, baseY - 108f, Color(0xFFFF2244), redOn)
    drawTreeLamp(x, baseY - 88f, Color(0xFFFFC400), y1On)
    drawTreeLamp(x, baseY - 68f, Color(0xFFFFC400), y2On)
    drawTreeLamp(x, baseY - 48f, Color(0xFF00E676), greenOn)
}

private fun DrawScope.drawTreeLamp(x: Float, y: Float, color: Color, isOn: Boolean) {
    if (isOn) {
        drawCircle(color.copy(alpha = 0.42f), radius = 17f, center = Offset(x, y))
    }
    drawCircle(
        color = if (isOn) color else color.copy(alpha = 0.16f),
        radius = 7.5f,
        center = Offset(x, y),
    )
}

private fun DrawScope.drawParticles(
    particles: List<RaceParticle>,
    anchorX: Float,
    camMeters: Float,
    pixelsPerMeter: Float,
    laneGroundY: Float,
    scale: Float,
) {
    for (p in particles) {
        val t = (p.life / p.maxLife).coerceIn(0f, 1f)
        val alpha = 1f - t
        val sx = anchorX + (p.x - camMeters) * pixelsPerMeter
        val sy = laneGroundY - p.y * scale
        val c = when (p.type) {
            ParticleType.SMOKE -> Color(0xFFCBD5E1).copy(alpha = alpha * 0.34f)
            ParticleType.TWO_STROKE_SMOKE -> Color(0xFFBFDBFE).copy(alpha = alpha * 0.50f)
            ParticleType.FLAME -> Color(0xFFFF7A00).copy(alpha = alpha * 0.85f)
            ParticleType.NITRO_FLAME -> Color(0xFF00E5FF).copy(alpha = alpha * 0.9f)
            ParticleType.SPARK -> Color(0xFFFDE047).copy(alpha = alpha)
        }
        drawCircle(color = c, radius = p.size * scale * 0.65f, center = Offset(sx, sy))
    }
}
