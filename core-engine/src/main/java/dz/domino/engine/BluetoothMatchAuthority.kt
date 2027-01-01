package dz.domino.engine

/**
 * Host-authoritative turn coordinator for a two-device partnership match.
 *
 * Host controls seat 0 and the AI seats 1 and 3. The paired remote device
 * controls seat 2. Remote commands are validated against the authoritative
 * TeamRound; the client never submits a replacement game state.
 */
class BluetoothMatchAuthority(
    initialRound: TeamRound,
    private val remoteSeat: Int = 2
) {
    var round: TeamRound = initialRound
        private set

    init {
        require(remoteSeat == 2) { "The remote partner is assigned seat 2" }
    }

    /** Applies a host move, then runs AI seats until control returns to host or remote. */
    fun hostPlay(tile: Tile, end: BoardEnd): String? {
        if (round.roundOver || round.currentSeat != 0) return null
        val updated = round.play(0, tile, end)
        if (updated.chain == round.chain || updated.hands == round.hands) return null
        round = advanceComputerSeats(updated)
        return RoundSnapshot.from(round, remoteSeat).encode()
    }

    fun hostPass(): String? {
        if (round.roundOver || round.currentSeat != 0 || round.legalTiles(0).isNotEmpty()) return null
        round = advanceComputerSeats(round.pass(0))
        return RoundSnapshot.from(round, remoteSeat).encode()
    }

    /**
     * Accepts only commands for the remote seat and only on its turn.
     * Returns a fresh private snapshot or a protocol error.
     */
    fun receive(line: String): String {
        val command = try {
            RemoteCommand.decode(line)
        } catch (_: Exception) {
            return "ERR1|MALFORMED"
        }
        val seat = when (command) {
            is RemoteCommand.Move -> command.seat
            is RemoteCommand.Pass -> command.seat
        }
        if (seat != remoteSeat) return "ERR1|WRONG_SEAT"
        if (round.roundOver || round.currentSeat != remoteSeat) return "ERR1|NOT_YOUR_TURN"

        round = when (command) {
            is RemoteCommand.Move -> {
                if (command.tile !in round.hands[remoteSeat] ||
                    !round.canPlayAtForProtocol(command.tile, command.end)) {
                    return "ERR1|ILLEGAL_MOVE"
                }
                round.play(remoteSeat, command.tile, command.end)
            }
            is RemoteCommand.Pass -> {
                if (round.legalTiles(remoteSeat).isNotEmpty()) return "ERR1|ILLEGAL_PASS"
                round.pass(remoteSeat)
            }
        }
        round = advanceComputerSeats(round)
        return RoundSnapshot.from(round, remoteSeat).encode()
    }

    fun currentRemoteSnapshot(): String = RoundSnapshot.from(round, remoteSeat).encode()

    private fun advanceComputerSeats(start: TeamRound): TeamRound {
        var current = start
        repeat(4) {
            if (current.roundOver || current.currentSeat == 0 || current.currentSeat == remoteSeat) {
                return current
            }
            current = current.playComputerTurn()
        }
        return current
    }

    private fun TeamRound.canPlayAtForProtocol(tile: Tile, end: BoardEnd): Boolean =
        when {
            chain.isEmpty() -> true
            end == BoardEnd.LEFT -> tile.matches(leftEnd ?: return false)
            else -> tile.matches(rightEnd ?: return false)
        }
}
