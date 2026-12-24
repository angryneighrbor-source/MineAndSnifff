package com.fern;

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
            int power = gene == 1 ? 0 : 1;            // A и C сильнее
            int time = gene == 0 ? 400 : 1200;        // B и C дольше
            MobEffectInstance old = player.getEffect(FernMod.DIZZY.get());
            int stacked = old == null ? power : Math.min(5, old.getAmplifier() + 1);
            player.addEffect(new MobEffectInstance(FernMod.DIZZY.get(), time, stacked));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, time, power));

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
