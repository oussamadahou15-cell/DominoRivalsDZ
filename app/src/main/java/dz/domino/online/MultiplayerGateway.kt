package dz.domino.online

/**
 * Contract for a future server-authoritative multiplayer implementation.
 * No online connection is claimed in this milestone.
 */
interface MultiplayerGateway {
    suspend fun createRoom(playerId: String): String
    suspend fun joinRoom(roomCode: String, playerId: String): Boolean
    suspend fun submitMove(roomCode: String, serializedMove: String): Boolean
    suspend fun observeRoom(roomCode: String, onState: (String) -> Unit)
}
