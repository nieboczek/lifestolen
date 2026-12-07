package nieboczek.lifestolen.gui.render

import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.gui.render.RoundedRectRenderState.Companion.format

object GuiRenderPipelines {
    val roundedRectPipeline = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Lifestolen.identifier("pipeline/rounded_rect"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader(Lifestolen.identifier("core/rounded_rect"))
            .withFragmentShader(Lifestolen.identifier("core/rounded_rect"))
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT)).withVertexBinding(0, format)
            .withPrimitiveTopology(PrimitiveTopology.QUADS).build()
    )

    val colorPickerPipeline = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Lifestolen.identifier("pipeline/color_picker"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader(Lifestolen.identifier("core/color_picker"))
            .withFragmentShader(Lifestolen.identifier("core/color_picker"))
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, ColorPickerRenderState.format)
            .withPrimitiveTopology(PrimitiveTopology.QUADS).build()
    )
}
