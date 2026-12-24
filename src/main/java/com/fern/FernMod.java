package com.fern;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(FernMod.ID)
public class FernMod {
    public static final String ID = "fernmod";
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Block> LAMP = BLOCKS.register("purple_lamp",
            () -> new Block(BlockBehaviour.Properties.of().strength(1f).lightLevel(s -> 15)));
    public static final RegistryObject<Block> HEATER = BLOCKS.register("heater",
            () -> new Block(BlockBehaviour.Properties.of().strength(2f).lightLevel(s -> 7)));
    public static final RegistryObject<Block> FERN = BLOCKS.register("magic_fern",
            () -> new FernBlock(BlockBehaviour.Properties.of().noCollission().instabreak().noLootTable().randomTicks()));

    public static final RegistryObject<Item> LAMP_ITEM = ITEMS.register("purple_lamp", () -> new BlockItem(LAMP.get(), new Item.Properties()));
    public static final RegistryObject<Item> HEATER_ITEM = ITEMS.register("heater", () -> new BlockItem(HEATER.get(), new Item.Properties()));

    @SuppressWarnings("unchecked")
    public static final RegistryObject<Item>[] SEEDS = new RegistryObject[3];
    @SuppressWarnings("unchecked")
    public static final RegistryObject<Item>[] LEAVES = new RegistryObject[3];
    @SuppressWarnings("unchecked")
    public static final RegistryObject<Item>[] TUBES = new RegistryObject[3];

    static {
        String[] n = {"a", "b", "c"};
        for (int i = 0; i < 3; i++) {
            final int gene = i;
            SEEDS[i] = ITEMS.register("seed_" + n[i], () -> new SeedItem(gene));
            LEAVES[i] = ITEMS.register("leaf_" + n[i], () -> new Item(new Item.Properties()));
            TUBES[i] = ITEMS.register("tube_" + n[i], () -> new TubeItem(gene));
        }
    }

    public static final RegistryObject<MobEffect> DIZZY = EFFECTS.register("dizzy", DizzyEffect::new);

    static class DizzyEffect extends MobEffect {
        DizzyEffect() { super(MobEffectCategory.NEUTRAL, 0xAA44FF); }
    }

    static {
        TABS.register("tab", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.fernmod"))
                .icon(() -> new ItemStack(LAMP_ITEM.get()))
                .displayItems((p, out) -> ITEMS.getEntries().forEach(e -> out.accept(e.get())))
                .build());
    }

    public FernMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        TABS.register(bus);
    }
}
