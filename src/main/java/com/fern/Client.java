package com.fern;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FernMod.ID, value = Dist.CLIENT)
public class Client {
    static final KeyMapping INFO = new KeyMapping("key.fernmod.info", InputConstants.KEY_G, "itemGroup.fernmod");

    @Mod.EventBusSubscriber(modid = FernMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Keys {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(INFO);
        }
    }

    static MobEffectInstance dizzy() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : mc.player.getEffect(FernMod.DIZZY.get());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null) return;
        while (INFO.consumeClick()) {
            if (!(mc.hitResult instanceof BlockHitResult hit)) continue;
            BlockState s = mc.level.getBlockState(hit.getBlockPos());
            if (!s.is(FernMod.FERN.get())) continue;
            String gene = new String[]{"A", "B", "C"}[s.getValue(FernBlock.GENE)];
            mc.player.displayClientMessage(Component.translatable("fernmod.info",
                    gene, s.getValue(FernBlock.GEN), s.getValue(FernBlock.AGE)), true);
        }
    }

    @SubscribeEvent
    public static void angles(ViewportEvent.ComputeCameraAngles e) {
        MobEffectInstance d = dizzy();
        if (d == null) return;
        float t = (float) (System.currentTimeMillis() % 100000) / 700f;
        e.setRoll((float) Math.sin(t) * 8f * (d.getAmplifier() + 1));
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        if (dizzy() == null) return;
        double t = (System.currentTimeMillis() % 100000) / 900.0;
        e.setFOV(e.getFOV() + Math.sin(t) * 15);
    }

    @SubscribeEvent
    public static void colors(RenderGuiEvent.Post e) {
        if (dizzy() == null) return;
        int[] c = {0x30FF0000, 0x3000FF00, 0x300000FF, 0x30FF00FF};
        int color = c[(int) (System.currentTimeMillis() / 2000 % c.length)];
        var win = Minecraft.getInstance().getWindow();
        e.getGuiGraphics().fill(0, 0, win.getGuiScaledWidth(), win.getGuiScaledHeight(), color);
    }

    // от 2 трубочек подряд меняется управление
    @SubscribeEvent
    public static void controls(MovementInputUpdateEvent e) {
        MobEffectInstance d = dizzy();
        if (d == null || d.getAmplifier() < 2) return;
        Input in = e.getInput();
        in.leftImpulse = -in.leftImpulse;
        in.forwardImpulse = -in.forwardImpulse;
    }
}
