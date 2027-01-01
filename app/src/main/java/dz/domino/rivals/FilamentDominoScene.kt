package dz.domino.rivals

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import io.github.sceneview.SceneView
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import dz.domino.engine.Tile

/**
 * Physically based Filament tabletop. Models are generated offline into app assets by
 * tools/generate_filament_assets.py; no model download or runtime network access is used.
 */
@Composable
fun FilamentDominoScene(
    chain: List<Tile>,
    hand: List<Tile>,
    tableTheme: Int,
    cameraAngle: Int,
    modifier: Modifier = Modifier
) {
    val engine = rememberEngine()
    val camera = rememberCameraNode(engine).apply {
        position = Position(x = 0f, y = 7f, z = 10.5f)
        lookAt(Position(x = 0f, y = 0f, z = 0f))
    }
    SceneView(
        modifier = modifier,
        engine = engine,
        cameraNode = camera,
        autoCenterContent = false,
        autoFitContent = false,
        cameraManipulator = null
    ) {
        val table = rememberModelInstance(modelLoader, "models/domino_table_${tableTheme.coerceIn(0, 2)}.glb")
        val tableYaw = cameraAngle.toFloat()
        Node(rotation = Rotation(y = -tableYaw)) {
            table?.let { ModelNode(modelInstance = it, position = Position(y = 0f)) }

            // The chain is laid out in a compact serpentine formation so all 28 stones
            // remain visible on the playing surface on portrait phone screens.
            chain.take(28).forEachIndexed { index, tile ->
                key("board-$index-${tile.left}-${tile.right}") {
                    val model = rememberModelInstance(modelLoader, tileAsset(tile))
                    val row = index / 10
                    val column = index % 10
                    val x = if (row % 2 == 0) -4.45f + column * 0.99f
                            else 4.45f - column * 0.99f
                    val z = -2.15f + row * 0.88f
                    val baseRotation = if (row % 2 == 0) 0f else 90f
                    val faceRotation = if (tile.left > tile.right) 180f else 0f
                    model?.let {
                        ModelNode(
                            modelInstance = it,
                            position = Position(x = x, y = 0.255f, z = z),
                            rotation = Rotation(y = baseRotation + faceRotation)
                        )
                    }
                }
            }

            // Only the local player's seven stones are instantiated here. Opponent values
            // are never passed into the renderer, preserving the hidden-hand rule.
            val handStart = -(hand.take(7).size - 1) * 0.58f
            hand.take(7).forEachIndexed { index, tile ->
                key("hand-$index-${tile.left}-${tile.right}") {
                    val model = rememberModelInstance(modelLoader, tileAsset(tile))
                    val faceRotation = if (tile.left > tile.right) 180f else 0f
                    model?.let {
                        ModelNode(
                            modelInstance = it,
                            position = Position(x = handStart + index * 1.16f, y = 0.245f, z = 3.20f),
                            rotation = Rotation(y = faceRotation),
                            scale = io.github.sceneview.math.Scale(0.82f)
                        )
                    }
                }
            }
        }
    }
}

private fun tileAsset(tile: Tile): String {
    val low = minOf(tile.left, tile.right)
    val high = maxOf(tile.left, tile.right)
    return "models/tile_${low}_${high}.glb"
}
