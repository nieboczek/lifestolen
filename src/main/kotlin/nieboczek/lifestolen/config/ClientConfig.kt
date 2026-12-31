package nieboczek.lifestolen.config

import nieboczek.lifestolen.config.serializer.base.BooleanSerializer
import nieboczek.lifestolen.config.serializer.base.ClassSerializer
import nieboczek.lifestolen.config.serializer.base.ListSerializer
import nieboczek.lifestolen.config.serializer.base.StringSerializer

/** Access instance at [nieboczek.lifestolen.Lifestolen.cfg] */
class ClientConfig {
    // Populate with default values
    var friends = mutableListOf<String>()
    var favoriteModules = mutableListOf<String>()
    var commandPrefix = "."
    var transformInput = true

    companion object {
        const val ID: String = "Client"

        val serializer = ClassSerializer { ClientConfig() }
            .field("Friends", ListSerializer(StringSerializer()), { it.friends }, { c, v -> c.friends = v })
            .field("FavoriteModules", ListSerializer(StringSerializer()), { it.favoriteModules }, { c, v -> c.favoriteModules = v })
            .field("CommandPrefix", StringSerializer(), { it.commandPrefix }, { c, v -> c.commandPrefix = v })
            .field("TransformInput", BooleanSerializer(), { it.transformInput }, { c, v -> c.transformInput = v })
    }
}
