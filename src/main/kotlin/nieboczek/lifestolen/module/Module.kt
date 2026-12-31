package nieboczek.lifestolen.module

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.Minecraft
import nieboczek.lifestolen.config.*
import nieboczek.lifestolen.config.serializer.base.DoubleSerializer
import nieboczek.lifestolen.config.serializer.base.EnumSerializer
import nieboczek.lifestolen.config.serializer.base.FloatSerializer
import nieboczek.lifestolen.config.serializer.base.IntSerializer
import nieboczek.lifestolen.gui.notification.Notifications
import nieboczek.lifestolen.titleCaseToPascalCase

abstract class Module(val name: String, val category: Category, enabledByDefault: Boolean = false) {
    val id = name.titleCaseToPascalCase()
    val mc = Minecraft.getInstance()
    val player get() = mc.player!!
    val settings = mutableListOf<Setting<*>>()

    private var enabled by boolean("Enabled", enabledByDefault)
    private var keybind by addSetting(KeybindSetting())
    private var bindHeld = false

    open fun tick() {}
    open fun render3d() {}
    open fun enable() {}
    open fun disable() {}

    fun isEnabled() = enabled
    fun isDisabled() = !enabled

    fun setBind(keycode: Int) {
        keybind = keycode
    }

    fun handleBindPress() {
        if (keybind <= 0) {
            bindHeld = false
            return
        }

        val pressed = InputConstants.isKeyDown(keybind)
        val shouldToggle = pressed && !bindHeld
        bindHeld = pressed

        if (shouldToggle) {
            toggle()
            Notifications.addModuleToggleNotification(this)
        }
    }

    fun toggle() {
        enabled = !enabled
        if (enabled) enable() else disable()
    }

    fun intRange(
        name: String, default: IntRange, allowed: IntRange, suffix: String = "", step: Int = 1
    ) = addSetting(IntRangeSetting(name, default, allowed, suffix, step))

    fun int(name: String, default: Int, allowed: IntRange, suffix: String = "", step: Int = 1) =
        addSetting(NumberSetting(name, default, allowed, suffix, step, IntSerializer()))

    fun double(
        name: String,
        default: Double,
        allowed: ClosedFloatingPointRange<Double>,
        suffix: String = "",
        step: Double = 1.0
    ) = addSetting(NumberSetting(name, default, allowed, suffix, step, DoubleSerializer()))

    fun boolean(name: String, default: Boolean = true) = addSetting(BooleanSetting(name, default))

    fun float(
        name: String, default: Float, allowed: ClosedFloatingPointRange<Float>, suffix: String = "", step: Float = 1f
    ) = addSetting(NumberSetting(name, default, allowed, suffix, step, FloatSerializer()))

    fun <T> enum(name: String, default: T) where T : Enum<T>, T : EnumSerializer.Serializable<T> =
        addSetting(EnumSetting(name, default))

    fun color(name: String, default: Int = -1) = addSetting(ColorSetting(name, default))

    fun <T> addSetting(setting: Setting<T>) = setting.also { settings.add(it) }

    enum class Category {
        COMBAT, MOVEMENT, VISUALS;

        override fun toString() = when (this) {
            COMBAT -> "Combat"
            MOVEMENT -> "Movement"
            VISUALS -> "Visuals"
        }
    }
}
