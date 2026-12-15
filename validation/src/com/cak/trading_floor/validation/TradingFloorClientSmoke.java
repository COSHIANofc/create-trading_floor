package com.cak.trading_floor.validation;

import java.nio.file.Path;

import com.cak.trading_floor.TFExpectPlatform;
import com.cak.trading_floor.registry.TFRegistry;
import com.mojang.blaze3d.platform.NativeImage;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** A real graphical startup and normal GUI item-render check; no world is opened. */
public class TradingFloorClientSmoke implements ClientModInitializer {
    private int frames;
    private boolean shown;
    private boolean finished;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (finished) return;
            try {
                if (!shown && client.screen instanceof TitleScreen && client.getOverlay() == null) {
                    String version = FabricLoader.getInstance().getModContainer("create").orElseThrow()
                        .getMetadata().getVersion().getFriendlyString();
                    if (!version.equals(System.getProperty("smoke.createVersion")))
                        throw new AssertionError("Unexpected Create client version " + version);
                    if (client.getItemRenderer().getModel(TFRegistry.TRADING_DEPOT.asStack(), null, null, 0)
                        == client.getModelManager().getMissingModel())
                        throw new AssertionError("Trading Depot inventory model is missing");
                    if (TFExpectPlatform.animationTicks() < 0)
                        throw new AssertionError("Fabric animation clock unavailable");
                    shown = true;
                    client.setScreen(new Screen(Component.literal("Trading Floor compatibility smoke check")) {
                        @Override
                        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                            renderBackground(graphics);
                            graphics.drawString(font, "Create Fabric 6.0.8.1 / Trading Floor", 24, 24, 0xffffff);
                            graphics.drawString(font, "Production JAR: Trading Depot inventory model", 24, 48, 0xffffff);
                            graphics.renderItem(TFRegistry.TRADING_DEPOT.asStack(), 48, 80);
                            super.render(graphics, mouseX, mouseY, partialTick);
                        }
                    });
                }
                if (shown && ++frames == 8) {
                    try (NativeImage image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
                        image.writeToFile(Path.of(System.getProperty("smoke.screenshot")));
                    }
                    System.out.println("TF_CLIENT_SMOKE PASS real client startup, baked item model, GUI rendering, Fabric clock");
                    finished = true;
                    client.stop();
                }
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.out.println("TF_CLIENT_SMOKE FAIL");
                finished = true;
                Minecraft.getInstance().stop();
            }
        });
    }
}
