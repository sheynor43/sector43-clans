package io.github.sheynor43.clans.mixin;

import io.github.sheynor43.clans.NameWhitelist;
import java.net.SocketAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Проверка вайтлиста по нику при входе. Тот же метод, которым ваниль проверяет баны и свой whitelist,
 * так что игрок отключается до появления в мире и в чате. PlayerNegotiationEvent в NeoForge 26.1 не вызывается.
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "canPlayerLogin", at = @At("HEAD"), cancellable = true)
    private void sector43clans$nameWhitelist(SocketAddress address, NameAndId nameAndId, CallbackInfoReturnable<Component> cir) {
        Component reason = NameWhitelist.check((PlayerList) (Object) this, nameAndId);
        if (reason != null) {
            cir.setReturnValue(reason);
        }
    }
}
