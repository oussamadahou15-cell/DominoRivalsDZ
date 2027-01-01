package dz.domino.engine

/**
 * Privacy-preserving wire contract for Bluetooth matches.
 *
 * A host sends a different snapshot to each device: only that receiver's hand
 * is included. Opponent hands are represented by counts, never tile values.
 * The host remains authoritative and must validate every RemoteCommand.
 */
data class RoundSnapshot(
    val receiverSeat: Int,
    val mode: GameMode,
    val targetScore: Int,
    val teamZeroScore: Int,
    val teamOneScore: Int,
    val currentSeat: Int,
    val roundOver: Boolean,
    val matchOver: Boolean,
    val handCounts: List<Int>,
    val chain: List<Tile>,
    val privateHand: List<Tile>,
    val consecutivePasses: Int
) {
    init {
        require(receiverSeat in 0..3)
        require(currentSeat in 0..3)
        require(targetScore > 0)
        require(handCounts.size == 4 && handCounts.all { it in 0..7 })
        require(privateHand.size == handCounts[receiverSeat])
        require(consecutivePasses in 0..4)
    }

    fun encode(): String = listOf(
        "SNAP1", receiverSeat.toString(), mode.name, targetScore.toString(),
        teamZeroScore.toString(), teamOneScore.toString(), currentSeat.toString(),
        if (roundOver) "1" else "0", if (matchOver) "1" else "0",
        handCounts.joinToString(","), encodeTiles(chain), encodeTiles(privateHand),
        consecutivePasses.toString()
    ).joinToString("|")

    companion object {
        fun from(round: TeamRound, receiverSeat: Int): RoundSnapshot = RoundSnapshot(
            receiverSeat = receiverSeat,
            mode = round.mode,
            targetScore = round.targetScore,
            teamZeroScore = round.teamZeroScore,
            teamOneScore = round.teamOneScore,
            currentSeat = round.currentSeat,
            roundOver = round.roundOver,
            matchOver = round.matchOver,
            handCounts = round.hands.map { it.size },
            chain = round.chain,
            privateHand = round.hands[receiverSeat],
            consecutivePasses = round.consecutivePasses
        )

        fun decode(line: String): RoundSnapshot {
            val p = line.split('|')
            require(p.size == 13 && p[0] == "SNAP1") { "Invalid snapshot header" }
            fun intAt(i: Int) = p[i].toInt()
            fun boolAt(i: Int) = when (p[i]) {
                "1" -> true
                "0" -> false
                else -> error("Invalid boolean field")
            }
            val counts = p[9].split(',').map { it.toInt() }
            return RoundSnapshot(
                receiverSeat = intAt(1),
                mode = GameMode.valueOf(p[2]),
                targetScore = intAt(3),
                teamZeroScore = intAt(4),
                teamOneScore = intAt(5),
                currentSeat = intAt(6),
                roundOver = boolAt(7),
                matchOver = boolAt(8),
                handCounts = counts,
                chain = decodeTiles(p[10]),
                privateHand = decodeTiles(p[11]),
                consecutivePasses = intAt(12)
            )
        }

        private fun encodeTiles(tiles: List<Tile>): String =
            if (tiles.isEmpty()) "-" else tiles.joinToString(",") { "${it.left}.${it.right}" }

        private fun decodeTiles(value: String): List<Tile> {
            if (value == "-") return emptyList()
            return value.split(',').map { token ->
                val ends = token.split('.')
                require(ends.size == 2)
                Tile(ends[0].toInt(), ends[1].toInt())
            }
        }
    }
}

sealed class RemoteCommand {
    data class Move(val seat: Int, val tile: Tile, val end: BoardEnd) : RemoteCommand()
    data class Pass(val seat: Int) : RemoteCommand()

    fun encode(): String = when (this) {
        is Move -> "MOVE1|$seat|${tile.left}|${tile.right}|${end.name}"
        is Pass -> "PASS1|$seat"
    }

    companion object {
        fun decode(line: String): RemoteCommand {
            val p = line.split('|')
            return when (p.firstOrNull()) {
                "MOVE1" -> {
                    require(p.size == 5)
                    Move(p[1].toInt(), Tile(p[2].toInt(), p[3].toInt()), BoardEnd.valueOf(p[4]))
                }
                "PASS1" -> {
                    require(p.size == 2)
                    Pass(p[1].toInt())
                }
                else -> error("Unknown Bluetooth command")
            }.also {
                val seat = when (it) {
                    is Move -> it.seat
                    is Pass -> it.seat
                }
                require(seat in 0..3) { "Invalid seat" }
            }
        }
    }
}
