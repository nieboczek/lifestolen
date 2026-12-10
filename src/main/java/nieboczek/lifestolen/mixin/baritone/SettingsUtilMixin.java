package nieboczek.lifestolen.mixin.baritone;

import baritone.api.Settings;
import baritone.api.utils.SettingsUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(SettingsUtil.class)
public class SettingsUtilMixin {
    /**
     * @author nieboczek
     * @reason Settings are loaded from ClientConfig instead.
     */
    @Overwrite
    public static void readAndApply(Settings settings, String fileName) {
        // Settings are loaded from ClientConfig instead.
    }

    /**
     * @author nieboczek
     * @reason Settings are loaded from ClientConfig instead.
     */
    @Overwrite
    public static synchronized void save(Settings settings) {
        // Settings are saved to ClientConfig instead.
    }
}
