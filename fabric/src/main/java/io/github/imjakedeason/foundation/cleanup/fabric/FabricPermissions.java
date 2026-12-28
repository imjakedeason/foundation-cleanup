package io.github.imjakedeason.foundation.cleanup.fabric;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permissions;

/**
 * Who may use the admin commands. Kept in its own small file because Minecraft changes this API
 * between versions (26.4 needs a different form), so only this file differs per version.
 */
final class FabricPermissions {

    private FabricPermissions() { }

    /** Singleplayer: always. Otherwise: operators with command level 2 (gamemaster) or higher. */
    static boolean canUse(CommandSourceStack source) {
        return source.getServer().isSingleplayer()
                || source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }
}
