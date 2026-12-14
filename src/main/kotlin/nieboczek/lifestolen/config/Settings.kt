package nieboczek.lifestolen.config

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.block.Block
import nieboczek.lifestolen.config.serializer.base.*
import nieboczek.lifestolen.config.serializer.minecraft.ResourceSerializer
import nieboczek.lifestolen.titleCaseToPascalCase
import kotlin.reflect.KProperty

abstract class Setting<T>(val name: String, val default: T, val serializer: Serializer<T>) {
    val id = name.titleCaseToPascalCase()
    var value = default

    operator fun getValue(thisRef: Any?, property: KProperty<*>): T {
        return value
    }

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        this.value = value
    }
}

class KeybindSetting : Setting<Int>("Keybind", 0, IntSerializer())

class NumberSetting<T : Comparable<T>>(
    name: String,
    default: T,
    val allowed: ClosedRange<T>,
    val suffix: String,
    val step: T,
    serializer: Serializer<T>,
) : Setting<T>(name, default, serializer)

class IntRangeSetting(
    name: String,
    default: IntRange,
    val allowed: IntRange,
    val suffix: String = "",
    val step: Int,
) : Setting<IntRange>(name, default, IntRangeSerializer())

class BooleanSetting(name: String, default: Boolean) : Setting<Boolean>(name, default, BooleanSerializer())

class EnumSetting<T>(name: String, default: T) :
    Setting<T>(name, default, EnumSerializer(default)) where T : Enum<T>, T : EnumSerializer.Serializable<T>

class ColorSetting(name: String, default: Int) : Setting<Int>(name, default, IntSerializer())

class BlockListSetting(name: String, default: MutableList<Block>) :
    Setting<MutableList<Block>>(name, default, ListSerializer(ResourceSerializer(BuiltInRegistries.BLOCK)))
