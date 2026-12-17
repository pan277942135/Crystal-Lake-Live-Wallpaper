package com.example.renderer

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import com.example.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class CrystalLakeRenderer(
    private val context: Context,
    private val getMotionIntensity: () -> Float,
    private val getFlowSpeed: () -> Float,
    private val getBubbleMode: () -> Int,
    private val getIsCompareMode: () -> Boolean
) : GLSurfaceView.Renderer {

    private var program = 0
    private var textureId = 0
    private var startTime = System.currentTimeMillis()

    private val vertexData = floatArrayOf(
        -1f,  1f, 0f,  0f, 0f,
        -1f, -1f, 0f,  0f, 1f,
         1f, -1f, 0f,  1f, 1f,
        -1f,  1f, 0f,  0f, 0f,
         1f, -1f, 0f,  1f, 1f,
         1f,  1f, 0f,  1f, 0f
    )

    private lateinit var vertexBuffer: FloatBuffer

    init {
        vertexBuffer = ByteBuffer.allocateDirect(vertexData.size * 4).run {
            order(ByteOrder.nativeOrder())
            asFloatBuffer().apply {
                put(vertexData)
                position(0)
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.02f, 0.08f, 0.15f, 1.0f)
        
        val vertexShaderCode = """
            #version 300 es
            in vec4 a_Position;
            in vec2 a_TexCoord;
            out vec2 v_TexCoord;
            void main() {
                gl_Position = a_Position;
                v_TexCoord = a_TexCoord;
            }
        """.trimIndent()

        val fragmentShaderCode = """
            #version 300 es
            precision highp float;
            in vec2 v_TexCoord;
            out vec4 fragColor;
            uniform sampler2D u_Texture;
            uniform float u_Time;
            uniform float u_MotionIntensity;
            uniform float u_FlowSpeed;
            uniform int u_BubbleMode;
            uniform int u_CompareMode;

            void main() {
                float intensityNorm = u_MotionIntensity / 100.0;
                
                if (u_CompareMode == 1 || intensityNorm <= 0.001) {
                    fragColor = texture(u_Texture, v_TexCoord);
                    return;
                }

                float t = u_Time * u_FlowSpeed * 0.35;
                vec2 uv = v_TexCoord;

                // Water film wave distortion along spline/film layout
                float wave1 = sin(uv.x * 10.0 + t * 1.2) * cos(uv.y * 12.0 - t * 0.9);
                float wave2 = cos(uv.x * 14.0 - t * 0.8) * sin(uv.y * 10.0 + t * 1.1);
                vec2 distortion = vec2(wave1, wave2) * 0.010 * intensityNorm;
                
                // Top-right morning sun beam subtle pulsing
                float sunRay = (sin(t * 1.5 + uv.y * 5.0) * 0.5 + 0.5) * 0.12 * intensityNorm;

                vec2 distortedUV = uv + distortion;
                vec4 baseColor = texture(u_Texture, distortedUV);

                // Add subtle sun light beam tone in upper right
                baseColor.rgb += vec3(0.03, 0.08, 0.14) * sunRay;

                // Bubbles rendering
                if (u_BubbleMode > 0) {
                    int bubbleCount = (u_BubbleMode == 1) ? 4 : 12;
                    for (int i = 1; i <= 15; i++) {
                        if (i > bubbleCount) break;
                        float fi = float(i);
                        float bx = fract(sin(fi * 123.45) * 437.58);
                        float speed = 0.12 + fract(sin(fi * 56.78) * 123.4) * 0.35;
                        float by = fract(1.0 - mod(t * speed * 0.2 + fract(sin(fi * 91.12) * 99.9), 1.0));
                        bx += sin(t * 2.0 + fi) * 0.02 * intensityNorm;

                        vec2 pos = vec2(bx, by);
                        float dist = distance(uv, pos);
                        float radius = 0.012 + 0.018 * fract(sin(fi * 33.3) * 55.5);

                        if (dist < radius) {
                            float edge = smoothstep(radius, radius - 0.003, dist);
                            float highlight = smoothstep(radius * 0.5, 0.0, distance(uv, pos - vec2(radius * 0.2, radius * 0.2)));
                            vec3 bubbleColor = vec3(0.7, 0.88, 1.0) * edge * 0.4 + vec3(1.0) * highlight * 0.8;
                            baseColor.rgb = mix(baseColor.rgb, bubbleColor, edge * 0.7);
                        }
                    }
                }

                fragColor = baseColor;
            }
        """.trimIndent()

        val vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, fragmentShaderCode)

        program = GLES30.glCreateProgram().also {
            GLES30.glAttachShader(it, vertexShader)
            GLES30.glAttachShader(it, fragmentShader)
            GLES30.glLinkProgram(it)
        }

        val textureIds = IntArray(1)
        GLES30.glGenTextures(1, textureIds, 0)
        textureId = textureIds[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.lake_reference)
        if (bitmap != null) {
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
            bitmap.recycle()
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(program)

        val time = (System.currentTimeMillis() - startTime) / 1000.0f

        val timeHandle = GLES30.glGetUniformLocation(program, "u_Time")
        val motionHandle = GLES30.glGetUniformLocation(program, "u_MotionIntensity")
        val flowHandle = GLES30.glGetUniformLocation(program, "u_FlowSpeed")
        val bubbleHandle = GLES30.glGetUniformLocation(program, "u_BubbleMode")
        val compareHandle = GLES30.glGetUniformLocation(program, "u_CompareMode")

        GLES30.glUniform1f(timeHandle, time)
        GLES30.glUniform1f(motionHandle, getMotionIntensity())
        GLES30.glUniform1f(flowHandle, getFlowSpeed())
        GLES30.glUniform1i(bubbleHandle, getBubbleMode())
        GLES30.glUniform1i(compareHandle, if (getIsCompareMode()) 1 else 0)

        val positionHandle = GLES30.glGetAttribLocation(program, "a_Position")
        val texCoordHandle = GLES30.glGetAttribLocation(program, "a_TexCoord")

        vertexBuffer.position(0)
        GLES30.glEnableVertexAttribArray(positionHandle)
        GLES30.glVertexAttribPointer(positionHandle, 3, GLES30.GL_FLOAT, false, 5 * 4, vertexBuffer)

        vertexBuffer.position(3)
        GLES30.glEnableVertexAttribArray(texCoordHandle)
        GLES30.glVertexAttribPointer(texCoordHandle, 2, GLES30.GL_FLOAT, false, 5 * 4, vertexBuffer)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        val texHandle = GLES30.glGetUniformLocation(program, "u_Texture")
        GLES30.glUniform1i(texHandle, 0)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)

        GLES30.glDisableVertexAttribArray(positionHandle)
        GLES30.glDisableVertexAttribArray(texCoordHandle)
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        return GLES30.glCreateShader(type).also { shader ->
            GLES30.glShaderSource(shader, shaderCode)
            GLES30.glCompileShader(shader)
        }
    }
}
