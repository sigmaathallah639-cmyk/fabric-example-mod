package dev.logger.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Auto klik kiri untuk bar mining. F8 (saat bar tampil) = nyala/mati.
@Mixin(ClientPacketListener.class)
public class TitleLogMixin {
    @Unique private static boolean aktif = true;
    @Unique private static boolean f8Ditekan = false;
    @Unique private static long klikTerakhir = 0;

    @Inject(method = "setSubtitleText", at = @At("TAIL"))
    private void mining(ClientboundSetSubtitleTextPacket packet, CallbackInfo ci) {
        String s = packet.text().getString();
        if (s.isEmpty() || s.charAt(0) != '\ue100') return;
        int penanda = s.indexOf('\ue101');
        if (penanda < 0) return;

        Minecraft mc = Minecraft.getInstance();
        boolean f8 = InputConstants.isKeyDown(mc.getWindow(), InputConstants.KEY_F8);
        if (f8 && !f8Ditekan) {
            aktif = !aktif;
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.literal("Auto mining: " + (aktif ? "NYALA" : "MATI")));
            }
        }
        f8Ditekan = f8;
        if (!aktif) return;

        // cari karakter zona oranye, lalu jumlahkan jarak dari ujung zona ke penanda
        int lebar = 0;
        int jarak = 0;
        for (int i = 1; i < penanda; i++) {
            char c = s.charAt(i);
            if (c > '\ue101' && c < '\ue110') {
                lebar = 12 * (c - '\ue100') - 20; // perkiraan: e105 = 40, e106 = 52
                jarak = 0;
            } else if (c >= '\ue210' && c <= '\ue21a') {
                jarak -= 1 << (c - '\ue210');
            } else if (c >= '\ue200' && c <= '\ue20a') {
                jarak += 1 << (c - '\ue200');
            }
        }
        if (lebar < 16) return;

        long sekarang = System.currentTimeMillis();
        if (jarak >= 6 - lebar && jarak <= -8 && sekarang - klikTerakhir > 700) {
            klikTerakhir = sekarang;
            KeyMapping.click(InputConstants.getKey("key.mouse.left"));
        }
    }
}
