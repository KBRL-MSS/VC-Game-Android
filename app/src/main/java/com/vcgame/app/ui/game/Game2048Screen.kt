package com.vcgame.app.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.abs
import kotlin.random.Random

data class Game2048State(
    val grid: List<List<Int>> = List(4) { List(4) { 0 } },
    val score: Int = 0,
    val isGameOver: Boolean = false,
    val isWin: Boolean = false
)

class Game2048ViewModel : ViewModel() {
    private val _state = mutableStateOf(Game2048State())
    val state: State<Game2048State> = _state

    init {
        resetGame()
    }

    fun resetGame() {
        val grid = MutableList(4) { MutableList(4) { 0 } }
        addRandomTile(grid)
        addRandomTile(grid)
        _state.value = Game2048State(grid = grid.map { it.toList() })
    }

    private fun addRandomTile(grid: MutableList<MutableList<Int>>) {
        val emptyCells = mutableListOf<Pair<Int, Int>>()
        for (r in 0..3) {
            for (c in 0..3) {
                if (grid[r][c] == 0) emptyCells.add(r to c)
            }
        }
        if (emptyCells.isNotEmpty()) {
            val (r, c) = emptyCells[Random.nextInt(emptyCells.size)]
            grid[r][c] = if (Random.nextFloat() < 0.9f) 2 else 4
        }
    }

    fun onSwipe(direction: Direction) {
        if (_state.value.isGameOver) return

        val currentGrid = _state.value.grid.map { it.toMutableList() }.toMutableList()
        val (newGrid, points) = move(currentGrid, direction)

        if (newGrid != _state.value.grid) {
            val finalGrid = newGrid.map { it.toMutableList() }.toMutableList()
            addRandomTile(finalGrid)
            val isGameOver = checkGameOver(finalGrid)
            val isWin = finalGrid.any { row -> row.any { it == 2048 } }
            _state.value = _state.value.copy(
                grid = finalGrid.map { it.toList() },
                score = _state.value.score + points,
                isGameOver = isGameOver,
                isWin = isWin
            )
        }
    }

    private fun move(grid: List<MutableList<Int>>, direction: Direction): Pair<List<List<Int>>, Int> {
        var scoreGain = 0
        val newGrid = MutableList(4) { MutableList(4) { 0 } }

        when (direction) {
            Direction.LEFT -> {
                for (r in 0..3) {
                    val row = grid[r].filter { it != 0 }.toMutableList()
                    val mergedRow = mutableListOf<Int>()
                    var i = 0
                    while (i < row.size) {
                        if (i + 1 < row.size && row[i] == row[i + 1]) {
                            val valMerged = row[i] * 2
                            mergedRow.add(valMerged)
                            scoreGain += valMerged
                            i += 2
                        } else {
                            mergedRow.add(row[i])
                            i++
                        }
                    }
                    for (c in 0..3) {
                        if (c < mergedRow.size) newGrid[r][c] = mergedRow[c]
                    }
                }
            }
            Direction.RIGHT -> {
                for (r in 0..3) {
                    val row = grid[r].filter { it != 0 }.reversed().toMutableList()
                    val mergedRow = mutableListOf<Int>()
                    var i = 0
                    while (i < row.size) {
                        if (i + 1 < row.size && row[i] == row[i + 1]) {
                            val valMerged = row[i] * 2
                            mergedRow.add(valMerged)
                            scoreGain += valMerged
                            i += 2
                        } else {
                            mergedRow.add(row[i])
                            i++
                        }
                    }
                    for (c in 0..3) {
                        if (c < mergedRow.size) newGrid[r][3 - c] = mergedRow[c]
                    }
                }
            }
            Direction.UP -> {
                for (c in 0..3) {
                    val col = (0..3).map { grid[it][c] }.filter { it != 0 }.toMutableList()
                    val mergedCol = mutableListOf<Int>()
                    var i = 0
                    while (i < col.size) {
                        if (i + 1 < col.size && col[i] == col[i + 1]) {
                            val valMerged = col[i] * 2
                            mergedCol.add(valMerged)
                            scoreGain += valMerged
                            i += 2
                        } else {
                            mergedCol.add(col[i])
                            i++
                        }
                    }
                    for (r in 0..3) {
                        if (r < mergedCol.size) newGrid[r][c] = mergedCol[r]
                    }
                }
            }
            Direction.DOWN -> {
                for (c in 0..3) {
                    val col = (0..3).map { grid[it][c] }.filter { it != 0 }.reversed().toMutableList()
                    val mergedCol = mutableListOf<Int>()
                    var i = 0
                    while (i < col.size) {
                        if (i + 1 < col.size && col[i] == col[i + 1]) {
                            val valMerged = col[i] * 2
                            mergedCol.add(valMerged)
                            scoreGain += valMerged
                            i += 2
                        } else {
                            mergedCol.add(col[i])
                            i++
                        }
                    }
                    for (r in 0..3) {
                        if (r < mergedCol.size) newGrid[3 - r][c] = mergedCol[r]
                    }
                }
            }
        }
        return newGrid.map { it.toList() } to scoreGain
    }

    private fun checkGameOver(grid: List<List<Int>>): Boolean {
        if (grid.any { row -> row.any { it == 0 } }) return false
        for (r in 0..3) {
            for (c in 0..3) {
                if (c + 1 < 4 && grid[r][c] == grid[r][c + 1]) return false
                if (r + 1 < 4 && grid[r][c] == grid[r + 1][c]) return false
            }
        }
        return true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Game2048Screen(onBack: () -> Unit) {
    val viewModel: Game2048ViewModel = viewModel()
    val state by viewModel.state

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("2048") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.resetGame() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Score: ${state.score}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFBBADA0))
                    .padding(8.dp)
                    .pointerInput(Unit) {
                        var totalDrag = Offset.Zero
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                totalDrag += dragAmount
                            },
                            onDragEnd = {
                                val dx = totalDrag.x
                                val dy = totalDrag.y
                                if (abs(dx) > abs(dy)) {
                                    if (dx > 50) viewModel.onSwipe(Direction.RIGHT)
                                    else if (dx < -50) viewModel.onSwipe(Direction.LEFT)
                                } else {
                                    if (dy > 50) viewModel.onSwipe(Direction.DOWN)
                                    else if (dy < -50) viewModel.onSwipe(Direction.UP)
                                }
                                totalDrag = Offset.Zero
                            },
                            onDragCancel = {
                                totalDrag = Offset.Zero
                            }
                        )
                    },
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    for (r in 0..3) {
                        Row(modifier = Modifier.weight(1f)) {
                            for (c in 0..3) {
                                TileCell(
                                    value = state.grid[r][c],
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                
                if (state.isGameOver || state.isWin) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (state.isWin) "YOU WIN!" else "GAME OVER",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (state.isWin) Color(0xFF776E65) else Color.Red
                            )
                            Button(onClick = { viewModel.resetGame() }) {
                                Text("New Game")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.onSwipe(Direction.LEFT) }) { Text("←") }
                Column {
                    Button(onClick = { viewModel.onSwipe(Direction.UP) }) { Text("↑") }
                    Button(onClick = { viewModel.onSwipe(Direction.DOWN) }) { Text("↓") }
                }
                Button(onClick = { viewModel.onSwipe(Direction.RIGHT) }) { Text("→") }
            }
        }
    }
}

@Composable
fun TileCell(value: Int, modifier: Modifier = Modifier) {
    val backgroundColor = when (value) {
        0 -> Color(0xFFCDC1B4)
        2 -> Color(0xFFEEE4DA)
        4 -> Color(0xFFEDE0C8)
        8 -> Color(0xFFF2B179)
        16 -> Color(0xFFF59563)
        32 -> Color(0xFFF67C5F)
        64 -> Color(0xFFF65E3B)
        128 -> Color(0xFFEDCF72)
        256 -> Color(0xFFEDCC61)
        512 -> Color(0xFFEDC850)
        1024 -> Color(0xFFEDC53F)
        2048 -> Color(0xFFEDC22E)
        else -> Color(0xFF3C3A32)
    }

    val textColor = if (value <= 4) Color(0xFF776E65) else Color.White
    val fontSize = if (value < 100) 32.sp else if (value < 1000) 24.sp else 18.sp

    Box(
        modifier = modifier
            .padding(4.dp)
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        if (value > 0) {
            Text(
                text = value.toString(),
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
