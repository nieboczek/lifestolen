package nieboczek.lifestolen.mixin.baritone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;

// No clue why is this obfuscated.
@Mixin(targets = "baritone.a")
public class NoDirectoryCreationMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;createDirectories(Ljava/nio/file/Path;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;"))
    private Path init(Path dir, FileAttribute<?>[] attrs) {
        return dir;
    }
}
