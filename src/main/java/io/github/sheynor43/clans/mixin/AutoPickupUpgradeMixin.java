package io.github.sheynor43.clans.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Traveler's Backpack 11.2.10: автоподбор у рюкзака на земле пытается вставить пустой стак
 * (предмет, который уже подобрали в этом тике) и роняет сервер
 * "Expected resource to be non-empty: minecraft:air". Пустые предметы пропускаем.
 * Если мода рюкзаков нет, миксин не применяется.
 */
@Pseudo
@Mixin(targets = "com.tiviacz.travelersbackpack.inventory.upgrades.pickup.AutoPickupUpgrade")
public abstract class AutoPickupUpgradeMixin {
    @Inject(method = "tryPickup(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void sector43clans$skipEmpty(ItemEntity itemEntity, Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (itemEntity.getItem().isEmpty() || itemEntity.isRemoved()) {
            cir.setReturnValue(false);
        }
    }
}
