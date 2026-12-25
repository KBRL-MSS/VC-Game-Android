package com.vcgame.app.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

data class SudokuCell(
    val value: Int,
    val isFixed: Boolean,
    val isSelected: Boolean = false,
    val isError: Boolean = false
)

data class SudokuState(
    val grid: List<SudokuCell> = emptyList(),
    val selectedIndex: Int? = null,
    val isGameOver: Boolean = false
)

class SudokuViewModel : ViewModel() {
    private val _state = mutableStateOf(SudokuState())
    val state: State<SudokuState> = _state

    init {
        generateGame()
    }

    fun generateGame() {
        val puzzle = listOf(
            5, 3, 0, 0, 7, 0, 0, 0, 0,
            6, 0, 0, 1, 9, 5, 0, 0, 0,
            0, 9, 8, 0, 0, 0, 0, 6, 0,
            8, 0, 0, 0, 6, 0, 0, 0, 3,
            4, 0, 0, 8, 0, 3, 0, 0, 1,
            7, 0, 0, 0, 2, 0, 0, 0, 6,
            0, 6, 0, 0, 0, 0, 2, 8, 0,
            0, 0, 0, 4, 1, 9, 0, 0, 5,
            0, 0, 0, 0, 8, 0, 0, 7, 9
        )
        val cells = puzzle.map { SudokuCell(value = it, isFixed = it != 0) }
        _state.value = SudokuState(grid = cells)
    }

    fun onCellClick(index: Int) {
        if (_state.value.grid[index].isFixed) return
        val newGrid = _state.value.grid.mapIndexed { i, cell ->
            cell.copy(isSelected = i == index)
        }
        _state.value = _state.value.copy(grid = newGrid, selectedIndex = index)
    }

    fun onNumberInput(number: Int) {
        val index = _state.value.selectedIndex ?: return
        val grid = _state.value.grid.toMutableList()
        grid[index] = grid[index].copy(value = number, isError = !isValid(grid, index, number))
        _state.value = _state.value.copy(grid = grid)
        checkWin()
    }

    private fun isValid(grid: List<SudokuCell>, index: Int, value: Int): Boolean {
        if (value == 0) return true
        val row = index / 9
        val col = index % 9
        
        for (i in 0..8) {
            if (i != col && grid[row * 9 + i].value == value) return false
        }
        
        for (i in 0..8) {
            if (i != row && grid[i * 9 + col].value == value) return false
        }
        
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in boxRow until boxRow + 3) {
            for (c in boxCol until boxCol + 3) {
                val i = r * 9 + c
                if (i != index && grid[i].value == value) return false
            }
        }
        return true
    }

    private fun checkWin() {
        val win = _state.value.grid.all { it.value != 0 && !it.isError }
        if (win) {
            _state.value = _state.value.copy(isGameOver = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuScreen(onBack: () -> Unit) {
    val viewModel: SudokuViewModel = viewModel()
    val state by viewModel.state

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sudoku") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.generateGame() }) {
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
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .border(2.dp, Color.Black)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(9),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(state.grid) { index, cell ->
                        val row = index / 9
                        val col = index % 9
                        
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .border(0.5.dp, Color.LightGray)
                                .background(
                                    if (cell.isSelected) Color.Yellow.copy(alpha = 0.3f) else Color.Transparent
                                )
                                .clickable { viewModel.onCellClick(index) }
                                .drawCustomBorders(row, col),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cell.value != 0) {
                                Text(
                                    text = cell.value.toString(),
                                    fontSize = 20.sp,
                                    fontWeight = if (cell.isFixed) FontWeight.Bold else FontWeight.Normal,
                                    color = if (cell.isError) Color.Red else if (cell.isFixed) Color.Black else Color.Blue
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                (1..9).forEach { num ->
                    Button(
                        onClick = { viewModel.onNumberInput(num) },
                        modifier = Modifier.size(40.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(num.toString())
                    }
                }
            }
            
            Button(
                onClick = { viewModel.onNumberInput(0) },
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text("Clear")
            }

            if (state.isGameOver) {
                Text(
                    "Sudoku Completed!",
                    color = Color.Green,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
        }
    }
}

fun Modifier.drawCustomBorders(row: Int, col: Int): Modifier = this.then(
    Modifier.border(
        width = if (col % 3 == 0 && col > 0) 1.5.dp else 0.dp,
        color = Color.Black,
        shape = RectangleShape
    )
)
