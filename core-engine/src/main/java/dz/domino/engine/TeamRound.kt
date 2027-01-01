package dz.domino.engine

import kotlin.random.Random

/**
 * Four-seat partnership engine. Seats 0 and 2 are partners; seats 1 and 3
 * are partners. Only the active seat may play. Opponent hands remain separate
 * so the UI can render their backs without exposing their values.
 */
enum class BoardEnd { LEFT, RIGHT }

data class TeamRound(
    val mode: GameMode,
    val hands: List<List<Tile>>,
    val chain: List<Tile> = emptyList(),
    val currentSeat: Int = 0,
    val consecutivePasses: Int = 0,
    val teamZeroScore: Int = 0,
    val teamOneScore: Int = 0,
    val targetScore: Int = mode.target,
    val roundOver: Boolean = false,
    val matchOver: Boolean = false,
    val message: String = "دور اللاعب 1",
    val lastPlayed: Tile? = null
) {
    init {
        require(hands.size == 4) { "A partnership round needs exactly four hands" }
        require(currentSeat in 0..3) { "Current seat must be between 0 and 3" }
        require(hands.all { it.all { tile -> tile.left in 0..6 && tile.right in 0..6 } })
        require(targetScore > 0)
    }

    val leftEnd: Int? get() = chain.firstOrNull()?.left
    val rightEnd: Int? get() = chain.lastOrNull()?.right
    val teamZeroPips: Int get() = hands[0].sumOf { it.pips } + hands[2].sumOf { it.pips }
    val teamOnePips: Int get() = hands[1].sumOf { it.pips } + hands[3].sumOf { it.pips }
    fun isTeamZero(seat: Int) = seat == 0 || seat == 2
    fun legalTiles(seat: Int = currentSeat): List<Tile> =
        if (seat !in 0..3 || roundOver) emptyList() else hands[seat].filter(::canPlay)
    fun canPlay(tile: Tile): Boolean = chain.isEmpty() ||
        (leftEnd != null && tile.matches(leftEnd!!)) ||
        (rightEnd != null && tile.matches(rightEnd!!))

    fun play(seat: Int, tile: Tile, end: BoardEnd): TeamRound {
        if (roundOver || seat != currentSeat || tile !in hands[seat])
            return copy(message = "ليس دور هذا اللاعب")
        if (!canPlayAt(tile, end)) return copy(message = "الحجر لا يطابق هذا الطرف")
        val oriented = orient(tile, end) ?: return copy(message = "حركة غير صالحة")
        val nextChain = when {
            chain.isEmpty() -> listOf(oriented)
            end == BoardEnd.LEFT -> listOf(oriented) + chain
            else -> chain + oriented
        }
        val nextHands = hands.toMutableList().also { it[seat] = it[seat] - tile }
        val movePoints = scoreMove(nextChain, mode)
        val zeroScore = teamZeroScore + if (isTeamZero(seat)) movePoints else 0
        val oneScore = teamOneScore + if (!isTeamZero(seat)) movePoints else 0
        val next = copy(hands = nextHands, chain = nextChain, consecutivePasses = 0,
            teamZeroScore = zeroScore, teamOneScore = oneScore,
            lastPlayed = tile, message = "اللاعب ${seat + 1} وضع حجراً" +
                if (movePoints > 0) " (+$movePoints)" else "")
        if (nextHands[seat].isEmpty()) return next.finish(seat, tile, false)
        if (zeroScore >= targetScore || oneScore >= targetScore)
            return next.copy(roundOver = true, matchOver = true, message = "انتهت المباراة — بلغ أحد الفريقين الهدف")
        return next.copy(currentSeat = (seat + 1) % 4)
    }

    fun pass(seat: Int): TeamRound {
        if (roundOver || seat != currentSeat) return this
        if (legalTiles(seat).isNotEmpty()) return copy(message = "لديك حجر قابل للعب")
        val passes = consecutivePasses + 1
        val next = copy(currentSeat = (seat + 1) % 4, consecutivePasses = passes,
            message = "فايت — اللاعب ${seat + 1} مرّر الدور")
        return if (passes >= 4) next.finish(null, null, true) else next
    }

    /**
     * Deterministic heuristic opponent policy. It sheds high-pip tiles, rewards
     * immediate scoring moves, and prefers moves that leave the hand flexible.
     * This is deliberately a lightweight heuristic, not hidden-hand or online AI.
     */
    fun playComputerTurn(): TeamRound {
        if (roundOver || currentSeat == 0) return this
        val options = legalTiles()
        if (options.isEmpty()) return pass(currentSeat)

        val seatHand = hands[currentSeat]
        val candidates = options.flatMap { tile ->
            listOf(BoardEnd.LEFT, BoardEnd.RIGHT)
                .filter { canPlayAt(tile, it) }
                .map { end -> tile to end }
        }
        val selected = candidates.maxWithOrNull(
            compareBy<Pair<Tile, BoardEnd>> { (tile, end) ->
                val oriented = orient(tile, end) ?: tile
                val nextChain = if (chain.isEmpty()) listOf(oriented)
                    else if (end == BoardEnd.LEFT) listOf(oriented) + chain else chain + oriented
                val remaining = seatHand - tile
                val left = nextChain.first().left
                val right = nextChain.last().right
                val flexible = remaining.count { it.matches(left) || it.matches(right) }
                val leftControl = remaining.count { it.matches(left) }
                val rightControl = remaining.count { it.matches(right) }
                val exposedScore = scoreMove(nextChain, mode)
                tile.pips * 4 + (if (tile.isDouble) 2 else 0) +
                    flexible * 3 + maxOf(leftControl, rightControl) * 2 + exposedScore * 5
            }.thenBy { it.first.pips }.thenBy { if (it.second == BoardEnd.RIGHT) 1 else 0 }
        ) ?: return this
        return play(currentSeat, selected.first, selected.second)
    }

    private fun canPlayAt(tile: Tile, end: BoardEnd): Boolean = when {
        chain.isEmpty() -> true
        end == BoardEnd.LEFT -> tile.matches(leftEnd!!)
        else -> tile.matches(rightEnd!!)
    }

    private fun orient(tile: Tile, end: BoardEnd): Tile? = when {
        chain.isEmpty() -> tile
        end == BoardEnd.LEFT && tile.right == leftEnd -> tile
        end == BoardEnd.LEFT && tile.left == leftEnd -> Tile(tile.right, tile.left)
        end == BoardEnd.RIGHT && tile.left == rightEnd -> tile
        end == BoardEnd.RIGHT && tile.right == rightEnd -> Tile(tile.right, tile.left)
        else -> null
    }

    private fun scoreMove(board: List<Tile>, gameMode: GameMode): Int {
        val total = (board.firstOrNull()?.left ?: 0) + (board.lastOrNull()?.right ?: 0)
        return when (gameMode) {
            GameMode.ALL_FIVES -> if (total > 0 && total % 5 == 0) total else 0
            GameMode.ALL_THREES -> if (total > 0 && total % 3 == 0) total else 0
            else -> 0
        }
    }

    private fun finish(winningSeat: Int?, winningTile: Tile?, blocked: Boolean): TeamRound {
        val winnerTeam = if (blocked) when {
            teamZeroPips < teamOnePips -> 0
            teamOnePips < teamZeroPips -> 1
            else -> -1
        } else if (winningSeat != null && isTeamZero(winningSeat)) 0 else 1
        if (winnerTeam < 0) return copy(roundOver = true, message = "بلعة متعادلة — تعاد الجولة")
        val losingPips = if (winnerTeam == 0) teamOnePips else teamZeroPips
        val bonus = if (!blocked) when {
            winningTile?.isDouble == true && winningTile.left == 0 -> 50
            winningTile?.isDouble == true && winningTile.left == 6 -> 100
            else -> 0
        } else 0
        val points = losingPips + bonus
        val newZero = teamZeroScore + if (winnerTeam == 0) points else 0
        val newOne = teamOneScore + if (winnerTeam == 1) points else 0
        val matchDone = newZero >= targetScore || newOne >= targetScore
        return copy(teamZeroScore = newZero, teamOneScore = newOne,
            roundOver = true, matchOver = matchDone,
            message = (if (winnerTeam == 0) "فريق اللاعب 1 فاز" else "فريق اللاعب 2 فاز") +
                " (+$points)" + if (blocked) " — بلعة" else "")
    }

    companion object {
        fun newRound(mode: GameMode = GameMode.DRAW, targetScore: Int = mode.target,
                     teamZeroScore: Int = 0, teamOneScore: Int = 0,
                     random: Random = Random.Default): TeamRound {
            val deck = (0..6).flatMap { a -> (a..6).map { b -> Tile(a, b) } }.shuffled(random)
            return TeamRound(mode, (0..3).map { seat -> deck.drop(seat * 7).take(7) },
                teamZeroScore = teamZeroScore, teamOneScore = teamOneScore,
                targetScore = targetScore)
        }
    }
}
