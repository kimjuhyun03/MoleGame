package com.example.molegame

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private const val GAME_SECONDS = 30
private const val BOARD_SIZE = 3
private const val TAG = "MoleGame"
private val Ink = Color(0xFF29451F)
private val Cream = Color(0xFFFFF8DC)
private val Forest = Color(0xFF356A36)
private val FakeMoleTint = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.32f, 0.14f, 0.14f, 0f, 34f,
            0.12f, 0.38f, 0.13f, 0f, 12f,
            0.46f, 0.19f, 0.24f, 0f, 39f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private enum class GamePhase {
    Ready, Running, Paused, Finished
}

private data class Mole(val position: Int, val fake: Boolean, val caught: Boolean = false)

@Composable
fun GameScreen(modifier: Modifier = Modifier) {
    var score by remember { mutableStateOf(0) }
    var timeLeft by remember { mutableStateOf(GAME_SECONDS) }
    var moles by remember { mutableStateOf(emptyList<Mole>()) }
    var phase by remember { mutableStateOf(GamePhase.Ready) }
    var runVersion by remember { mutableStateOf(0) }

    val currentRun = runVersion

    LaunchedEffect(phase, currentRun) {
        if (phase == GamePhase.Running && runVersion == currentRun) {
            Log.d(TAG, "TIMER_START run=$currentRun time=$timeLeft")
            try {
                while (phase == GamePhase.Running && runVersion == currentRun && timeLeft > 0) {
                    delay(1000L)
                    if (phase != GamePhase.Running || runVersion != currentRun) break
                    timeLeft--
                    Log.d(TAG, "TIMER_TICK run=$currentRun time=$timeLeft")
                    if (timeLeft == 0) {
                        moles = emptyList()
                        phase = GamePhase.Finished
                        Log.d(TAG, "GAME_OVER score=$score")
                    }
                }
            } catch (e: CancellationException) {
                Log.d(TAG, "TIMER_CANCEL run=$currentRun phase=$phase time=$timeLeft")
                throw e
            } finally {
                Log.d(TAG, "TIMER_END run=$currentRun phase=$phase time=$timeLeft")
            }
        }
    }

    LaunchedEffect(phase, currentRun) {
        if (phase == GamePhase.Running && runVersion == currentRun) {
            Log.d(TAG, "SPAWN_START run=$currentRun time=$timeLeft")
            try {
                var delayMs = if (moles.isEmpty()) 0L else (500L..1500L).random()
                while (phase == GamePhase.Running && runVersion == currentRun) {
                    delay(delayMs)
                    if (phase != GamePhase.Running || runVersion != currentRun) break
                    moles = nextMoles(moles)
                    val positions = moles.map { it.position }
                    val fakePositions = moles.filter { it.fake }.map { it.position }
                    Log.d(TAG, "SPAWN_UPDATE run=$currentRun delayMs=$delayMs positions=$positions fake=$fakePositions")
                    delayMs = (500L..1500L).random()
                }
            } catch (e: CancellationException) {
                Log.d(TAG, "SPAWN_CANCEL run=$currentRun phase=$phase")
                throw e
            } finally {
                Log.d(TAG, "SPAWN_END run=$currentRun phase=$phase")
            }
        }
    }

    val message = when (phase) {
        GamePhase.Ready -> "시작 버튼을 눌러 주세요."
        GamePhase.Running -> if (moles.any { !it.caught }) {
            "진짜 두더지를 찾아 누르세요!"
        } else {
            "다음 두더지를 기다리세요."
        }
        GamePhase.Paused -> "일시정지 중입니다."
        GamePhase.Finished -> "게임 종료! 최종 점수: ${score}점"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.game_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "두더지 잡기",
                    color = Ink,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "30초 동안 두더지를 잡아 보세요.",
                    color = Ink,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            ScoreBoard(score = score, timeLeft = timeLeft)

            Box(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .background(Cream.copy(alpha = 0.92f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(message, color = Ink, fontSize = 15.sp, textAlign = TextAlign.Center)
            }

            GameBoard(
                moles = moles,
                running = phase == GamePhase.Running,
                onMoleClick = { mole ->
                    if (phase == GamePhase.Running && runVersion == currentRun &&
                        moles.any { it === mole && !it.caught }
                    ) {
                        val delta = if (mole.fake) -1 else 1
                        score += delta
                        moles = moles.map { if (it === mole) it.copy(caught = true) else it }
                        Log.d(TAG, "HIT run=$currentRun position=${mole.position} fake=${mole.fake} delta=$delta score=$score")
                    }
                },
                modifier = Modifier.weight(1f).widthIn(max = 440.dp).fillMaxWidth()
            )

            GameControls(
                phase = phase,
                onMainClick = {
                    when (phase) {
                        GamePhase.Ready, GamePhase.Finished -> {
                            score = 0
                            timeLeft = GAME_SECONDS
                            moles = emptyList()
                            runVersion++
                            phase = GamePhase.Running
                            Log.d(TAG, "START run=$runVersion")
                        }
                        GamePhase.Running -> {
                            phase = GamePhase.Paused
                            Log.d(TAG, "PAUSE time=$timeLeft")
                        }
                        GamePhase.Paused -> {
                            runVersion++
                            phase = GamePhase.Running
                            Log.d(TAG, "RESUME run=$runVersion time=$timeLeft")
                        }
                    }
                },
                onReset = {
                    phase = GamePhase.Ready
                    runVersion++
                    score = 0
                    timeLeft = GAME_SECONDS
                    moles = emptyList()
                    Log.d(TAG, "RESET")
                }
            )
            Text(
                text = "진짜 +1점 · 가짜 −1점 · 빈 칸 0점",
                color = Ink,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Cream.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

private fun nextMoles(previous: List<Mole>): List<Mole> {
    val count = if ((0..99).random() < 70) 1 else 2
    val previousPositions = previous.map { it.position }
    return (0 until BOARD_SIZE * BOARD_SIZE)
        .filterNot { it in previousPositions }
        .shuffled()
        .take(count)
        .map { Mole(position = it, fake = (0..99).random() < 20) }
}

@Composable
private fun ScoreBoard(score: Int, timeLeft: Int) {
    Row(
        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScorePanel("점수", "$score", Modifier.weight(1f))
        ScorePanel("남은 시간", "${timeLeft}초", Modifier.weight(1f))
    }
}

@Composable
private fun ScorePanel(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Cream, RoundedCornerShape(20.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Ink, fontSize = 14.sp)
        Text(value, color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GameBoard(
    moles: List<Mole>,
    running: Boolean,
    onMoleClick: (Mole) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (row in 0 until BOARD_SIZE) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (column in 0 until BOARD_SIZE) {
                    val position = row * BOARD_SIZE + column
                    val mole = moles.firstOrNull { running && it.position == position && !it.caught }
                    MoleButton(
                        position = position,
                        mole = mole,
                        enabled = running,
                        onClick = { if (mole != null) onMoleClick(mole) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun MoleButton(
    position: Int,
    mole: Mole?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        )
    ) {
        val fake = mole?.fake == true
        val painter = painterResource(if (mole != null) R.drawable.mole else R.drawable.empty_hole)
        val label = when {
            mole == null -> "빈 구멍"
            mole.fake -> "가짜 두더지"
            else -> "진짜 두더지"
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painter,
                contentDescription = "${position + 1}번 칸: $label",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
            if (fake) {
                FakeMoleAppearance(painter, Modifier.matchParentSize())
            }
        }
    }
}

@Composable
private fun FakeMoleAppearance(painter: Painter, modifier: Modifier) {
    Canvas(modifier) {
        val imageWidth = 512f
        val imageHeight = 400f
        val scaleFactor = minOf(size.width / imageWidth, size.height / imageHeight)
        val eyeColor = Color(0xFFB5FFEB)

        withTransform({
            translate(
                (size.width - imageWidth * scaleFactor) / 2f,
                (size.height - imageHeight * scaleFactor) / 2f
            )
            scale(scaleFactor, scaleFactor, pivot = Offset.Zero)
        }) {
            val moleBody = Path().apply {
                moveTo(251f, 35f)
                cubicTo(176f, 35f, 114f, 102f, 114f, 185f)
                cubicTo(114f, 195f, 116f, 205f, 118f, 215f)
                cubicTo(114f, 228f, 111f, 241f, 109f, 254f)
                lineTo(120f, 260f)
                cubicTo(121f, 279f, 132f, 294f, 148f, 292f)
                cubicTo(157f, 298f, 173f, 300f, 181f, 291f)
                cubicTo(196f, 298f, 209f, 286f, 214f, 276f)
                cubicTo(235f, 264f, 255f, 272f, 271f, 282f)
                lineTo(288f, 275f)
                cubicTo(293f, 287f, 303f, 295f, 319f, 290f)
                cubicTo(328f, 299f, 341f, 299f, 350f, 292f)
                cubicTo(367f, 294f, 378f, 280f, 381f, 261f)
                lineTo(393f, 254f)
                cubicTo(390f, 241f, 385f, 227f, 383f, 219f)
                cubicTo(386f, 207f, 388f, 194f, 388f, 182f)
                cubicTo(388f, 105f, 332f, 35f, 251f, 35f)
                close()
            }
            clipPath(moleBody) {
                with(painter) {
                    draw(size = Size(imageWidth, imageHeight), colorFilter = FakeMoleTint)
                }
            }
            drawPath(
                path = Path().apply {
                    moveTo(157f, 94f)
                    lineTo(355f, 94f)
                    lineTo(332f, 151f)
                    lineTo(180f, 151f)
                    close()
                },
                color = Color(0xFF241636)
            )
            drawPath(
                path = Path().apply {
                    moveTo(176f, 106f)
                    lineTo(234f, 118f)
                    lineTo(226f, 133f)
                    lineTo(186f, 125f)
                    close()
                    moveTo(278f, 118f)
                    lineTo(336f, 106f)
                    lineTo(326f, 125f)
                    lineTo(286f, 133f)
                    close()
                },
                color = eyeColor
            )
            drawPath(
                path = Path().apply {
                    moveTo(258f, 47f)
                    lineTo(279f, 47f)
                    lineTo(263f, 63f)
                    lineTo(279f, 63f)
                    lineTo(239f, 89f)
                    lineTo(249f, 70f)
                    lineTo(235f, 70f)
                    close()
                },
                color = eyeColor
            )
        }
    }
}

@Composable
private fun GameControls(
    phase: GamePhase,
    onMainClick: () -> Unit,
    onReset: () -> Unit
) {
    val label = when (phase) {
        GamePhase.Ready -> "시작"
        GamePhase.Running -> "일시정지"
        GamePhase.Paused -> "계속"
        GamePhase.Finished -> "다시 시작"
    }
    Row(
        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onMainClick,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = Color.White)
        ) {
            Text(label, fontSize = 16.sp)
        }
        Button(
            onClick = onReset,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            enabled = phase != GamePhase.Ready,
            colors = ButtonDefaults.buttonColors(
                containerColor = Cream,
                contentColor = Ink,
                disabledContainerColor = Cream.copy(alpha = 0.65f),
                disabledContentColor = Ink.copy(alpha = 0.6f)
            )
        ) {
            Text("초기화", fontSize = 16.sp)
        }
    }
}
