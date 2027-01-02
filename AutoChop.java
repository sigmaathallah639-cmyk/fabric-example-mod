package id.autochop;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class AutoChop implements ClientModInitializer {
    // Koordinat acuan dari layar 1920x1080
    private static final int BORDER_Y = 571, CURSOR_Y = 551, ZONE_Y = 590;
    private static final int X0 = 445, X1 = 1515;
    private static final double LEAD = 0.06;          // detik; atur kalau telat/kecepetan
    private static final long COOLDOWN = 350_000_000L; // nanodetik

    private boolean on, busy;
    private long lastClick, prevTime;
    private double prevX = -1, speed;
    private int zoneA = -1, zoneB = -1;

    @Override
    public void onInitializeClient() {
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.autochop.toggle", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F8, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) {
                on = !on;
                reset();
                if (mc.player != null)
                    mc.player.sendOverlayMessage(Component.literal("Auto Chop: " + (on ? "ON" : "OFF")));
            }
        });

        // dipanggil tiap frame; membaca gambar frame sebelumnya
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("autochop", "scan"), (graphics, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!on || busy || mc.player == null || mc.gui.screen() != null) return;
            busy = true;
            Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), img -> {
                try (img) {
                    scan(mc, img);
                } finally {
                    busy = false;
                }
            });
        });
    }

    private void reset() {
        prevX = -1;
        speed = 0;
        zoneA = zoneB = -1;
    }

    /** Nilai kanal paling gelap pada koordinat acuan (tinggi = putih). */
    private static int bright(NativeImage img, int x, int y) {
        int c = img.getPixel(x * img.getWidth() / 1920, y * img.getHeight() / 1080);
        return Math.min((c >> 16) & 255, Math.min((c >> 8) & 255, c & 255));
    }

    private void scan(Minecraft mc, NativeImage img) {
        int border = 0;
        for (int x = X0; x < X1; x++)
            if (bright(img, x, BORDER_Y) > 180) border++;
        if (border < (X1 - X0) * 0.9) { reset(); return; } // bar tidak ada

        int sum = 0, count = 0, a = -1, b = -1;
        for (int x = 430; x < 1530; x++)
            if (bright(img, x, CURSOR_Y) > 200) { sum += x; count++; }
        for (int x = X0; x < X1; x++)
            if (bright(img, x, ZONE_Y) > 220) { if (a < 0) a = x; b = x; }

        if (a >= 0 && b - a >= 25 && b - a <= 70) { zoneA = a; zoneB = b; }
        if (count == 0 || count >= 40) return;

        double x = (double) sum / count;
        long now = System.nanoTime();
        if (x != prevX) {
            speed = prevX < 0 ? 0 : (x - prevX) / Math.max((now - prevTime) / 1e9, 0.001);
            prevX = x;
            prevTime = now;
        }
        double future = x + speed * LEAD;
        if (zoneA >= 0 && future >= zoneA && future <= zoneB && now - lastClick > COOLDOWN) {
            KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack));
            lastClick = now;
        }
    }
}
