package id.incursion;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class IncursionClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Cfg.load(FabricLoader.getInstance().getConfigDir().resolve("incursion"));
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("incursion", "main"));
        KeyMapping key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.incursion.panel", InputConstants.Type.KEYSYM, InputConstants.KEY_I, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Cinematic.active() && (client.level == null || client.player == null || !client.player.isAlive()))
                Cinematic.stop();
            while (key.consumeClick()) {
                if (Cinematic.active()) Cinematic.stop();
                else client.gui.setScreen(new PanelScreen());
            }
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(Cinematic::render);
    }
}
