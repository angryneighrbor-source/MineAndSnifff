package com.fern;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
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

    static int tier(int fx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        MobEffectInstance e = mc.player.getEffect(FernMod.EFFECT[fx].get());
        return e == null ? 0 : e.getAmplifier() + 1;
    }

    static final String[] SHADERS = {"color_convolve", "invert", "deconverge"};
    static int shader = 0;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null) return;
        int t = tier(1);
        if (t > 0 && (t != shader || mc.gameRenderer.currentEffect() == null)) {
            mc.gameRenderer.loadEffect(new ResourceLocation("shaders/post/" + SHADERS[t - 1] + ".json"));
        } else if (t == 0 && shader != 0) {
            mc.gameRenderer.shutdownEffect();
        }
        shader = t;
        while (INFO.consumeClick()) {
            if (!(mc.hitResult instanceof BlockHitResult hit)) continue;
            BlockState s = mc.level.getBlockState(hit.getBlockPos());
            if (!s.is(FernMod.FERN.get())) continue;
            String gene = new String[]{"A", "B", "C"}[s.getValue(FernBlock.GENE)];
            mc.player.displayClientMessage(Component.translatable("fernmod.info",
                    gene, s.getValue(FernBlock.GEN), s.getValue(FernBlock.AGE)), true);
        }
    }

    static List<Method> movers;
    static Method mover;

    // сдвигает камеру вперёд на d блоков
    static void forward(Camera cam, double d) {
        try {
            if (movers == null) {
                movers = new ArrayList<>();
                for (Method m : Camera.class.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 3 && p[0] == double.class && p[1] == double.class && p[2] == double.class
                            && m.getReturnType() == void.class) {
                        m.setAccessible(true);
                        movers.add(m);
                    }
                }
            }
            if (mover != null) {
                mover.invoke(cam, d, 0.0, 0.0);
                return;
            }
            // ищем нужный метод: move сдвигает ровно на d, setPosition телепортирует
            if (Math.abs(d) < 0.5) return;
            for (Method m : movers) {
                Vec3 old = cam.getPosition();
                m.invoke(cam, d, 0.0, 0.0);
                if (Math.abs(cam.getPosition().distanceTo(old) - Math.abs(d)) < 0.01) {
                    mover = m;
                    return;
                }
                m.invoke(cam, old.x, old.y, old.z);
            }
        } catch (ReflectiveOperationException ex) {
            movers = List.of();
        }
    }

    @SubscribeEvent
    public static void angles(ViewportEvent.ComputeCameraAngles e) {
        double t = (System.currentTimeMillis() % 1000000) / 1000.0;
        int swing = tier(2), far = tier(3), spin = tier(4), shake = tier(6);
        double move = 0;
        if (swing > 0) move += Math.sin(t * 2.5) * 1.5 * swing;
        if (far > 0) move += 5 * far;
        if (move != 0) forward(e.getCamera(), move);
        if (spin > 0) e.setRoll(e.getRoll() + (float) (Math.sin(t * spin) * 25 * spin));
        if (shake > 0) {
            e.setYaw(e.getYaw() + (float) (Math.sin(t * 23) * 2 * shake));
            e.setPitch(e.getPitch() + (float) (Math.cos(t * 31) * 2 * shake));
        }
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        int z = tier(5);
        if (z == 0) return;
        double t = (System.currentTimeMillis() % 1000000) / 900.0;
        e.setFOV(e.getFOV() + Math.sin(t * z) * 18 * z);
    }

    @SubscribeEvent
    public static void controls(MovementInputUpdateEvent e) {
        int t = tier(0);
        if (t == 0) return;
        Input in = e.getInput();
        in.leftImpulse = -in.leftImpulse;
        if (t >= 2) in.forwardImpulse = -in.forwardImpulse;
        if (t >= 3 && System.currentTimeMillis() % 3000 < 150) in.jumping = true;
    }

    @Mod.EventBusSubscriber(modid = FernMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Colors {
        @SubscribeEvent
        public static void block(RegisterColorHandlersEvent.Block e) {
            e.register((state, level, pos, i) -> level == null || pos == null ? 0x7CBD6B
                    : BiomeColors.getAverageGrassColor(level, pos), FernMod.FERN.get());
        }

        @SubscribeEvent
        public static void item(RegisterColorHandlersEvent.Item e) {
            for (int i = 0; i < 3; i++) e.register((stack, layer) -> 0x7CBD6B, FernMod.LEAVES[i].get());
        }
    }
}
