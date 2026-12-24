package com.fern;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FernMod.ID)
public class Events {
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        int left = e.player.getPersistentData().getInt("fernDeath");
        if (left <= 0) return;
        if (left % 15 == 0) {
            e.player.level().playSound(null, e.player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2f, 1f);
        }
        e.player.getPersistentData().putInt("fernDeath", left - 1);
        if (left == 1) {
            e.player.getPersistentData().remove("fernUses");
            e.player.hurt(e.player.damageSources().magic(), Float.MAX_VALUE);
        }
    }

    // семечко получает следующее поколение
    @SubscribeEvent
    public static void crafted(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.getCrafting().getItem() instanceof SeedItem)) return;
        int max = 0;
        for (int i = 0; i < e.getInventory().getContainerSize(); i++) {
            ItemStack s = e.getInventory().getItem(i);
            if (s.hasTag()) max = Math.max(max, s.getTag().getInt("gen"));
        }
        if (max > 0) e.getCrafting().getOrCreateTag().putInt("gen", Math.min(10, max + 1));
    }
}
