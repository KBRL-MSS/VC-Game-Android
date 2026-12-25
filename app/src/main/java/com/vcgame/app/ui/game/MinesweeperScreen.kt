package com.vcgame.app.ui.game

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.random.Random

data class MinesweeperCell(
    val row: Int,
    val col: Int,
    val isMine: Boolean = false,
    val adjacentMines: Int = 0,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false
)

data class MinesweeperState(
    val grid: List<MinesweeperCell> = emptyList(),
    val rows: Int = 10,
    val cols: Int = 10,
    val minesCount: Int = 15,
    val isGameOver: Boolean = false,
    val isWin: Boolean = false
)

class MinesweeperViewModel : ViewModel() {
    private val _state = mutableStateOf(MinesweeperState())
    val state: State<MinesweeperState> = _state

    init {
        resetGame()
    }

    fun resetGame() {
        val rows = 10
        val cols = 10
        val minesCount = 15
        val grid = List(rows * cols) { i -> MinesweeperCell(i / cols, i % cols) }.toMutableList()
        
        // Place mines randomly
        var placedMines = 0
        while (placedMines < minesCount) {
            val index = Random.nextInt(rows * cols)
            if (!grid[index].isMine) {
                grid[index] = grid[index].copy(isMine = true)
                placedMines++
            }
        }

        // Calculate adjacent mines
        for (i in grid.indices) {
            if (!grid[i].isMine) {
                val row = grid[i].row
                val col = grid[i].col
                var count = 0
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        val nr = row + dr
                        val nc = col + dc
                        if (nr in 0 until rows && nc in 0 until cols) {
                            if (grid[nr * cols + nc].isMine) count++
                        }
                    }
                }
                grid[i] = grid[i].copy(adjacentMines = count)
            }
        }

        _state.value = MinesweeperState(grid = grid, rows = rows, cols = cols, minesCount = minesCount)
    }

    fun onCellClick(index: Int) {
        if (_state.value.isGameOver || _state.value.isWin) return
        val cell = _state.value.grid[index]
        if (cell.isFlagged || cell.isRevealed) return

        if (cell.isMine) {
            revealAll()
            _state.value = _state.value.copy(isGameOver = true)
        } else {
            revealCell(index)
            checkWin()
        }
    }

    fun onCellLongClick(index: Int) {
        if (_state.value.isGameOver || _state.value.isWin) return
        val grid = _state.value.grid.toMutableList()
        val cell = grid[index]
        if (cell.isRevealed) return
        grid[index] = cell.copy(isFlagged = !cell.isFlagged)
        _state.value = _state.value.copy(grid = grid)
    }

    private fun revealCell(index: Int) {
        val grid = _state.value.grid.toMutableList()
        val queue = mutableListOf(index)
        val visited = mutableSetOf<Int>()

        while (queue.isNotEmpty()) {
            val currIdx = queue.removeAt(0)
            if (currIdx in visited) continue
            visited.add(currIdx)

            val cell = grid[currIdx]
            grid[currIdx] = cell.copy(isRevealed = true, isFlagged = false)

            if (cell.adjacentMines == 0 && !cell.isMine) {
                val row = cell.row
                val col = cell.col
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        val nr = row + dr
                        val nc = col + dc
                        if (nr in 0 until _state.value.rows && nc in 0 until _state.value.cols) {
                            val nextIdx = nr * _state.value.cols + nc
                            if (!grid[nextIdx].isRevealed) {
                                queue.add(nextIdx)
                            }
                        }
                    }
                }
            }
        }
        _state.value = _state.value.copy(grid = grid)
    }

    private fun revealAll() {
        val grid = _state.value.grid.map { it.copy(isRevealed = true) }
        _state.value = _state.value.copy(grid = grid)
    }

    private fun checkWin() {
        val allNonMinesRevealed = _state.value.grid.all { it.isMine || it.isRevealed }
        if (allNonMinesRevealed) {
            _state.value = _state.value.copy(isWin = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinesweeperScreen(onBack: () -> Unit) {
    val viewModel: MinesweeperViewModel = viewModel()
    val state by viewModel.state

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Minesweeper") },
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Mines: ${state.minesCount}",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .border(2.dp, Color.Gray)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(state.cols),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(state.grid) { index, cell ->
                        MinesweeperCellView(
                            cell = cell,
                            onClick = { viewModel.onCellClick(index) },
                            onLongClick = { viewModel.onCellLongClick(index) }
                        )
                    }
                }
            }

            if (state.isGameOver || state.isWin) {
                Text(
                    text = if (state.isWin) "YOU WIN!" else "BOOM! GAME OVER",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (state.isWin) Color.Green else Color.Red,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                Button(onClick = { viewModel.resetGame() }) {
                    Text("New Game")
                }
            } else {
                Text(
                    "Long press to flag",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinesweeperCellView(
    cell: MinesweeperCell,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val backgroundColor = when {
        cell.isRevealed && cell.isMine -> Color.Red
        cell.isRevealed -> Color.LightGray
        else -> Color.DarkGray
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .background(backgroundColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (cell.isFlagged && !cell.isRevealed) {
            Icon(Icons.Default.Flag, contentDescription = "Flag", tint = Color.Red, modifier = Modifier.size(16.dp))
        } else if (cell.isRevealed) {
            if (cell.isMine) {
                Text("💣", fontSize = 16.sp)
            } else if (cell.adjacentMines > 0) {
                Text(
                    text = cell.adjacentMines.toString(),
                    color = getMinesColor(cell.adjacentMines),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

fun getMinesColor(count: Int): Color {
    return when (count) {
        1 -> Color.Blue
        2 -> Color(0xFF388E3C) // Green
        3 -> Color.Red
        4 -> Color(0xFF303F9F) // Dark Blue
        5 -> Color(0xFFD32F2F) // Dark Red
        6 -> Color(0xFF0097A7) // Teal
        7 -> Color.Black
        else -> Color.Gray
    }
}
