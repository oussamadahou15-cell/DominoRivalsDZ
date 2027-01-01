package dz.domino.engine

import kotlin.random.Random

enum class GameMode(val title: String, val target: Int) {
    DRAW("Draw", 100), BLOCK("Block", 100), ALL_FIVES("All Fives", 100),
    ALL_THREES("All Threes", 100), CROSS("Cross", 100), KOZEL("Kozel", 101)
}

data class Tile(val left: Int, val right: Int) {
    init {
        require(left in 0..6 && right in 0..6) { "Double-Six tile values must be between 0 and 6" }
    }
    val pips: Int get() = left + right
    val isDouble: Boolean get() = left == right
    fun matches(value: Int): Boolean = left == value || right == value
    fun orientedFor(value: Int): Tile? = when {
        right == value -> this
        left == value -> Tile(right, left)
        else -> null
    }
}

data class Game(
    val mode: GameMode,
    val hand: List<Tile>,
    val opponent: List<Tile>,
    val boneyard: List<Tile>,
    val chain: List<Tile> = emptyList(),
    val currentPlayer: Int = 0,
    val isOver: Boolean = false,
    val humanScore: Int = 0,
    val computerScore: Int = 0,
    val message: String = "دورك",
    val consecutivePasses: Int = 0
) {
    val leftEnd: Int? get() = chain.firstOrNull()?.left
    val rightEnd: Int? get() = chain.lastOrNull()?.right
    val playable: List<Tile> get() = hand.filter(::canPlay)
    val roundWinner: Int? get() = if (!isOver) null else when {
        hand.isEmpty() -> 0
        opponent.isEmpty() -> 1
        hand.sumOf { it.pips } < opponent.sumOf { it.pips } -> 0
        hand.sumOf { it.pips } > opponent.sumOf { it.pips } -> 1
        else -> null
    }

    fun canPlay(tile: Tile): Boolean = chain.isEmpty() ||
        (leftEnd != null && tile.matches(leftEnd!!)) ||
        (rightEnd != null && tile.matches(rightEnd!!))

    fun playHuman(tile: Tile): Game {
        if (isOver || currentPlayer != 0 || tile !in hand || !canPlay(tile))
            return copy(message = "هذا الحجر غير صالح لهذا الطرف")
        val nextChain = appendTile(chain, tile) ?: return copy(message = "لا يمكن وضع هذا الحجر")
        val nextHand = hand - tile
        val finished = nextHand.isEmpty()
        val points = if (finished) scoreWin(opponent, mode) else scoreMove(nextChain, mode)
        return copy(
            hand = nextHand, chain = nextChain, currentPlayer = if (finished) 0 else 1,
            isOver = finished, humanScore = humanScore + points,
            consecutivePasses = 0,
            message = if (finished) "فزت بالجولة (+$points)" else "تم وضع الحجر"
        )
    }

    fun drawHuman(): Game {
        if (isOver || currentPlayer != 0 || mode != GameMode.DRAW || boneyard.isEmpty())
            return copy(message = "لا يوجد حجر للسحب")
        return copy(hand = hand + boneyard.first(), boneyard = boneyard.drop(1), message = "سحبت حجراً")
    }

    fun passHuman(): Game {
        if (isOver || currentPlayer != 0) return this
        if (playable.isNotEmpty()) return copy(message = "لديك حجر قابل للعب")
        if (mode == GameMode.DRAW && boneyard.isNotEmpty()) return drawHuman()
        return copy(currentPlayer = 1, consecutivePasses = consecutivePasses + 1, message = "مررت الدور")
            .finishIfBlocked()
    }

    fun computerTurn(): Game {
        if (isOver || currentPlayer != 1) return this
        val options = opponent.filter(::canPlay)
        if (options.isEmpty()) {
            if (mode == GameMode.DRAW && boneyard.isNotEmpty()) {
                return copy(opponent = opponent + boneyard.first(), boneyard = boneyard.drop(1),
                    currentPlayer = 0, message = "الخصم سحب حجراً")
            }
            return copy(currentPlayer = 0, consecutivePasses = consecutivePasses + 1,
                message = "الخصم مرّر الدور").finishIfBlocked()
        }
        val tile = options.maxWithOrNull(compareBy<Tile> { it.pips }.thenBy { if (it.isDouble) 1 else 0 })!!
        val nextChain = appendTile(chain, tile) ?: return copy(currentPlayer = 0, message = "دورك")
        val nextHand = opponent - tile
        val finished = nextHand.isEmpty()
        val points = if (finished) scoreWin(hand, mode) else scoreMove(nextChain, mode)
        return copy(opponent = nextHand, chain = nextChain, currentPlayer = if (finished) 1 else 0,
            isOver = finished, computerScore = computerScore + points,
            consecutivePasses = 0, message = if (finished) "فاز الكمبيوتر (+$points)" else "دورك")
    }

    private fun finishIfBlocked(): Game {
        if (consecutivePasses < 2) return this
        val humanPips = hand.sumOf { it.pips }
        val computerPips = opponent.sumOf { it.pips }
        val winner = when {
            humanPips < computerPips -> 0
            computerPips < humanPips -> 1
            else -> -1
        }
        val points = kotlin.math.abs(humanPips - computerPips)
        return copy(isOver = true,
            humanScore = humanScore + if (winner == 0) points else 0,
            computerScore = computerScore + if (winner == 1) points else 0,
            message = when (winner) { 0 -> "فزت عند انسداد اللعب (+$points)"; 1 -> "فاز الكمبيوتر عند انسداد اللعب"; else -> "تعادل — أعد الجولة" })
    }

    companion object {
        fun newGame(mode: GameMode = GameMode.DRAW, humanScore: Int = 0, computerScore: Int = 0, random: Random = Random.Default): Game {
            val deck = (0..6).flatMap { a -> (a..6).map { b -> Tile(a, b) } }.shuffled(random)
            return Game(mode, deck.take(7), deck.drop(7).take(7), deck.drop(14),
                humanScore = humanScore, computerScore = computerScore)
        }

        private fun appendTile(chain: List<Tile>, tile: Tile): List<Tile>? {
            if (chain.isEmpty()) return listOf(tile)
            val left = chain.first().left
            val right = chain.last().right
            return when {
                tile.right == left -> listOf(tile) + chain
                tile.left == left -> listOf(Tile(tile.right, tile.left)) + chain
                tile.left == right -> chain + tile
                tile.right == right -> chain + Tile(tile.right, tile.left)
                else -> null
            }
        }

        private fun scoreMove(chain: List<Tile>, mode: GameMode): Int {
            val ends = (chain.firstOrNull()?.left ?: 0) + (chain.lastOrNull()?.right ?: 0)
            return when (mode) {
                GameMode.ALL_FIVES -> if (ends > 0 && ends % 5 == 0) ends else 0
                GameMode.ALL_THREES -> if (ends > 0 && ends % 3 == 0) ends else 0
                else -> 0
            }
        }

        private fun scoreWin(loser: List<Tile>, mode: GameMode): Int {
            val remaining = loser.sumOf { it.pips }
            return when (mode) {
                GameMode.KOZEL, GameMode.ALL_FIVES, GameMode.ALL_THREES -> remaining
                else -> remaining
            }
        }
    }
}
