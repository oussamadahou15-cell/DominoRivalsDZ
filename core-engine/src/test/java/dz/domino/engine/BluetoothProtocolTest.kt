package dz.domino.engine

import org.junit.Assert.*
import org.junit.Test

class BluetoothProtocolTest {
    @Test fun snapshotRoundTripContainsOnlyReceiverHandAndCounts() {
        val round = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(
                listOf(Tile(0, 1)), listOf(Tile(2, 3), Tile(3, 4)),
                listOf(Tile(5, 6)), listOf(Tile(0, 0), Tile(6, 6), Tile(1, 1))
            ),
            chain = listOf(Tile(1, 2), Tile(2, 5)),
            currentSeat = 2,
            teamZeroScore = 25,
            teamOneScore = 10,
            targetScore = 150
        )
        val decoded = RoundSnapshot.decode(RoundSnapshot.from(round, receiverSeat = 2).encode())
        assertEquals(2, decoded.receiverSeat)
        assertEquals(listOf(1, 2, 1, 3), decoded.handCounts)
        assertEquals(listOf(Tile(5, 6)), decoded.privateHand)
        assertEquals(round.chain, decoded.chain)
        assertEquals(25, decoded.teamZeroScore)
        assertEquals(150, decoded.targetScore)
        assertFalse(decoded.encode().contains("0.0"))
        assertFalse(decoded.encode().contains("6.6"))
    }

    @Test fun remoteMoveAndPassCommandsRoundTrip() {
        val move = RemoteCommand.Move(2, Tile(4, 6), BoardEnd.LEFT)
        assertEquals(move, RemoteCommand.decode(move.encode()))
        val pass = RemoteCommand.Pass(2)
        assertEquals(pass, RemoteCommand.decode(pass.encode()))
    }

    @Test(expected = IllegalArgumentException::class)
    fun snapshotRejectsPrivateHandCountMismatch() {
        RoundSnapshot(
            receiverSeat = 2, mode = GameMode.BLOCK, targetScore = 100,
            teamZeroScore = 0, teamOneScore = 0, currentSeat = 2,
            roundOver = false, matchOver = false,
            handCounts = listOf(7, 7, 2, 7),
            chain = emptyList(), privateHand = listOf(Tile(1, 2)),
            consecutivePasses = 0
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun commandRejectsInvalidSeat() {
        RemoteCommand.decode("PASS1|9")
    }
}
