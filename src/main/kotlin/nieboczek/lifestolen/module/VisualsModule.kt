package nieboczek.lifestolen.module

object VisualsModule : Module("Visuals", Category.VISUALS) {
    val noVignette by boolean("No Vignette", true)

    val noItemSwitchAnimation by boolean("No Item Switch Animation", false)
    val itemOffsetX by float("Item Offset X", 0.56f, -4f..4f, step = 0.01f)
    val itemOffsetY by float("Item Offset Y", 0f, -2.5f..2.5f, step = 0.01f)
    val itemOffsetZ by float("Item Offset Z", 0f, -3f..0f, step = 0.01f)
}
