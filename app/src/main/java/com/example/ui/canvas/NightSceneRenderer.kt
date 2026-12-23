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
import com.example.data.PhotoBackground
import com.example.data.TrackVenue
import com.example.data.WeatherCondition
import com.example.game.ExtraRacerRenderState
import com.example.game.ParticleType
import com.example.game.PoliceChaseState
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
    val zoom = if (snapshot.phase == RacePhase.REPLAY) snapshot.cameraZoom.coerceIn(0.36f, 1.05f) else 1f
    val pixelsPerMeter = (w / 13.5f).coerceIn(48f, 110f) * zoom
    val bikeScale = (h / 390f).coerceIn(0.85f, 1.65f) * (0.52f + 0.48f * zoom)

    // Camera anchor centers racers during replay, places player around 27% from left while racing
    val playerAnchorX = if (snapshot.phase == RacePhase.REPLAY) w * 0.50f else w * 0.27f
    val camMeters = snapshot.cameraDistanceM

    // Subtle screen shake
    val shakeAmp = snapshot.screenShake * 10f
    val shakeX = if (shakeAmp > 0.2f) (Random.nextFloat() - 0.5f) * shakeAmp else 0f
    val shakeY = if (shakeAmp > 0.2f) (Random.nextFloat() - 0.5f) * shakeAmp else 0f

    val isFourPack = snapshot.extraRacers.isNotEmpty()
    val horizonY = h * 0.49f
    val sidewalkY = h * 0.55f
    val oppLaneGroundY = if (isFourPack) h * 0.68f else h * 0.69f
    val playerLaneGroundY = if (isFourPack) h * 0.89f else h * 0.80f
    val roadBottomY = h

    withTransform({
        translate(left = shakeX, top = shakeY)
    }) {
        // 1. Night Sky Gradient (themed per TrackVenue!)
        val skyTop = Color(snapshot.trackVenue.skyTopHex)
        val skyBottom = Color(snapshot.trackVenue.skyBottomHex)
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
            val bh = when (snapshot.trackVenue) {
                TrackVenue.JEMBATAN -> 26f + ((kotlin.math.abs(bIdx * 37) % 4) * 14f)
                TrackVenue.SIRKUIT -> 30f + ((kotlin.math.abs(bIdx * 19) % 3) * 10f)
                else -> 42f + ((kotlin.math.abs(bIdx * 37) % 5) * 18f)
            }
            val bw = skylineSpan - 10f
            drawRect(
                color = Color(0xFF111829),
                topLeft = Offset(bx, horizonY - bh),
                size = Size(bw, bh + 8f),
            )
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

        // 3. Venue-specific mid-ground props!
        drawRect(
            color = when (snapshot.trackVenue) {
                TrackVenue.JEMBATAN -> Color(0xFF0E1D2F)
                TrackVenue.SIRKUIT -> Color(0xFF1A2230)
                else -> Color(0xFF1E2534)
            },
            topLeft = Offset(0f, horizonY),
            size = Size(w, sidewalkY - horizonY),
        )

        when (snapshot.trackVenue) {
            TrackVenue.JALAN_TOL -> {
                drawHighwayBarriers(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.78f)
                drawStreetLamps(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.92f)
                drawSpectators(w, sidewalkY, camMeters * pixelsPerMeter * 0.85f, snapshot.raceTimeSec, snapshot.crowdCheerIntensity, snapshot.crowdCheerText, densityMod = 4)
            }
            TrackVenue.JEMBATAN -> {
                drawBridgeArchesAndRails(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.65f)
                drawStreetLamps(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.90f)
                drawSpectators(w, sidewalkY, camMeters * pixelsPerMeter * 0.85f, snapshot.raceTimeSec, snapshot.crowdCheerIntensity, snapshot.crowdCheerText, densityMod = 5)
            }
            TrackVenue.MINIMARKET -> {
                drawUtilityPolesAndWires(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.55f)
                drawMinimarketsAndWarungs(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.72f)
                drawSpectators(w, sidewalkY, camMeters * pixelsPerMeter * 0.85f, snapshot.raceTimeSec, snapshot.crowdCheerIntensity, snapshot.crowdCheerText, densityMod = 2)
                drawStreetLamps(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.92f)
            }
            TrackVenue.SIRKUIT -> {
                drawCircuitGrandstands(w, horizonY, sidewalkY, camMeters * pixelsPerMeter * 0.68f)
                drawSpectators(w, sidewalkY, camMeters * pixelsPerMeter * 0.85f, snapshot.raceTimeSec, snapshot.crowdCheerIntensity, snapshot.crowdCheerText, densityMod = 2)
            }
        }

        // 4. Asphalt Road
        drawRect(
            brush = Brush.verticalGradient(
                colors = when (snapshot.trackVenue) {
                    TrackVenue.SIRKUIT -> listOf(Color(0xFF1F2735), Color(0xFF151B26), Color(0xFF0E131D))
                    TrackVenue.JEMBATAN -> listOf(Color(0xFF172230), Color(0xFF101925), Color(0xFF0A101A))
                    else -> listOf(Color(0xFF181E2B), Color(0xFF101520), Color(0xFF0A0D15))
                },
                startY = sidewalkY,
                endY = roadBottomY,
            ),
            topLeft = Offset(0f, sidewalkY),
            size = Size(w, roadBottomY - sidewalkY),
        )

        // Curb stripe (red/white FIA rumble curb on Sirkuit!)
        val curbPeriod = 44f
        val curbShift = -((camMeters * pixelsPerMeter) % curbPeriod)
        var cx = curbShift - curbPeriod
        var cIdx = ((camMeters * pixelsPerMeter) / curbPeriod).toInt()
        while (cx < w + curbPeriod) {
            val cColor = if (snapshot.trackVenue == TrackVenue.SIRKUIT) {
                if (cIdx % 2 == 0) Color(0xFFDC2626) else Color(0xFFF8FAFC)
            } else {
                if (cIdx % 2 == 0) Color(0xFFD9DEE7) else Color(0xFF111827)
            }
            drawRect(
                color = cColor,
                topLeft = Offset(cx, sidewalkY - 3f),
                size = Size(curbPeriod * 0.8f, 6f),
            )
            cx += curbPeriod
            cIdx++
        }

        // Dashed lane divider(s)
        val dashPeriod = 76f
        val dashShift = -((camMeters * pixelsPerMeter) % dashPeriod)
        val dividerFractions = if (isFourPack) listOf(0.645f, 0.72f, 0.80f) else listOf(((oppLaneGroundY + playerLaneGroundY) * 0.5f + 6f) / h)
        dividerFractions.forEach { frac ->
            var dx = dashShift - dashPeriod
            val dy = h * frac
            while (dx < w + dashPeriod) {
                drawRect(
                    color = Color(0x88E2E8F0),
                    topLeft = Offset(dx, dy),
                    size = Size(40f, 3.2f),
                )
                dx += dashPeriod
            }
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

        // 6b. Extra bikes for 2v2 4-Motor-Bareng (drawn back-to-front by laneFraction!)
        val isPoliceMode = snapshot.phase == RacePhase.POLICE_CHASE && snapshot.policeChase != null
        if (!isPoliceMode && snapshot.extraRacers.isNotEmpty()) {
            snapshot.extraRacers.sortedBy { it.laneFraction }.forEach { extra ->
                val ex = playerAnchorX + (extra.state.distanceM - camMeters) * pixelsPerMeter
                if (ex in -260f..(w + 260f)) {
                    val ey = h * extra.laneFraction
                    val eScale = bikeScale * (0.72f + (extra.laneFraction - 0.60f) * 0.7f).coerceIn(0.72f, 0.96f)
                    drawDetailedBike(
                        bike = extra.setup.bike,
                        colorOption = extra.setup.color,
                        centerX = ex,
                        groundY = ey,
                        scale = eScale,
                        pose = BikePose(
                            wheelAngleRad = extra.state.wheelAngleRad,
                            wheelieAngleDeg = extra.state.wheelieAngleDeg,
                            riderLean = (extra.state.speedMs / 36f).coerceIn(0.25f, 0.95f),
                            exhaustFlameIntensity = (extra.state.exhaustFlameTimer * 3f).coerceIn(0f, 1f),
                            nitroActive = extra.state.nitroActiveTimer > 0f,
                            showHeadlightBeam = true,
                            showRider = true,
                            isOpponent = !extra.isTeammate,
                            visualUpgrades = extra.setup.visualUpgrades,
                        ),
                    )
                    // Compact floating lane tag above extra racer
                    markerPaint.textSize = 11f
                    markerPaint.color = if (extra.isTeammate) android.graphics.Color.parseColor("#38BDF8") else android.graphics.Color.parseColor("#FB7185")
                    drawContext.canvas.nativeCanvas.drawText(extra.label.take(12), ex, ey - 98f * eScale, markerPaint)
                }
            }
        }

        // 7. Opponent Bike or Ghost Shadow Bike (slightly smaller for depth perspective)
        val oppScreenX = playerAnchorX + (snapshot.opponent.distanceM - camMeters) * pixelsPerMeter
        if (!isPoliceMode && oppScreenX in -260f..(w + 260f)) {
            drawDetailedBike(
                bike = snapshot.opponentSetup.bike,
                colorOption = snapshot.opponentSetup.color,
                centerX = oppScreenX,
                groundY = oppLaneGroundY,
                scale = bikeScale * (if (isFourPack) 0.80f else 0.88f),
                pose = BikePose(
                    wheelAngleRad = snapshot.opponent.wheelAngleRad,
                    wheelieAngleDeg = snapshot.opponent.wheelieAngleDeg,
                    riderLean = (snapshot.opponent.speedMs / 36f).coerceIn(0.25f, 0.95f),
                    exhaustFlameIntensity = (snapshot.opponent.exhaustFlameTimer * 3f).coerceIn(0f, 1f),
                    nitroActive = snapshot.opponent.nitroActiveTimer > 0f,
                    showHeadlightBeam = !snapshot.opponentSetup.isGhost,
                    showRider = true,
                    isOpponent = true,
                    isGhost = snapshot.opponentSetup.isGhost,
                    visualUpgrades = snapshot.opponentSetup.visualUpgrades,
                ),
            )
            if (isFourPack) {
                markerPaint.textSize = 11f
                markerPaint.color = android.graphics.Color.parseColor("#FB7185")
                drawContext.canvas.nativeCanvas.drawText(snapshot.opponentSetup.rivalName.take(12), oppScreenX, oppLaneGroundY - 96f * bikeScale * 0.8f, markerPaint)
            }
        }

        // 7b. Police Chase Cruiser & Road Obstacles!
        if (isPoliceMode) {
            val chase = snapshot.policeChase
            drawPoliceObstacles(chase, snapshot.player.distanceM, playerAnchorX, pixelsPerMeter, oppLaneGroundY, playerLaneGroundY, bikeScale)
            val copX = playerAnchorX - (chase.policeGapMeters * pixelsPerMeter * 0.42f).coerceIn(60f, playerAnchorX + 120f)
            drawPoliceCar(copX, oppLaneGroundY + (playerLaneGroundY - oppLaneGroundY) * 0.3f, bikeScale, chase.sirenPhase)
        }

        // 8. Player particles
        val playerLaneY = if (isPoliceMode && snapshot.policeChase?.playerLane == 0) oppLaneGroundY else playerLaneGroundY
        drawParticles(snapshot.particles.filter { it.isPlayer }, playerAnchorX, camMeters, pixelsPerMeter, playerLaneY, bikeScale)

        // 9. Player Bike
        val playerScreenX = playerAnchorX + (snapshot.player.distanceM - camMeters) * pixelsPerMeter
        drawDetailedBike(
            bike = snapshot.playerBike,
            colorOption = snapshot.playerColor,
            centerX = playerScreenX,
            groundY = playerLaneY,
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

        // 11. Weather Atmosphere: Rain streaks / Fog haze!
        when (snapshot.weather) {
            WeatherCondition.RAIN -> drawRainOverlay(w, h, sidewalkY, snapshot.raceTimeSec + snapshot.countdownTimer)
            WeatherCondition.FOG -> drawFogOverlay(w, h, horizonY, camMeters)
            WeatherCondition.CLEAR -> Unit
        }

        // 12. Subtle police hit flash
        val hitFlash = snapshot.policeChase?.hitFlashTimer ?: 0f
        if (hitFlash > 0f) {
            drawRect(Color(0x55FF1744).copy(alpha = (hitFlash * 0.6f).coerceIn(0f, 0.45f)), size = Size(w, h))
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

private fun DrawScope.drawHighwayBarriers(w: Float, horizonY: Float, sidewalkY: Float, scrollPx: Float) {
    val span = 180f
    val shift = -(scrollPx % span)
    var x = shift - span
    var idx = (scrollPx / span).toInt()
    while (x < w + span) {
        drawRect(Color(0xFF334155), Offset(x, sidewalkY - 22f), Size(span - 4f, 18f))
        drawRect(Color(0xFF475569), Offset(x, sidewalkY - 22f), Size(span - 4f, 4f))
        if (kotlin.math.abs(idx) % 3 == 0) {
            // Overhead toll gantry sign
            drawRect(Color(0xFF1E293B), Offset(x + 20f, horizonY - 62f), Size(6f, sidewalkY - horizonY + 42f))
            drawRoundRect(Color(0xFF065F46), Offset(x - 10f, horizonY - 68f), Size(86f, 24f), CornerRadius(4f, 4f))
            drawRoundRect(Color(0xFF34D399), Offset(x - 10f, horizonY - 68f), Size(86f, 24f), CornerRadius(4f, 4f), style = Stroke(1.4f))
            signPaint.textSize = 9.5f
            drawContext.canvas.nativeCanvas.drawText("TOL MALAM", x + 33f, horizonY - 52f, signPaint)
        }
        x += span
        idx++
    }
}

private fun DrawScope.drawBridgeArchesAndRails(w: Float, horizonY: Float, sidewalkY: Float, scrollPx: Float) {
    val span = 240f
    val shift = -(scrollPx % span)
    var x = shift - span
    while (x < w + span) {
        // Steel cable-stay arch pylons & railings
        val arch = Path().apply {
            moveTo(x, sidewalkY - 6f)
            quadraticTo(x + span * 0.5f, horizonY - 82f, x + span, sidewalkY - 6f)
        }
        drawPath(arch, Color(0xFF38BDF8).copy(alpha = 0.25f), style = Stroke(width = 5f))
        drawPath(arch, Color(0xFF64748B), style = Stroke(width = 2.4f))
        for (i in 1..4) {
            val rx = x + span * (i / 5f)
            drawLine(Color(0x8894A3B8), Offset(rx, horizonY - 26f), Offset(rx, sidewalkY - 4f), strokeWidth = 1.6f)
        }
        drawLine(Color(0xFF94A3B8), Offset(x, sidewalkY - 18f), Offset(x + span, sidewalkY - 18f), strokeWidth = 3f)
        x += span
    }
}

private fun DrawScope.drawMinimarketsAndWarungs(w: Float, horizonY: Float, sidewalkY: Float, scrollPx: Float) {
    val span = 330f
    val shift = -(scrollPx % span)
    var idx = (scrollPx / span).toInt()
    var x = shift - span
    while (x < w + span) {
        val m = kotlin.math.abs(idx) % 3
        val topY = sidewalkY - 62f
        if (m == 0) {
            // Brightly lit Indonesian Minimarket facade!
            drawRect(Color(0xFF1E293B), Offset(x, topY), Size(148f, 62f))
            drawRect(Color(0xFF0284C7), Offset(x - 4f, topY - 14f), Size(156f, 10f))
            drawRect(Color(0xFFEF4444), Offset(x - 4f, topY - 4f), Size(156f, 5f))
            drawRect(Color(0xFFFACC15), Offset(x - 4f, topY + 1f), Size(156f, 4f))
            drawRect(Color(0x33FEF08A), Offset(x + 12f, topY + 14f), Size(124f, 38f))
            signPaint.textSize = 11f
            drawContext.canvas.nativeCanvas.drawText("MINIMARKET 24J", x + 74f, topY - 5f, signPaint)
        } else {
            // Cozy roadside warkop
            val label = if (m == 1) "WARKOP" else "ES TEH"
            drawRect(Brush.verticalGradient(listOf(Color(0xFF3E2914), Color(0xFF1D1610))), Offset(x, topY + 8f), Size(112f, 54f))
            drawCircle(Color(0x44FFB020), radius = 34f, center = Offset(x + 56f, topY + 28f))
            drawRect(if (m == 1) Color(0xFFDC2626) else Color(0xFFD97706), Offset(x - 6f, topY - 4f), Size(124f, 15f))
            signPaint.textSize = 10.5f
            drawContext.canvas.nativeCanvas.drawText(label, x + 56f, topY + 7f, signPaint)
        }
        x += span
        idx++
    }
}

private fun DrawScope.drawCircuitGrandstands(w: Float, horizonY: Float, sidewalkY: Float, scrollPx: Float) {
    val span = 260f
    val shift = -(scrollPx % span)
    var x = shift - span
    var idx = (scrollPx / span).toInt()
    while (x < w + span) {
        // Tiered covered grandstand
        drawRect(Color(0xFF111827), Offset(x, horizonY - 38f), Size(span - 14f, 46f))
        for (row in 0..2) {
            drawLine(Color(0xFF334155), Offset(x + 6f, horizonY - 26f + row * 12f), Offset(x + span - 20f, horizonY - 26f + row * 12f), strokeWidth = 2f)
        }
        // Floodlight tower
        if (kotlin.math.abs(idx) % 2 == 0) {
            val lx = x + 36f
            drawRect(Color(0xFF475569), Offset(lx - 3f, horizonY - 82f), Size(6f, 82f))
            drawRoundRect(Color(0xFFE0F2FE), Offset(lx - 18f, horizonY - 88f), Size(36f, 10f), CornerRadius(3f, 3f))
            drawCircle(Color(0x28BAE6FD), radius = 64f, center = Offset(lx, horizonY - 82f))
        }
        x += span
        idx++
    }
}

private fun DrawScope.drawSpectators(
    w: Float,
    sidewalkY: Float,
    scrollPx: Float,
    timeSec: Float,
    cheerIntensity: Float = 0f,
    cheerText: String? = null,
    densityMod: Int = 3,
) {
    val span = 30f
    val shift = -(scrollPx % span)
    var idx = (scrollPx / span).toInt()
    var x = shift - span
    val cheerWords = listOf("WOOO!", "GAS!", "GILA!", "MANTAP!", "TIPIS!")
    while (x < w + span) {
        if ((kotlin.math.abs(idx * 17) % 5) < densityMod.coerceIn(1, 5)) {
            val hOffset = (kotlin.math.abs(idx * 13) % 8).toFloat()
            val bounceAmp = 2.5f + cheerIntensity * 8.5f
            val bounceSpeed = 6f + cheerIntensity * 12f
            val bounce = if ((kotlin.math.abs(idx) % 2) == 0 || cheerIntensity > 0.25f) {
                kotlin.math.abs(sin(timeSec * bounceSpeed + idx).toFloat()) * -bounceAmp
            } else 0f
            val bodyColor = when (kotlin.math.abs(idx) % 4) {
                0 -> Color(0xFF1E293B)
                1 -> Color(0xFF334155)
                2 -> Color(0xFF3F1D2E)
                else -> Color(0xFF1E3A5F)
            }
            val topY = sidewalkY - 24f - hOffset + bounce
            // Body
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(x, topY),
                size = Size(12f, 24f + hOffset),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Raised cheering arms!
            if (cheerIntensity > 0.15f) {
                drawLine(bodyColor, Offset(x + 2f, topY + 6f), Offset(x - 4f, topY - 8f - cheerIntensity * 5f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(bodyColor, Offset(x + 10f, topY + 6f), Offset(x + 16f, topY - 8f - cheerIntensity * 5f), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            // Head
            drawCircle(
                color = Color(0xFF0F172A),
                radius = 5f,
                center = Offset(x + 6f, topY - 5f),
            )
            // Camera flash pop!
            if ((kotlin.math.abs(idx) % 11 == 0 || cheerIntensity > 0.5f && kotlin.math.abs(idx) % 5 == 0) && sin(timeSec * 5.2f + idx) > 0.92f) {
                drawCircle(Color(0xCCFFFFFF), radius = 14f, center = Offset(x + 6f, topY + 2f))
            }
            // Floating crowd shout text burst!
            if (cheerIntensity > 0.25f && kotlin.math.abs(idx) % 7 == 0) {
                val shout = if (!cheerText.isNullOrBlank() && kotlin.math.abs(idx) % 14 == 0) cheerText else cheerWords[kotlin.math.abs(idx) % cheerWords.size]
                signPaint.textSize = 11f + cheerIntensity * 4f
                signPaint.color = android.graphics.Color.parseColor("#FDE047")
                drawContext.canvas.nativeCanvas.drawText(shout, x + 6f, topY - 18f - cheerIntensity * 12f, signPaint)
                signPaint.color = android.graphics.Color.parseColor("#FFF8E1")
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
            ParticleType.WATER_SPRAY -> Color(0xFF7DD3FC).copy(alpha = alpha * 0.45f)
            ParticleType.BLOW_SMOKE -> Color(0xFFE2E8F0).copy(alpha = alpha * 0.78f)
        }
        drawCircle(color = c, radius = p.size * scale * 0.65f, center = Offset(sx, sy))
    }
}

private fun DrawScope.drawRainOverlay(w: Float, h: Float, sidewalkY: Float, t: Float) {
    // Wet glossy sheen over asphalt
    drawRect(
        color = Color(0x1C38BDF8),
        topLeft = Offset(0f, sidewalkY),
        size = Size(w, h - sidewalkY),
    )
    val dropCount = 72
    for (i in 0 until dropCount) {
        val xBase = ((i * 89f + t * 420f) % (w + 160f)) - 80f
        val yBase = ((i * 61f + t * 1150f) % (h + 80f)) - 40f
        drawLine(
            color = Color(0x55BAE6FD),
            start = Offset(xBase, yBase),
            end = Offset(xBase - 14f, yBase + 28f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawFogOverlay(w: Float, h: Float, horizonY: Float, camMeters: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x55CBD5E1), Color(0x99E2E8F0), Color(0x33CBD5E1)),
            startY = horizonY - 90f,
            endY = h,
        ),
        topLeft = Offset(0f, horizonY - 90f),
        size = Size(w, h - horizonY + 90f),
    )
    // Rolling soft mist banks
    for (i in 0 until 6) {
        val mx = (((i * 290f - camMeters * 18f) % (w + 360f)) + (w + 360f)) % (w + 360f) - 180f
        val my = horizonY - 12f + (i % 3) * 42f
        drawOval(
            color = Color(0x33F1F5F9),
            topLeft = Offset(mx, my),
            size = Size(280f, 70f),
        )
    }
}

private fun DrawScope.drawPoliceObstacles(
    chase: PoliceChaseState,
    playerDistM: Float,
    anchorX: Float,
    pixelsPerMeter: Float,
    lane0Y: Float,
    lane1Y: Float,
    scale: Float,
) {
    for (obs in chase.obstacles) {
        if (obs.hit) continue
        val ox = anchorX + (obs.xMeters - playerDistM) * pixelsPerMeter
        if (ox < -80f || ox > size.width + 100f) continue
        val oy = if (obs.lane == 0) lane0Y else lane1Y
        when (obs.kind) {
            0 -> { // Orange traffic cone
                val p = Path().apply {
                    moveTo(ox, oy - 24f * scale)
                    lineTo(ox - 10f * scale, oy + 2f)
                    lineTo(ox + 10f * scale, oy + 2f)
                    close()
                }
                drawPath(p, Color(0xFFFF6D00))
                drawLine(Color.White, Offset(ox - 4f * scale, oy - 10f * scale), Offset(ox + 4f * scale, oy - 10f * scale), strokeWidth = 3f)
            }
            1 -> { // Police barricade
                drawRoundRect(
                    color = Color(0xFFDC2626),
                    topLeft = Offset(ox - 18f * scale, oy - 24f * scale),
                    size = Size(36f * scale, 18f * scale),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawLine(Color.White, Offset(ox - 14f * scale, oy - 15f * scale), Offset(ox + 14f * scale, oy - 15f * scale), strokeWidth = 4f)
            }
            else -> { // Road pothole
                drawOval(
                    color = Color(0xCC020617),
                    topLeft = Offset(ox - 20f * scale, oy - 5f * scale),
                    size = Size(40f * scale, 12f * scale),
                )
                drawOval(
                    color = Color(0x66475569),
                    topLeft = Offset(ox - 20f * scale, oy - 5f * scale),
                    size = Size(40f * scale, 12f * scale),
                    style = Stroke(width = 2f),
                )
            }
        }
    }
}

private fun DrawScope.drawPoliceCar(cx: Float, groundY: Float, scale: Float, sirenPhase: Float) {
    val redOn = sin(sirenPhase * 14f) >= 0f
    // Siren glow spilling over asphalt
    drawCircle(
        color = (if (redOn) Color(0xFFEF4444) else Color(0xFF3B82F6)).copy(alpha = 0.34f),
        radius = 85f * scale,
        center = Offset(cx, groundY - 46f * scale),
    )
    withTransform({
        translate(left = cx, top = groundY)
        scale(scale, scale, Offset.Zero)
    }) {
        // Car body
        drawRoundRect(Color(0xFF0F172A), Offset(-78f, -34f), Size(154f, 26f), CornerRadius(8f, 8f))
        drawRoundRect(Color(0xFFE2E8F0), Offset(-48f, -54f), Size(86f, 26f), CornerRadius(10f, 10f))
        drawRect(Color(0xFF2563EB), Offset(-76f, -24f), Size(150f, 5f))
        // Windows
        drawRoundRect(Color(0xFF1E293B), Offset(-38f, -49f), Size(66f, 16f), CornerRadius(5f, 5f))
        // Flashing roof lightbar
        drawRoundRect(
            color = if (redOn) Color(0xFFFF2244) else Color(0xFF60A5FA),
            topLeft = Offset(-12f, -63f),
            size = Size(24f, 9f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        // Wheels
        drawCircle(Color(0xFF020617), radius = 14f, center = Offset(-46f, -8f))
        drawCircle(Color(0xFFCBD5E1), radius = 6f, center = Offset(-46f, -8f))
        drawCircle(Color(0xFF020617), radius = 14f, center = Offset(46f, -8f))
        drawCircle(Color(0xFFCBD5E1), radius = 6f, center = Offset(46f, -8f))
        // Headlight
        drawLine(Color(0xFFFEF08A), Offset(76f, -22f), Offset(180f, -14f), strokeWidth = 18f, cap = StrokeCap.Round, alpha = 0.22f)
    }
}

/**
 * Renders scenic backgrounds for Photo Mode (Garasi, Jalan Malam, Sirkuit, Pantai).
 */
fun DrawScope.drawPhotoBackground(bg: PhotoBackground, w: Float, h: Float) {
    val horizonY = h * 0.56f
    val groundY = h * 0.78f
    when (bg) {
        PhotoBackground.GARAGE -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF0A101D), Color(0xFF151F33), Color(0xFF0B0E17))),
                size = Size(w, h),
            )
            // Workshop tile grid wall
            for (x in 0..16) {
                drawLine(Color(0x16475569), Offset(w * x / 16f, 0f), Offset(w * x / 16f, groundY), strokeWidth = 1f)
            }
            for (y in 0..6) {
                drawLine(Color(0x16475569), Offset(0f, groundY * y / 6f), Offset(w, groundY * y / 6f), strokeWidth = 1f)
            }
            // Overhead softbox LED ceiling lights
            drawRoundRect(Color(0x3338BDF8), Offset(w * 0.18f, h * 0.08f), Size(w * 0.24f, 12f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0x33FFB020), Offset(w * 0.58f, h * 0.08f), Size(w * 0.24f, 12f), CornerRadius(6f, 6f))
            drawOval(
                brush = Brush.radialGradient(listOf(Color(0x4438BDF8), Color.Transparent)),
                topLeft = Offset(w * 0.22f, groundY - 120f),
                size = Size(w * 0.56f, 180f),
            )
            // Polished concrete floor
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1B2333), Color(0xFF0C101A))),
                topLeft = Offset(0f, groundY - 26f),
                size = Size(w, h - groundY + 26f),
            )
        }
        PhotoBackground.NIGHT_STREET -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF070A16), Color(0xFF17203A))),
                size = Size(w, horizonY),
            )
            drawCircle(Color(0x28FEF08A), radius = h * 0.14f, center = Offset(w * 0.78f, h * 0.20f))
            drawCircle(Color(0xFFFEF3C7), radius = h * 0.055f, center = Offset(w * 0.78f, h * 0.20f))
            drawWarungs(w, horizonY, groundY - 20f, 120f)
            drawStreetLamps(w, horizonY, groundY - 20f, 90f)
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF19202F), Color(0xFF0A0D15))),
                topLeft = Offset(0f, groundY - 22f),
                size = Size(w, h - groundY + 22f),
            )
        }
        PhotoBackground.CIRCUIT -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF0B1424), Color(0xFF1E293B))),
                size = Size(w, horizonY),
            )
            // Floodlight towers
            listOf(0.16f, 0.50f, 0.84f).forEach { frac ->
                val lx = w * frac
                drawRect(Color(0xFF334155), Offset(lx - 3f, h * 0.12f), Size(6f, horizonY - h * 0.12f))
                drawRoundRect(Color(0xFFE0F2FE), Offset(lx - 22f, h * 0.09f), Size(44f, 12f), CornerRadius(3f, 3f))
                drawCircle(Color(0x26BAE6FD), radius = h * 0.20f, center = Offset(lx, h * 0.12f))
            }
            // Grandstand blocks
            drawRect(Color(0xFF111827), Offset(0f, horizonY - 36f), Size(w, 36f))
            // Red-white FIA rumble curb
            val seg = 48f
            var cx = 0f
            var i = 0
            while (cx < w + seg) {
                drawRect(if (i % 2 == 0) Color(0xFFDC2626) else Color(0xFFF8FAFC), Offset(cx, groundY - 28f), Size(seg, 12f))
                cx += seg
                i++
            }
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF202736), Color(0xFF0F141F))),
                topLeft = Offset(0f, groundY - 16f),
                size = Size(w, h - groundY + 16f),
            )
        }
        PhotoBackground.BEACH -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF2A1845), Color(0xFFD946EF), Color(0xFFFB923C), Color(0xFFFDE047))),
                size = Size(w, horizonY + 14f),
            )
            // Setting sun on ocean horizon
            drawCircle(Color(0x55FEF08A), radius = h * 0.18f, center = Offset(w * 0.50f, horizonY - 12f))
            drawCircle(Color(0xFFFFEDD5), radius = h * 0.095f, center = Offset(w * 0.50f, horizonY - 8f))
            // Ocean band
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0E7490))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, groundY - horizonY - 10f),
            )
            // Sun reflection shimmer lines
            for (k in 0..5) {
                val rw = 120f - k * 14f
                drawRect(Color(0x44FEF08A), Offset(w * 0.5f - rw * 0.5f, horizonY + 10f + k * 12f), Size(rw, 4f))
            }
            // Coastal asphalt / sandy boardwalk
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF18202F))),
                topLeft = Offset(0f, groundY - 20f),
                size = Size(w, h - groundY + 20f),
            )
        }
    }
}
