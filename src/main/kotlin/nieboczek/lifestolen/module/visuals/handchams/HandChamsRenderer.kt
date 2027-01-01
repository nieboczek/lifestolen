package nieboczek.lifestolen.module.visuals.handchams

import com.mojang.blaze3d.buffers.Std140Builder
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTextureView
import net.minecraft.client.Minecraft
import org.joml.Vector4f
import org.joml.Vector4fc
import org.lwjgl.system.MemoryStack
import java.util.*
import kotlin.math.max

object HandChamsRenderer {
    private data class TextureBinding(
        val name: String,
        val view: GpuTextureView,
        val linear: Boolean,
    )

    private val mc get() = Minecraft.getInstance()
    private var handsBuffer: RenderTarget? = null
    private var motionBuffer: RenderTarget? = null
    private var tempMotionBuffer: RenderTarget? = null
    private val bloomBuffers = ArrayList<RenderTarget?>()
    private var sceneCopy: TextureTarget? = null
    private var lastDrawTime = 0L
    private var capturing = false

    fun beginCapture() {
        if (!HandChamsModule.shouldRender()) return
        val hands = getHandsBuffer()
        clearBuffer(hands)
        capturing = true
    }

    fun replaceColor(original: GpuTextureView): GpuTextureView {
        if (!HandChamsModule.shouldRender()) return original
        return getHandsBuffer().getColorTextureView()!!
    }

    fun replaceDepth(original: GpuTextureView): GpuTextureView {
        if (!HandChamsModule.shouldRender()) return original
        return getHandsBuffer().getDepthTextureView()!!
    }

    fun finishCapture() {
        if (!capturing) return
        capturing = false
        draw()
    }

    fun clearBuffers() {
        capturing = false
        handsBuffer?.destroyBuffers()
        motionBuffer?.destroyBuffers()
        tempMotionBuffer?.destroyBuffers()
        for (buffer in bloomBuffers) buffer?.destroyBuffers()
        bloomBuffers.clear()
        sceneCopy?.destroyBuffers()
        handsBuffer = null
        motionBuffer = null
        tempMotionBuffer = null
        sceneCopy = null
        lastDrawTime = 0L
    }

    private fun getHandsBuffer(): RenderTarget {
        val width = mc.window.width.coerceAtLeast(1)
        val height = mc.window.height.coerceAtLeast(1)
        val depthFormat = mc.gameRenderer.mainRenderTarget().getDepthTexture()!!.format
        handsBuffer = fitTarget(
            handsBuffer,
            "Lifestolen shader hand",
            width,
            height,
            depthFormat
        )
        return handsBuffer!!
    }

    private fun fitTarget(
        buffer: RenderTarget?,
        name: String,
        width: Int,
        height: Int,
        depthFormat: GpuFormat?,
    ): RenderTarget {
        if (buffer == null) {
            return TextureTarget(name, width, height, GpuFormat.RGBA8_UNORM, depthFormat)
        }
        if (buffer.width != width || buffer.height != height) {
            buffer.resize(width, height)
            clearBuffer(buffer)
        }
        return buffer
    }

    private fun clearBuffer(buffer: RenderTarget) {
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        val depth = buffer.getDepthTexture()
        if (depth != null) {
            encoder.clearColorAndDepthTextures(
                buffer.getColorTexture()!!,
                Vector4f(0f, 0f, 0f, 0f),
                depth,
                0.0
            )
        } else {
            encoder.clearColorTexture(
                buffer.getColorTexture()!!,
                Vector4f(0f, 0f, 0f, 0f)
            )
        }
    }

    private fun draw() {
        if (!HandChamsModule.shouldRender()) return
        val hands = handsBuffer ?: return
        val module = HandChamsModule
        val main = mc.gameRenderer.mainRenderTarget()
        val width = main.width
        val height = main.height
        if (width <= 0 || height <= 0) return

        val blur = module.blurStrength > 0f
        val translucent = blur || module.itemOpacity < 1f
        val background = if (blur) captureScene(main) else null
        val backgroundTexture = background?.getColorTextureView() ?: hands.getColorTextureView()!!

        val themeColor = module.color
        val r = ((themeColor shr 16) and 0xFF) / 255f
        val g = ((themeColor shr 8) and 0xFF) / 255f
        val b = (themeColor and 0xFF) / 255f

        val basePipeline = if (translucent) HandChamsPipelines.baseTranslucent else HandChamsPipelines.baseReplace

        runPass(
            basePipeline,
            main,
            64,
            { u ->
                u.putFloat(module.itemOpacity)
                u.putFloat(module.blurStrength)
                u.putVec2(width.toFloat(), height.toFloat())
            },
            listOf(
                TextureBinding("inTexture", hands.getColorTextureView()!!, true),
                TextureBinding("bgTexture", backgroundTexture, true)
            )
        )

        if (module.glowRadius > 0) renderKawaseBloom(hands, main, r, g, b)
    }

    private fun renderKawaseBloom(
        input: RenderTarget,
        main: RenderTarget,
        r: Float,
        g: Float,
        b: Float,
    ) {
        val module = HandChamsModule
        val iterations = module.glowRadius.coerceIn(1, 5)
        val width = mc.window.width
        val height = mc.window.height
        while (bloomBuffers.size < iterations) bloomBuffers.add(null)

        var source: RenderTarget = input
        for (i in 0 until iterations) {
            val targetWidth = max(1, width shr (i + 1))
            val targetHeight = max(1, height shr (i + 1))
            val target = fitTarget(
                bloomBuffers[i],
                "Lifestolen shader hand bloom $i",
                targetWidth,
                targetHeight,
                null
            )
            bloomBuffers[i] = target
            val offset = 1f + i
            runPass(
                HandChamsPipelines.kawaseDown,
                target,
                16,
                {
                    it.putVec2(offset, offset)
                    it.putVec2(0.5f / target.width, 0.5f / target.height)
                },
                listOf(TextureBinding("inTexture", source.getColorTextureView()!!, true))
            )
            source = target
        }

        if (iterations > 1) {
            for (i in iterations - 2 downTo 0) {
                val target = bloomBuffers[i] ?: continue
                val offset = 2f + i
                runPass(
                    HandChamsPipelines.kawaseUp,
                    target,
                    32,
                    {
                        it.putVec2(offset, offset)
                        it.putVec2(0.5f / target.width, 0.5f / target.height)
                        it.putVec3(1f, 1f, 1f)
                    },
                    listOf(TextureBinding("inTexture", source.getColorTextureView()!!, true))
                )
                source = target
            }
        }

        for (inner in booleanArrayOf(false, true)) {
            if (inner && module.innerGlowExposure <= 0f) continue
            if (!inner && module.outerGlowExposure <= 0f) continue

            val pipeline = if (inner) HandChamsPipelines.innerGlow else HandChamsPipelines.outerGlow
            val exposure = if (inner) module.innerGlowExposure else module.outerGlowExposure

            runPass(
                pipeline,
                main,
                48,
                {
                    it.putVec3(r, g, b)
                    it.putVec3(r, g, b)
                    it.putFloat(exposure)
                    it.putInt(if (module.useHandColorAsGlow) 1 else 0)
                },
                listOf(
                    TextureBinding("bloomTexture", source.getColorTextureView()!!, true),
                    TextureBinding("maskTexture", input.getColorTextureView()!!, true)
                )
            )
        }
    }

    private fun captureScene(source: RenderTarget): TextureTarget {
        var copy = sceneCopy
        if (copy == null) {
            copy = TextureTarget(
                "Lifestolen shader hand background",
                source.width,
                source.height,
                source.getColorTexture()!!.getFormat(),
                null
            )
            sceneCopy = copy
        } else if (copy.width != source.width || copy.height != source.height) {
            copy.resize(source.width, source.height)
        }
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
            source.getColorTexture()!!,
            copy.getColorTexture()!!,
            0,
            0,
            0,
            0,
            0,
            source.width,
            source.height
        )
        return copy
    }

    private fun runPass(
        pipeline: RenderPipeline,
        target: RenderTarget,
        blockSize: Int,
        writeUniforms: (Std140Builder) -> Unit,
        textures: List<TextureBinding>,
    ) {
        val device = RenderSystem.getDevice()
        val byteBuffer = ByteBufferBuilder(256)
        try {
            val builder = BufferBuilder(
                byteBuffer,
                PrimitiveTopology.QUADS,
                DefaultVertexFormat.POSITION_TEX
            )
            builder.addVertex(-1f, -1f, 0f).setUv(0f, 0f)
            builder.addVertex(1f, -1f, 0f).setUv(1f, 0f)
            builder.addVertex(1f, 1f, 0f).setUv(1f, 1f)
            builder.addVertex(-1f, 1f, 0f).setUv(0f, 1f)
            val mesh = builder.buildOrThrow()
            try {
                val vertexBuffer = device.createBuffer(
                    { "Lifestolen shader hand quad" },
                    GpuBuffer.USAGE_VERTEX,
                    mesh.vertexBuffer()
                )
                try {
                    val uniformBuffer = createUniformBuffer(blockSize, writeUniforms)
                    try {
                        val state = mesh.drawState()
                        val sequential = RenderSystem.getSequentialBuffer(state.primitiveTopology())
                        val indexBuffer = sequential.getBuffer(state.indexCount())
                        device.createCommandEncoder().createRenderPass(
                            { "Lifestolen shader hand" },
                            target.getColorTextureView()!!,
                            Optional.empty<Vector4fc>()
                        ).use { pass ->
                            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline))
                            pass.setUniform("EffectData", uniformBuffer)
                            for (texture in textures) {
                                val sampler = RenderSystem.getSamplerCache().getClampToEdge(
                                    if (texture.linear) FilterMode.LINEAR else FilterMode.NEAREST
                                )
                                pass.setUniform(texture.name, texture.view, sampler)
                            }
                            pass.setVertexBuffer(0, vertexBuffer.slice())
                            pass.setIndexBuffer(indexBuffer, sequential.type())
                            pass.drawIndexed(state.indexCount(), 1, 0, 0, 0)
                        }
                    } finally {
                        uniformBuffer.close()
                    }
                } finally {
                    vertexBuffer.close()
                }
            } finally {
                mesh.close()
            }
        } finally {
            byteBuffer.close()
        }
    }

    private fun createUniformBuffer(
        blockSize: Int,
        writeUniforms: (Std140Builder) -> Unit,
    ): GpuBuffer {
        val stack = MemoryStack.stackPush()
        try {
            val bytes = stack.calloc(blockSize)
            val builder = Std140Builder.intoBuffer(bytes)
            writeUniforms(builder)
            bytes.position(0)
            bytes.limit(blockSize)
            return RenderSystem.getDevice().createBuffer(
                { "Lifestolen shader hand uniforms" },
                GpuBuffer.USAGE_UNIFORM,
                bytes
            )
        } finally {
            stack.pop()
        }
    }
}
