package nieboczek.lifestolen.module

import nieboczek.lifestolen.module.util.Renderer3d

object ChinaHatModule : Module("China Hat", Category.VISUALS) {
    val renderOnSelf by boolean("Render On Self")
    val renderOnOthers by boolean("Render On Others")
    val color by color("Color")

    private const val HAT_RADIUS = 0.55f
    private const val HAT_HEIGHT = 0.35f
    private const val HAT_OFFSET = 0.05
    private const val HAT_SEGMENTS = 32

    override fun render3d() {
        val level = mc.level ?: return
        val cameraPos = mc.entityRenderDispatcher.camera?.position() ?: return

        for (target in level.players()) {
            if (!target.isAlive) continue

            val isSelf = target == mc.player
            if (isSelf && (!renderOnSelf || mc.options.cameraType.isFirstPerson)) continue
            if (!isSelf && !renderOnOthers) continue

            val pos = Renderer3d.computeSmoothRelativeToCameraPos(
                target.oldPosition(), target.position(), cameraPos
            )
            val headTop = target.getDimensions(target.pose).height() + HAT_OFFSET

            Renderer3d.renderConeFill(
                HAT_RADIUS,
                HAT_HEIGHT,
                HAT_SEGMENTS,
                color,
                pos.add(0.0, headTop, 0.0)
            )
        }
    }
}
