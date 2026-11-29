package net.migueel26.faunaandorchestra.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public class ModKeyMappings {
    public static final String CATEGORY = "key.categories.faunaandorchestra";

    /** Writes the whole dialogue line at once, then moves on to the next one. */
    public static final KeyMapping ADVANCE_DIALOGUE = new KeyMapping(
            "key.faunaandorchestra.advance_dialogue",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_ENTER,
            CATEGORY
    );
}
