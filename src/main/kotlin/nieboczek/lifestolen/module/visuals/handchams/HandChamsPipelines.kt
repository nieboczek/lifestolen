package nieboczek.lifestolen.module.visuals.handchams

import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.pipeline.*
import net.minecraft.client.renderer.RenderPipelines
import nieboczek.lifestolen.Lifestolen
import java.util.*

object HandChamsPipelines {
    private val maskedGlowBlend = BlendFunction(
        BlendFactor.SRC_ALPHA,
        BlendFactor.ONE,
        BlendFactor.ZERO,
        BlendFactor.ONE
    )
    private val replaceBlend = BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)

    val baseTranslucent = screenPipeline(
        "hand_base_translucent", "hand_base",
        layout("inTexture", "bgTexture"),
        BlendFunction.TRANSLUCENT
    )

    val baseReplace = screenPipeline(
        "hand_base_replace", "hand_base",
        layout("inTexture", "bgTexture"),
        replaceBlend
    )

    val kawaseDown = screenPipeline(
        "hand_kawase_down", "hand_kawase_down",
        layout("inTexture")
    )

    val kawaseUp = screenPipeline(
        "hand_kawase_up", "hand_kawase_up",
        layout("inTexture")
    )

    val outerGlow = screenPipeline(
        "hand_outer_glow", "hand_outer_glow",
        layout("bloomTexture", "maskTexture"),
        maskedGlowBlend
    )

    val innerGlow = screenPipeline(
        "hand_inner_glow", "hand_inner_glow",
        layout("bloomTexture", "maskTexture"),
        maskedGlowBlend
    )

    private fun layout(vararg samplers: String): BindGroupLayout =
        BindGroupLayout.builder()
            .withUniform("EffectData", UniformType.UNIFORM_BUFFER)
            .apply { samplers.forEach { withUniform(it, UniformType.COMBINED_IMAGE_SAMPLER) } }
            .build()

    private fun screenPipeline(
        pipelineName: String,
        shaderName: String,
        bindGroupLayout: BindGroupLayout,
        blend: BlendFunction? = null,
    ): RenderPipeline = RenderPipelines.register(
        RenderPipeline.builder()
            .withLocation(Lifestolen.identifier("pipeline/$pipelineName"))
            .withVertexShader(Lifestolen.identifier("core/$shaderName"))
            .withFragmentShader(Lifestolen.identifier("core/$shaderName"))
            .withBindGroupLayout(bindGroupLayout)
            .withColorTargetState(
                if (blend == null) ColorTargetState.DEFAULT else ColorTargetState(blend)
            )
            .withDepthStencilState(Optional.empty<DepthStencilState>())
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build()
    )
}
