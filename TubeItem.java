package com.fern;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.Arrays;

public class TubeItem extends Item {
    private final int gene;

    public TubeItem(int gene) {
        super(new Item.Properties().stacksTo(16));
        this.gene = gene;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int time = gene == 0 ? 600 : 1200;        // B и C дольше
            // A и C: иногда сразу два эффекта
            int count = gene != 1 && level.random.nextInt(100) < 35 ? 2 : 1;
            for (int i = 0; i < count; i++) {
                var type = FernMod.EFFECT[level.random.nextInt(FernMod.EFFECT.length)].get();
                MobEffectInstance old = player.getEffect(type);
                int tier = old == null ? 0 : Math.min(2, old.getAmplifier() + 1);
                player.addEffect(new MobEffectInstance(type, time, tier));
                player.displayClientMessage(Component.translatable("fernmod.got",
                        Component.translatable(type.getDescriptionId()), tier + 1), false);
            }

            long now = level.getGameTime();
            long[] used = Arrays.stream(player.getPersistentData().getLongArray("fernUses"))
                    .filter(t -> now - t < 3600).toArray();
            used = Arrays.copyOf(used, used.length + 1);
            used[used.length - 1] = now;
            player.getPersistentData().putLongArray("fernUses", used);
            if (used.length >= 7) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
                player.getPersistentData().putInt("fernDeath", 100);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.5f);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.success(stack);
    }
}
