package com.lettuce.gillamobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.isActive
import kotlin.math.*

private val Ink = Color(0xFF101820)
private val Mint = Color(0xFF8EF0B0)
private val Muted = Color(0xFFB7C5C0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (
            android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        setContent { GillaMobileApp() }
    }
}

private data class StickState(val x: Float = 0f, val y: Float = 0f, val active: Boolean = false)
private data class Obstacle(val x: Float, val z: Float, val width: Float, val height: Float, val depth: Float)

@Composable
private fun GillaMobileApp() {
    var started by remember { mutableStateOf(false) }
    var left by remember { mutableStateOf(StickState()) }
    var right by remember { mutableStateOf(StickState()) }
    var playerX by remember { mutableFloatStateOf(0f) }
    var playerZ by remember { mutableFloatStateOf(0f) }
    var velocityX by remember { mutableFloatStateOf(0f) }
    var velocityZ by remember { mutableFloatStateOf(0f) }
    var verticalVelocity by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableFloatStateOf(0f) }
    var score by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }

    val obstacles = remember {
        listOf(
            Obstacle(-2.8f, 7.0f, 1.4f, 2.8f, 1.0f),
            Obstacle(2.7f, 9.0f, 1.6f, 3.4f, 1.0f),
            Obstacle(0f, 15f, 3.2f, 1.4f, 1.0f),
            Obstacle(-4.4f, 19f, 1.2f, 4.2f, 1.0f),
            Obstacle(4.2f, 23f, 1.2f, 4.2f, 1.0f)
        )
    }

    LaunchedEffect(started, paused) {
        var previous = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (previous != 0L && started && !paused) {
                    val dt = ((now - previous) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    val inputX = (left.x + right.x) * 0.5f
                    val inputY = (left.y + right.y) * 0.5f
                    val activeHands = (if (left.active) 1 else 0) + (if (right.active) 1 else 0)

                    // Hand-push locomotion: while a hand is planted, pushing it away
                    // from the body moves the player in the opposite direction.
                    if (left.active) {
                        velocityX += -left.x * 7.8f * dt
                        velocityZ += left.y * 7.8f * dt
                    }
                    if (right.active) {
                        velocityX += -right.x * 7.8f * dt
                        velocityZ += right.y * 7.8f * dt
                    }
                    if (activeHands == 0) {
                        velocityX *= exp(-2.8f * dt)
                        velocityZ *= exp(-1.35f * dt)
                    } else {
                        velocityX *= exp(-0.42f * dt)
                        velocityZ *= exp(-0.28f * dt)
                    }

                    // Keep the play space bounded and give walls a springy response.
                    playerX += velocityX * dt
                    playerZ += velocityZ * dt
                    if (playerX < -7f || playerX > 7f) {
                        playerX = playerX.coerceIn(-7f, 7f)
                        velocityX *= -0.34f
                    }
                    if (playerZ < -3f) {
                        playerZ = -3f
                        velocityZ = max(0f, velocityZ) * 0.2f
                    }
                    if (playerZ > 30f) {
                        playerZ = 0f
                        score += 1
                    }

                    // Simple jump impulse from a quick two-hand downward push.
                    if (left.active && right.active && left.y > 0.72f && right.y > 0.72f && height <= 0.001f) {
                        verticalVelocity = 6.2f
                    }
                    verticalVelocity -= 15.5f * dt
                    height = (height + verticalVelocity * dt).coerceAtLeast(0f)
                    if (height == 0f) verticalVelocity = 0f

                    // Basic obstacle collision in the horizontal play plane.
                    obstacles.forEach { wall ->
                        val nearZ = (playerZ - wall.z).absoluteValue < wall.depth + 0.45f
                        val nearX = (playerX - wall.x).absoluteValue < wall.width / 2f + 0.35f
                        if (nearZ && nearX) {
                            val pushLeft = playerX < wall.x
                            playerX = if (pushLeft) wall.x - wall.width / 2f - 0.36f else wall.x + wall.width / 2f + 0.36f
                            velocityX *= -0.28f
                        }
                    }
                }
                previous = now
            }
        }
    }

    BackHandler(enabled = started) { paused = !paused }

    Box(Modifier.fillMaxSize().background(Ink)) {
        if (!started) {
            StartScreen(onStart = { started = true; paused = false })
        } else {
            GameScene(
                playerX = playerX,
                playerZ = playerZ,
                height = height,
                left = left,
                right = right,
                score = score,
                paused = paused,
                onPause = { paused = !paused },
                onLeft = { left = it },
                onRight = { right = it },
                obstacles = obstacles
            )
        }
    }
}

@Composable
private fun StartScreen(onStart: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF203C36), Ink)))) {
        Column(
            Modifier.align(Alignment.Center).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("TOTALLY NOT FAKE", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("GILLA MOBILE", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black)
            Text("TWO HANDS. ONE BIG PROBLEM.", color = Mint, fontSize = 12.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(12.dp))
            Text("Move both hands to push yourself around.\nLet go to coast. Push down with both hands to jump.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
            Button(onClick = onStart, colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink), shape = RoundedCornerShape(18.dp)) {
                Text("PLAY", fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 32.dp, vertical = 5.dp))
            }
            Text("Prototype build 0.1.0 · Offline single-player", color = Color(0xFF72817B), fontSize = 10.sp)
        }
    }
}

@Composable
private fun GameScene(
    playerX: Float, playerZ: Float, height: Float,
    left: StickState, right: StickState, score: Int, paused: Boolean,
    onPause: () -> Unit, onLeft: (StickState) -> Unit, onRight: (StickState) -> Unit,
    obstacles: List<Obstacle>
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF527C70), Color(0xFFB0C6A0), Color(0xFF354B43)), 0f, h))
            // Distant hills and horizon.
            drawOval(Color(0xFF36584D), Offset(-w * .12f, h * .28f), Size(w * .58f, h * .28f))
            drawOval(Color(0xFF426B58), Offset(w * .48f, h * .27f), Size(w * .72f, h * .30f))
            val horizon = h * .47f - height * 18f
            drawRect(Color(0xFF596B4A), Offset(0f, horizon), Size(w, h - horizon))
            // Perspective floor grid.
            for (i in 0..14) {
                val t = i / 14f
                val y = horizon + (h - horizon) * t * t
                drawLine(Color(0x447E9A70), Offset(0f, y), Offset(w, y), 1.5f)
            }
            for (i in -8..8) {
                val bottomX = w / 2f + i * w * .105f
                val topX = w / 2f + (i * w * .025f)
                drawLine(Color(0x447E9A70), Offset(topX, horizon), Offset(bottomX, h), 1.2f)
            }
            // Render simple obstacles with perspective scaling.
            obstacles.forEach { obstacle ->
                val relativeZ = (obstacle.z - playerZ).coerceAtLeast(1.5f)
                val scale = (4.5f / relativeZ).coerceIn(.12f, 1.5f)
                val cx = w / 2f + (obstacle.x - playerX) * w * .075f * scale
                val baseY = horizon + h * .50f * scale
                val bw = obstacle.width * w * .075f * scale
                val bh = obstacle.height * h * .12f * scale
                drawRoundRect(Color(0xFF34463E), Offset(cx - bw / 2f + 7f, baseY - bh + 7f), Size(bw, bh), androidx.compose.ui.geometry.CornerRadius(10f * scale))
                drawRoundRect(Color(0xFF8C9C78), Offset(cx - bw / 2f, baseY - bh), Size(bw, bh), androidx.compose.ui.geometry.CornerRadius(10f * scale))
                drawRect(Color(0xFFB6C59A), Offset(cx - bw / 2f, baseY - bh), Size(bw, 5f * scale))
            }
            // Arms and hands are drawn in screen space; their offset follows each joystick.
            val handBaseY = h * .79f - height * 17f
            fun drawHand(isLeft: Boolean, stick: StickState) {
                val baseX = if (isLeft) w * .22f else w * .78f
                val side = if (isLeft) -1f else 1f
                val handX = baseX + stick.x * w * .105f
                val handY = handBaseY + stick.y * h * .095f
                val shoulder = Offset(w * (if (isLeft) .34f else .66f), h * .98f)
                drawLine(Color(0xFF4E6E5B), shoulder, Offset(handX, handY), strokeWidth = w * .045f, cap = StrokeCap.Round)
                drawCircle(Color(0xFFB9D6A1), 24f, Offset(handX, handY))
                drawCircle(Color(0xFF314B3D), 24f, Offset(handX, handY), style = Stroke(3f))
                drawCircle(Color.White.copy(alpha = .45f), 5f, Offset(handX - side * 7f, handY - 8f))
            }
            drawHand(true, left)
            drawHand(false, right)
        }

        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column {
                Text("GILLA MOBILE", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.5.sp)
                Text("DISTANCE  ${playerZ.toInt().coerceAtLeast(0)}m   ·   CHECKPOINTS $score", color = Muted, fontSize = 10.sp)
            }
            TextButton(onClick = onPause) {
                Text(if (paused) "RESUME" else "PAUSE", color = Mint, fontWeight = FontWeight.Bold)
            }
        }

        Joystick(Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 20.dp), "LEFT HAND", left, onLeft)
        Joystick(Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 20.dp), "RIGHT HAND", right, onRight)

        if (paused) {
            Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("PAUSED", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Button(onClick = onPause, colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink)) { Text("CONTINUE") }
                }
            }
        }
    }
}

@Composable
private fun Joystick(modifier: Modifier, label: String, state: StickState, onChange: (StickState) -> Unit) {
    var center by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.width(142.dp).height(142.dp), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { point ->
                        center = Offset(size.width / 2f, size.height / 2f)
                        val dx = (point.x - center.x) / (size.width * .34f)
                        val dy = (point.y - center.y) / (size.height * .34f)
                        val length = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                        onChange(StickState(dx / length, dy / length, true))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val dx = (change.position.x - size.width / 2f) / (size.width * .34f)
                        val dy = (change.position.y - size.height / 2f) / (size.height * .34f)
                        val length = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                        onChange(StickState(dx / length, dy / length, true))
                    },
                    onDragEnd = { onChange(StickState()) },
                    onDragCancel = { onChange(StickState()) }
                )
            }
        ) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color(0x66506058), size.width * .46f, c)
            drawCircle(Color(0xAAE3F0D9), size.width * .46f, c, style = Stroke(3f))
            val knob = Offset(c.x + state.x * size.width * .29f, c.y + state.y * size.height * .29f)
            drawCircle(Mint.copy(alpha = .25f), size.width * .20f, knob)
            drawCircle(Mint, size.width * .14f, knob)
            drawCircle(Color.White.copy(alpha = .65f), size.width * .14f, knob, style = Stroke(2f))
        }
        Text(label, Modifier.align(Alignment.BottomCenter).offset(y = 20.dp), color = Color.White.copy(alpha = .85f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
