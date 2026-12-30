package dev.logger.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

// Hanya mencatat title, subtitle, dan action bar. Tidak mengklik apa pun.
@Mixin(ClientPacketListener.class)
public class TitleLogMixin {
    @Inject(method = "setTitleText", at = @At("TAIL"))
    private void logTitle(ClientboundSetTitleTextPacket packet, CallbackInfo ci) {
        tulis("TITLE", packet.text());
    }

    @Inject(method = "setSubtitleText", at = @At("TAIL"))
    private void logSubtitle(ClientboundSetSubtitleTextPacket packet, CallbackInfo ci) {
        tulis("SUBTITLE", packet.text());
    }

    @Inject(method = "setActionBarText", at = @At("TAIL"))
    private void logActionBar(ClientboundSetActionBarTextPacket packet, CallbackInfo ci) {
        tulis("ACTIONBAR", packet.text());
    }

    @Unique
    private static void tulis(String jenis, Component teks) {
        StringBuilder out = new StringBuilder();
        out.append(System.currentTimeMillis()).append(' ').append(jenis).append(' ');
        for (char c : teks.toString().toCharArray()) {
            if (c >= 32 && c < 127) out.append(c);
            else out.append(String.format("\\u%04x", (int) c));
        }
        out.append('\n');
        try {
            Files.writeString(Path.of("title-log.txt"), out, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
