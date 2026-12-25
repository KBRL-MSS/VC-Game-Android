package com.vcgame.app.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class CardItem(
    val id: Int,
    val icon: ImageVector,
    var isFlipped: Boolean = false,
    var isMatched: Boolean = false
)

data class MemoryMatchState(
    val cards: List<CardItem> = emptyList(),
    val flips: Int = 0,
    val matches: Int = 0,
    val isGameOver: Boolean = false
)

class MemoryMatchViewModel : ViewModel() {
    private val _state = mutableStateOf(MemoryMatchState())
    val state: State<MemoryMatchState> = _state

    private var firstFlippedIndex: Int? = null
    private var isProcessing: Boolean = false

    private val icons = listOf(
        Icons.Default.Favorite, Icons.Default.Star, Icons.Default.Face,
        Icons.Default.Home, Icons.Default.Notifications, Icons.Default.ThumbUp,
        Icons.Default.ShoppingCart, Icons.Default.Build
    )

    init {
        resetGame()
    }

    fun resetGame() {
        val cardIcons = (icons + icons).shuffled()
        val newCards = cardIcons.mapIndexed { index, icon ->
            CardItem(id = index, icon = icon)
        }
        _state.value = MemoryMatchState(cards = newCards)
        firstFlippedIndex = null
        isProcessing = false
    }

    fun onCardClicked(index: Int, scope: kotlinx.coroutines.CoroutineScope) {
        if (isProcessing) return
        val cards = _state.value.cards.toMutableList()
        val card = cards[index]

        if (card.isFlipped || card.isMatched) return

        card.isFlipped = true
        _state.value = _state.value.copy(cards = cards, flips = _state.value.flips + 1)

        if (firstFlippedIndex == null) {
            firstFlippedIndex = index
        } else {
            val firstIndex = firstFlippedIndex!!
            if (cards[firstIndex].icon == card.icon) {
                // Match
                cards[firstIndex].isMatched = true
                card.isMatched = true
                val newMatches = _state.value.matches + 1
                val isGameOver = newMatches == icons.size
                _state.value = _state.value.copy(cards = cards, matches = newMatches, isGameOver = isGameOver)
                firstFlippedIndex = null
            } else {
                // No match
                isProcessing = true
                scope.launch {
                    delay(1000)
                    cards[firstIndex].isFlipped = false
                    card.isFlipped = false
                    _state.value = _state.value.copy(cards = cards)
                    firstFlippedIndex = null
                    isProcessing = false
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryMatchScreen(onBack: () -> Unit) {
    val viewModel: MemoryMatchViewModel = viewModel()
    val state by viewModel.state
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Memory Match") },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Flips: ${state.flips}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Matches: ${state.matches}/${state.cards.size / 2}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(state.cards) { index, card ->
                    MemoryCard(card = card, onClick = { viewModel.onCardClicked(index, scope) })
                }
            }

            if (state.isGameOver) {
                Text(
                    "Congratulations! You won in ${state.flips} flips.",
                    color = Color.Green,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                Button(onClick = { viewModel.resetGame() }) {
                    Text("Play Again")
                }
            }
        }
    }
}

@Composable
fun MemoryCard(card: CardItem, onClick: () -> Unit) {
    val rotation by animateFloatAsState(
        targetValue = if (card.isFlipped || card.isMatched) 180f else 0f,
        animationSpec = tween(durationMillis = 400)
    )

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable { onClick() }
            .clip(RoundedCornerShape(8.dp))
            .background(if (rotation > 90f) Color.White else MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        if (rotation > 90f) {
            Icon(
                imageVector = card.icon,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize(0.7f)
                    .graphicsLayer { rotationY = 180f },
                tint = if (card.isMatched) Color.Gray else MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(
                imageVector = Icons.Default.QuestionMark,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(0.5f),
                tint = Color.White
            )
        }
    }
}
