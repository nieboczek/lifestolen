package nieboczek.lifestolen.config.serializer.base

import nieboczek.lifestolen.config.serializer.SerializerException
import nieboczek.lifestolen.config.serializer.lang.SerializedStringBuilder
import nieboczek.lifestolen.config.serializer.lang.TokenStream
import nieboczek.lifestolen.config.serializer.lang.TokenType
import kotlin.enums.EnumEntries

class EnumSerializer<T>(
    /** Any enum member, for use to access values at all times */
    private val member: T
) : Serializer<T>() where T : Enum<T>, T : EnumSerializer.Serializable<T> {
    override fun serialize(value: T, builder: SerializedStringBuilder) {
        builder.text(value.string)
    }

    override fun deserialize(stream: TokenStream): T {
        val id = stream.nextTokenText(TokenType.IDENTIFIER)
        for (value in member.values) {
            if (value.string == id) return value
        }
        throw SerializerException("Invalid enum value: \"$id\"")
    }

    interface Serializable<T : Enum<T>> {
        val string: String
        val values: EnumEntries<T>
    }
}
