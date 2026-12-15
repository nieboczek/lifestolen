package nieboczek.lifestolen.config.serializer.base

import nieboczek.lifestolen.config.serializer.SerializerException
import nieboczek.lifestolen.config.serializer.lang.SerializedStringBuilder
import nieboczek.lifestolen.config.serializer.lang.TokenStream
import nieboczek.lifestolen.config.serializer.lang.TokenType
import nieboczek.lifestolen.titleCaseToPascalCase
import kotlin.enums.EnumEntries

class EnumSerializer<T>(
    /** Any enum member. Used for access to other enum's members */
    member: T
) : Serializer<T>() where T : Enum<T>, T : EnumSerializer.Serializable<T> {
    private val members = member.getMembers().associateBy { it.string.titleCaseToPascalCase() }

    override fun serialize(value: T, builder: SerializedStringBuilder) {
        builder.text(value.string.titleCaseToPascalCase())
    }

    override fun deserialize(stream: TokenStream): T {
        val id = stream.nextTokenText(TokenType.IDENTIFIER)
        return members[id] ?: throw SerializerException("Invalid enum value: \"$id\"")
    }

    interface Serializable<T : Enum<T>> {
        val string: String
        fun getMembers(): EnumEntries<T>
    }
}
