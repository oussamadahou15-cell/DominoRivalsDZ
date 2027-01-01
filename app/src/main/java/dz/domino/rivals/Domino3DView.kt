package dz.domino.rivals

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.opengl.GLES20
import android.opengl.Matrix
import dz.domino.engine.Tile
import dz.domino.engine.BoardEnd
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/** Native OpenGL ES 2.0 tabletop renderer: lit 3D wood table, ivory domino blocks and raised pips. */
class Domino3DView(context: Context) : GLSurfaceView(context) {
    private val sceneRenderer = TableRenderer()
    private var previousTouchX = 0f
    private var previousTouchY = 0f
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var cameraYaw = 0f
    private var cameraPresetVersion = -1
    var onTileDropped: ((Tile, BoardEnd) -> Unit)? = null
    var onDragStarted: (() -> Unit)? = null
    private var dragSoundPlayed = false
    private var draggedTile: Tile? = null
    init {
        setEGLContextClientVersion(2)
        setRenderer(sceneRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }
    fun setTiles(tiles: List<Tile>) = sceneRenderer.setTiles(tiles)
    fun setHandTiles(tiles: List<Tile>) = sceneRenderer.setHandTiles(tiles)
    fun setCameraPreset(angle: Float, version: Int) {
        if (version != cameraPresetVersion) {
            cameraPresetVersion = version
            cameraYaw = angle
            sceneRenderer.setCamera(angle)
        }
    }
    fun setTableTheme(theme: Int) = sceneRenderer.setTableTheme(theme)
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                previousTouchX = event.x
                previousTouchY = event.y
                touchStartX = event.x
                touchStartY = event.y
                dragSoundPlayed = false
                draggedTile = sceneRenderer.pickHandTile(
                    event.x / width.coerceAtLeast(1).toFloat(),
                    event.y / height.coerceAtLeast(1).toFloat(),
                    width.coerceAtLeast(1).toFloat() / height.coerceAtLeast(1).toFloat()
                )
                return true
            }
            MotionEvent.ACTION_UP -> {
                val moved = kotlin.math.abs(event.x - touchStartX) +
                    kotlin.math.abs(event.y - touchStartY)
                val tile = draggedTile
                if (tile != null && moved >= 22f) {
                    val end = if (event.x < width / 2f) BoardEnd.LEFT else BoardEnd.RIGHT
                    onTileDropped?.invoke(tile, end)
                }
                draggedTile = null
                dragSoundPlayed = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (draggedTile != null && !dragSoundPlayed &&
                    kotlin.math.abs(event.x - touchStartX) + kotlin.math.abs(event.y - touchStartY) >= 8f) {
                    dragSoundPlayed = true
                    onDragStarted?.invoke()
                }
                if (draggedTile == null) {
                    cameraYaw = (cameraYaw + (event.x - previousTouchX) * 0.45f) % 360f
                    sceneRenderer.setCamera(cameraYaw)
                }
                previousTouchX = event.x
                previousTouchY = event.y
                return true
            }
        }
        return true
    }

    private class TableRenderer : Renderer {
        @Volatile private var tiles: List<Tile> = emptyList()
        @Volatile private var handTiles: List<Tile> = emptyList()
        @Volatile private var cameraAngle = 0f
        @Volatile private var tableTheme = 0
        private var program = 0
        private var mvpHandle = 0
        private var modelHandle = 0
        private var colorHandle = 0
        private var lightHandle = 0
        private val projection = FloatArray(16)
        private val view = FloatArray(16)
        private val model = FloatArray(16)
        private val vp = FloatArray(16)
        private val mvp = FloatArray(16)
        private lateinit var cube: FloatBuffer
        private lateinit var sphere: FloatBuffer
        private var cubeCount = 0
        private var sphereCount = 0

        fun setTiles(value: List<Tile>) { tiles = value.toList() }
        fun setHandTiles(value: List<Tile>) { handTiles = value.toList() }
        fun pickHandTile(screenX: Float, screenY: Float, aspect: Float): Tile? {
            val hand = handTiles.take(7)
            if (hand.isEmpty()) return null
            val angle = Math.toRadians(cameraAngle.toDouble())
            val tanY = kotlin.math.tan(Math.toRadians(24.0))
            val tanX = tanY * aspect
            fun projected(index: Int): Pair<Double, Double> {
                val x = -(hand.size - 1) * 0.58 + index * 1.16
                val z = 3.20
                val rotatedX = x * cos(angle) + z * sin(angle)
                val rotatedZ = -x * sin(angle) + z * cos(angle)
                val relativeY = 0.018 - 7.0
                val relativeZ = rotatedZ - 10.5
                val cameraY = relativeY * 0.83205 + relativeZ * -0.55470
                val cameraZ = relativeY * -0.55470 + relativeZ * -0.83205
                if (cameraZ <= 0.1) return -10.0 to -10.0
                val ndcX = rotatedX / (cameraZ * tanX)
                val ndcY = cameraY / (cameraZ * tanY)
                return (0.5 + ndcX * 0.5) to (0.5 - ndcY * 0.5)
            }
            val best = hand.indices.minByOrNull { index ->
                val point = projected(index)
                kotlin.math.hypot(point.first - screenX.toDouble(), point.second - screenY.toDouble())
            } ?: return null
            val point = projected(best)
            val distance = kotlin.math.hypot(
                point.first - screenX.toDouble(),
                point.second - screenY.toDouble()
            )
            return if (distance < 0.12) hand[best] else null
        }
        fun setCamera(value: Float) { cameraAngle = value }
        fun setTableTheme(value: Int) { tableTheme = value.coerceIn(0, 2) }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0.025f,0.055f,0.075f,1f)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            val vertex = """
                uniform mat4 uMvp; uniform mat4 uModel;
                attribute vec3 aPosition; attribute vec3 aNormal;
                varying vec3 vNormal; varying vec3 vWorld;
                void main(){ vec4 w=uModel*vec4(aPosition,1.0); vWorld=w.xyz;
                  vNormal=mat3(uModel)*aNormal; gl_Position=uMvp*vec4(aPosition,1.0); }
            """.trimIndent()
            val fragment = """
                precision mediump float; uniform vec4 uColor; uniform vec3 uLight;
                varying vec3 vNormal; varying vec3 vWorld;
                void main(){ vec3 n=normalize(vNormal); float d=max(dot(n,normalize(uLight-vWorld)),0.0);
                  float a=0.48+0.52*d; gl_FragColor=vec4(uColor.rgb*a,uColor.a); }
            """.trimIndent()
            program = link(vertex,fragment)
            mvpHandle=GLES20.glGetUniformLocation(program,"uMvp")
            modelHandle=GLES20.glGetUniformLocation(program,"uModel")
            colorHandle=GLES20.glGetUniformLocation(program,"uColor")
            lightHandle=GLES20.glGetUniformLocation(program,"uLight")
            cube=makeCube(); cubeCount=36
            sphere=makeSphere(12,8); sphereCount=12*8*6
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            GLES20.glViewport(0,0,width,height)
            Matrix.perspectiveM(projection,0,48f,width.toFloat()/height.coerceAtLeast(1),0.1f,40f)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            Matrix.setLookAtM(view,0, 0f,7.0f,10.5f, 0f,0f,0f, 0f,1f,0f)
            val rotate=FloatArray(16); Matrix.setRotateM(rotate,0,cameraAngle,0f,1f,0f)
            val rotatedView=FloatArray(16); Matrix.multiplyMM(rotatedView,0,view,0,rotate,0)
            Matrix.multiplyMM(vp,0,projection,0,rotatedView,0)
            GLES20.glUseProgram(program)
            GLES20.glUniform3f(lightHandle,-3f,6f,4f)
            drawCube(0f,-0.34f,0f,5.5f,0.28f,4.0f,floatArrayOf(0.22f,0.105f,0.045f,1f))
            drawCube(0f,-0.18f,0f,5.25f,0.12f,3.75f,floatArrayOf(0.38f,0.20f,0.09f,1f))
            val felt = when (tableTheme) {
                1 -> floatArrayOf(0.035f, 0.105f, 0.25f, 1f)
                2 -> floatArrayOf(0.16f, 0.055f, 0.065f, 1f)
                else -> floatArrayOf(0.045f, 0.19f, 0.14f, 1f)
            }
            drawCube(0f,-0.105f,0f,5.0f,0.035f,3.5f,felt)
            // Five serpentine rows keep the full 28-tile chain visible on the table.
            val snapshot = tiles.take(28)
            snapshot.forEachIndexed { index, tile ->
                val row = index / 6
                val column = index % 6
                val x = if (row % 2 == 0) -3.50f + column * 1.40f
                        else 3.50f - column * 1.40f
                val z = -2.40f + row * 1.20f
                val rotation = if (row % 2 == 0) 0f else 90f
                drawDomino(x, 0.005f, z, rotation, tile)
            }
            val hand = handTiles.take(7)
            val handStart = -(hand.size - 1) * 0.58f
            hand.forEachIndexed { index, tile ->
                drawDomino(handStart + index * 1.16f, 0.018f, 3.20f, 0f, tile, 0.82f)
            }
        }

        private fun drawDomino(x:Float,y:Float,z:Float,rotation:Float,tile:Tile,size:Float=1f) {
            val r=FloatArray(16); Matrix.setRotateM(r,0,rotation,0f,1f,0f)
            val t=FloatArray(16); Matrix.setIdentityM(t,0); Matrix.translateM(t,0,x,y,z)
            Matrix.multiplyMM(model,0,t,0,r,0)
            draw(model,floatArrayOf(0.91f,0.87f,0.76f,1f),cube,cubeCount,0.78f*size,0.15f*size,0.40f*size)
            // dark center seam and two pip fields on the upper face
            drawCubeAt(x,y+0.153f*size,z,rotation,0.025f*size,0.006f*size,0.34f*size,floatArrayOf(0.35f,0.31f,0.25f,1f))
            val pipA=pipLayout(tile.left); val pipB=pipLayout(tile.right)
            pipA.forEach { (px,pz)-> drawPip(x,y+0.158f*size,z,rotation,(px-0.20f)*size,pz*size,size) }
            pipB.forEach { (px,pz)-> drawPip(x,y+0.158f*size,z,rotation,(px+0.20f)*size,pz*size,size) }
        }

        private fun pipLayout(n:Int):List<Pair<Float,Float>> {
            val d=0.075f
            val all=listOf(-d to -d,0f to -d,d to -d,-d to 0f,0f to 0f,d to 0f,-d to d,0f to d,d to d)
            val ids=when(n){0-> emptyList();1->listOf(4);2->listOf(0,8);3->listOf(0,4,8);4->listOf(0,2,6,8);5->listOf(0,2,4,6,8);else->listOf(0,2,3,5,6,8)}
            return ids.map { all[it] }
        }
        private fun drawPip(x:Float,y:Float,z:Float,rot:Float,dx:Float,dz:Float,size:Float) {
            val r=FloatArray(16); Matrix.setRotateM(r,0,rot,0f,1f,0f)
            val offset=FloatArray(16); Matrix.setIdentityM(offset,0); Matrix.translateM(offset,0,x,y,z)
            val translated=offset.copyOf(); Matrix.multiplyMM(offset,0,translated,0,r,0)
            val pos=FloatArray(4); Matrix.multiplyMV(pos,0,offset,0,floatArrayOf(dx,0f,dz,1f),0)
            val m=FloatArray(16); Matrix.setIdentityM(m,0); Matrix.translateM(m,0,pos[0],pos[1],pos[2])
            draw(m,floatArrayOf(0.045f,0.05f,0.055f,1f),sphere,sphereCount,0.027f*size,0.009f*size,0.027f*size)
        }
        private fun drawCubeAt(x:Float,y:Float,z:Float,rot:Float,sx:Float,sy:Float,sz:Float,c:FloatArray) {
            val m=FloatArray(16); Matrix.setIdentityM(m,0); Matrix.translateM(m,0,x,y,z)
            val r=FloatArray(16); Matrix.setRotateM(r,0,rot,0f,1f,0f); val translated=m.copyOf(); Matrix.multiplyMM(m,0,translated,0,r,0)
            draw(m,c,cube,cubeCount,sx,sy,sz)
        }
        private fun drawCube(x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,c:FloatArray) {
            val m=FloatArray(16); Matrix.setIdentityM(m,0); Matrix.translateM(m,0,x,y,z); draw(m,c,cube,cubeCount,sx,sy,sz)
        }
        private fun draw(base:FloatArray,color:FloatArray,mesh:FloatBuffer,count:Int,sx:Float,sy:Float,sz:Float) {
            val scale=FloatArray(16); Matrix.setIdentityM(scale,0); Matrix.scaleM(scale,0,sx,sy,sz)
            val baseCopy=base.copyOf(); Matrix.multiplyMM(model,0,baseCopy,0,scale,0)
            Matrix.multiplyMM(mvp,0,vp,0,model,0)
            GLES20.glUniformMatrix4fv(modelHandle,1,false,model,0)
            GLES20.glUniformMatrix4fv(mvpHandle,1,false,mvp,0)
            GLES20.glUniform4fv(colorHandle,1,color,0)
            mesh.position(0); GLES20.glEnableVertexAttribArray(0); GLES20.glEnableVertexAttribArray(1)
            GLES20.glVertexAttribPointer(0,3,GLES20.GL_FLOAT,false,24,mesh)
            mesh.position(3); GLES20.glVertexAttribPointer(1,3,GLES20.GL_FLOAT,false,24,mesh)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,count)
            GLES20.glDisableVertexAttribArray(0); GLES20.glDisableVertexAttribArray(1)
        }
        private fun link(v:String,f:String):Int {
            fun shader(type:Int,src:String):Int { val s=GLES20.glCreateShader(type); GLES20.glShaderSource(s,src); GLES20.glCompileShader(s); return s }
            val p=GLES20.glCreateProgram(); GLES20.glAttachShader(p,shader(GLES20.GL_VERTEX_SHADER,v)); GLES20.glAttachShader(p,shader(GLES20.GL_FRAGMENT_SHADER,f))
            GLES20.glBindAttribLocation(p,0,"aPosition"); GLES20.glBindAttribLocation(p,1,"aNormal"); GLES20.glLinkProgram(p); return p
        }
        private fun makeCube():FloatBuffer {
            val faces=arrayOf(
                floatArrayOf(0f,0f,1f, -1f,-1f,1f, 1f,-1f,1f, 1f,1f,1f, -1f,1f,1f),
                floatArrayOf(0f,0f,-1f, 1f,-1f,-1f, -1f,-1f,-1f, -1f,1f,-1f, 1f,1f,-1f),
                floatArrayOf(1f,0f,0f, 1f,-1f,1f, 1f,-1f,-1f, 1f,1f,-1f, 1f,1f,1f),
                floatArrayOf(-1f,0f,0f, -1f,-1f,-1f, -1f,-1f,1f, -1f,1f,1f, -1f,1f,-1f),
                floatArrayOf(0f,1f,0f, -1f,1f,1f, 1f,1f,1f, 1f,1f,-1f, -1f,1f,-1f),
                floatArrayOf(0f,-1f,0f, -1f,-1f,-1f, 1f,-1f,-1f, 1f,-1f,1f, -1f,-1f,1f))
            val data=ArrayList<Float>()
            faces.forEach { a-> val n=floatArrayOf(a[0],a[1],a[2]); val v=(3 until 15 step 3).map { floatArrayOf(a[it],a[it+1],a[it+2]) }
                val order=listOf(0,1,2,0,2,3); order.forEach { i-> data.addAll(v[i].toList()); data.addAll(n.toList()) } }
            return buffer(data.toFloatArray())
        }
        private fun makeSphere(slices:Int,stacks:Int):FloatBuffer {
            val d=ArrayList<Float>()
            for(i in 0 until stacks) { val lat0=(-Math.PI/2+i*Math.PI/stacks).toFloat(); val lat1=(-Math.PI/2+(i+1)*Math.PI/stacks).toFloat()
                for(j in 0 until slices) { val lon0=(j*2*Math.PI/slices).toFloat(); val lon1=((j+1)*2*Math.PI/slices).toFloat()
                    val pts=listOf(point(lat0,lon0),point(lat1,lon0),point(lat1,lon1),point(lat0,lon0),point(lat1,lon1),point(lat0,lon1))
                    pts.forEach { p-> d.addAll(p.toList()); d.addAll(p.toList()) }
                }
            }
            return buffer(d.toFloatArray())
        }
        private fun point(lat:Float,lon:Float)=floatArrayOf(cos(lat)*cos(lon),sin(lat),cos(lat)*sin(lon))
        private fun buffer(data:FloatArray)=ByteBuffer.allocateDirect(data.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(data); position(0) }
    }
}
