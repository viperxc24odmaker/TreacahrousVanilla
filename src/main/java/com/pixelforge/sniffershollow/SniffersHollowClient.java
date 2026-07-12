package com.pixelforge.sniffershollow;

import com.pixelforge.sniffershollow.client.HollowCameraLock;
import com.pixelforge.sniffershollow.client.HollowConfigScreen;
import com.pixelforge.sniffershollow.config.HollowConfig;
import com.pixelforge.sniffershollow.entity.HollowSnifferEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.AxolotlEntityRenderer;
import net.minecraft.client.render.entity.SnifferEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class SniffersHollowClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(SniffersHollow.HOLLOW_SNIFFER, SnifferEntityRenderer::new);
        EntityRendererRegistry.register(SniffersHollow.STALKING_AXLE, AxolotlEntityRenderer::new);

        KeyBinding configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sniffers_hollow.open_config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.category.sniffers_hollow"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (configKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new HollowConfigScreen());
                }
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof HollowSnifferEntity
                    && HollowConfig.INSTANCE.lockCameraOnHit) {
                HollowCameraLock.lock(entity, 140);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(HollowCameraLock::tick);
    }
}
