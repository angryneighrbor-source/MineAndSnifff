package com.fern;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FernMod.ID)
public class Dealer {
    static class Houses extends SavedData {
        ListTag list = new ListTag();
        static Houses load(CompoundTag t) {
            Houses h = new Houses();
            h.list = t.getList("list", Tag.TAG_LONG);
            return h;
        }
        @Override
        public CompoundTag save(CompoundTag t) {
            t.put("list", list);
            return t;
        }
    }

    // рядом с деревней строится дом торговца (один на 300 блоков)
    @SubscribeEvent
    public static void findVillage(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 100 != 0) return;
        ServerLevel level = p.serverLevel();
        if (level.dimension() != Level.OVERWORLD) return;
        var villagers = level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(48),
                v -> !v.getTags().contains("fernDealer") && !v.getTags().contains("fernTemp"));
        if (villagers.isEmpty()) return;
        BlockPos village = villagers.get(0).blockPosition();
        Houses houses = level.getDataStorage().computeIfAbsent(Houses::load, Houses::new, "fern_houses");
        for (Tag t : houses.list) {
            if (BlockPos.of(((LongTag) t).getAsLong()).distSqr(village) < 300 * 300) return;
        }
        int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,-1},{1,-1},{-1,1}};
        for (int dist = 28; dist <= 52; dist += 12) {
            for (int[] d : dirs) {
                int x = village.getX() + d[0] * dist, z = village.getZ() + d[1] * dist;
                if (!level.hasChunkAt(new BlockPos(x, village.getY(), z))) continue;
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + 3, z + 3) - 1;
                if (!free(level, x, ground, z)) continue;
                BlockPos at = build(level, x, ground, z);
                houses.list.add(LongTag.valueOf(at.asLong()));
                houses.setDirty();
                p.sendSystemMessage(Component.literal("Дом специального жителя: X " + at.getX() + " Y " + at.getY() + " Z " + at.getZ()));
                return;
            }
        }
    }

    static boolean free(ServerLevel level, int x, int ground, int z) {
        for (BlockPos p : BlockPos.betweenClosed(x, ground + 1, z, x + 6, ground + 4, z + 6)) {
            if (!level.getBlockState(p).canBeReplaced()) return false;
        }
        return true;
    }

    static BlockPos build(ServerLevel level, int x, int ground, int z) {
        boolean under = ground - 5 > level.getMinBuildHeight() + 1;
        int floor = under ? ground - 5 : ground;
        for (int dx = 0; dx <= 6; dx++) for (int dy = 0; dy <= 4; dy++) for (int dz = 0; dz <= 6; dz++) {
            boolean shell = dx == 0 || dx == 6 || dz == 0 || dz == 6 || dy == 0 || dy == 4;
            BlockState s = shell ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
            level.setBlock(new BlockPos(x + dx, floor + dy, z + dz), s, 3);
        }
        level.setBlock(new BlockPos(x + 3, floor + 4, z + 3), Blocks.GLOWSTONE.defaultBlockState(), 3);
        if (under) {
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
            for (int y = floor + 1; y <= ground; y++) level.setBlock(new BlockPos(x + 1, y, z + 3), ladder, 3);
        } else {
            for (int y = floor + 1; y <= floor + 2; y++) level.setBlock(new BlockPos(x + 3, y, z), Blocks.AIR.defaultBlockState(), 3);
        }
        spawnDealer(level, x + 4.5, floor + 1, z + 4.5);
        return new BlockPos(x + 3, floor + 1, under ? z + 3 : z);
    }

    static CompoundTag stack(String id, int n) {
        CompoundTag t = new CompoundTag();
        t.putString("id", id);
        t.putByte("Count", (byte) n);
        return t;
    }

    static void offer(ListTag list, String buy, int buyN, String sell, int sellN) {
        CompoundTag t = new CompoundTag();
        t.put("buy", stack(buy, buyN));
        t.put("sell", stack(sell, sellN));
        t.putInt("maxUses", 999999);
        list.add(t);
    }

    static Entity spawn(ServerLevel level, CompoundTag tag, double x, double y, double z) {
        Entity e = EntityType.loadEntityRecursive(tag, level, en -> {
            en.moveTo(x, y, z, 0, 0);
            return en;
        });
        if (e != null) level.addFreshEntity(e);
        return e;
    }

    static CompoundTag villager(String name, String profession, String scoreTag) {
        CompoundTag t = new CompoundTag();
        t.putString("id", "minecraft:villager");
        t.putString("CustomName", Component.Serializer.toJson(Component.literal(name)));
        ListTag tags = new ListTag();
        tags.add(StringTag.valueOf(scoreTag));
        t.put("Tags", tags);
        CompoundTag data = new CompoundTag();
        data.putString("profession", profession);
        data.putString("type", "minecraft:swamp");
        data.putInt("level", 5);
        t.put("VillagerData", data);
        t.putBoolean("PersistenceRequired", true);
        return t;
    }

    static void spawnDealer(ServerLevel level, double x, double y, double z) {
        CompoundTag t = villager("Специальный житель", "minecraft:nitwit", "fernDealer");
        t.putBoolean("NoAI", true);
        t.putBoolean("Invulnerable", true);
        ListTag list = new ListTag();
        String em = "minecraft:emerald";
        offer(list, "fernmod:tube_a", 1, em, 4);
        offer(list, "fernmod:tube_b", 1, em, 6);
        offer(list, "fernmod:tube_c", 1, em, 10);
        offer(list, em, 3, "fernmod:seed_a", 1);
        offer(list, em, 5, "fernmod:seed_b", 1);
        offer(list, em, 9, "fernmod:seed_c", 1);
        offer(list, em, 6, "fernmod:tube_a", 1);
        offer(list, em, 7, "fernmod:tube_b", 1);
        offer(list, em, 12, "fernmod:tube_c", 1);
        CompoundTag offers = new CompoundTag();
        offers.put("Recipes", list);
        t.put("Offers", offers);
        spawn(level, t, x, y, z);
    }

    static boolean carries(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            for (int g = 0; g < 3; g++) {
                if (s.is(FernMod.LEAVES[g].get()) || s.is(FernMod.TUBES[g].get())) return true;
            }
        }
        return false;
    }

    static BlockPos outdoorFern(ServerLevel level, BlockPos c) {
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-12, -4, -12), c.offset(12, 4, 12))) {
            if (level.getBlockState(p).is(FernMod.FERN.get()) && !FernBlock.enclosed(level, p)) return p.immutable();
        }
        return null;
    }

    // куст на улице или папоротник у игрока на улице: через 10 секунд полиция
    @SubscribeEvent
    public static void patrol(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        ServerLevel level = p.serverLevel();
        var data = p.getPersistentData();
        // посажено не в подвале: через 20 секунд точно
        BlockPos fern = outdoorFern(level, p.blockPosition());
        if (fern == null) {
            data.remove("fernSeen");
        } else {
            int seen = data.getInt("fernSeen") + 1;
            data.putInt("fernSeen", seen);
            if (seen == 1) p.sendSystemMessage(Component.literal("Твой куст заметили! Полиция будет через 20 секунд!"));
            if (seen >= 20) {
                data.remove("fernSeen");
                police(level, fern, p);
                return;
            }
        }
        // носишь с собой по улице: каждые 30 секунд шанс 20%
        if (level.canSeeSky(p.blockPosition().above()) && carries(p)) {
            int time = data.getInt("fernCarry") + 1;
            if (time >= 30) {
                time = 0;
                if (level.random.nextInt(100) < 20) police(level, p.blockPosition(), p);
            }
            data.putInt("fernCarry", time);
        }
    }

    @SubscribeEvent
    public static void hello(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        e.getEntity().sendSystemMessage(Component.literal("FernMod 1.8 загружен"));
    }

    // случайные товары: меняются раз в 5 минут
    @SubscribeEvent
    public static void restock(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Villager v) || !v.getTags().contains("fernDealer")) return;
        if (!(v.level() instanceof ServerLevel level) || v.isTrading()) return;
        long now = level.getGameTime();
        var data = v.getPersistentData();
        var offers = v.getOffers();
        if (offers.size() > 9 && now - data.getLong("fernStock") < 6000) return;
        while (offers.size() > 9) offers.remove(offers.size() - 1);
        ListTag list = new ListTag();
        String[] genes = {"a", "b", "c"};
        int[] seedPrice = {3, 5, 9}, tubePrice = {6, 7, 12};
        for (String kind : new String[]{"seed_", "tube_"}) {
            int roll = level.random.nextInt(100);
            int g = roll < 50 ? 0 : roll < 85 ? 1 : 2;   // C попадается реже
            int price = (kind.equals("seed_") ? seedPrice[g] : tubePrice[g]) - 1 - level.random.nextInt(2);
            offer(list, "minecraft:emerald", price, "fernmod:" + kind + genes[g], 1);
        }
        for (int i = 0; i < list.size(); i++) {
            offers.add(new net.minecraft.world.item.trading.MerchantOffer(list.getCompound(i)));
        }
        data.putLong("fernStock", now);
    }

    // ударил торговца: два голема за спиной
    @SubscribeEvent
    public static void attack(AttackEntityEvent e) {
        if (!e.getTarget().getTags().contains("fernDealer")) return;
        e.setCanceled(true);
        Player p = e.getEntity();
        if (!(p.level() instanceof ServerLevel level)) return;
        if (!level.getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(32),
                g -> g.getTags().contains("fernGolem")).isEmpty()) return;
        Vec3 look = p.getLookAngle();
        Vec3 back = new Vec3(-look.x, 0, -look.z).normalize().scale(2);
        for (int side = -1; side <= 1; side += 2) {
            IronGolem g = EntityType.IRON_GOLEM.create(level);
            if (g == null) continue;
            g.moveTo(p.getX() + back.x + side * 0.7, p.getY(), p.getZ() + back.z, p.getYRot(), 0);
            g.addTag("fernGolem");
            g.getPersistentData().putInt("fernLife", 1200);
            g.setPersistentAngerTarget(p.getUUID());
            g.setRemainingPersistentAngerTime(1200);
            g.setTarget(p);
            level.addFreshEntity(g);
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            p.serverLevel().getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(64),
                    g -> g.getTags().contains("fernGolem")).forEach(Entity::discard);
        }
    }

    // временные големы и полицейские исчезают
    @SubscribeEvent
    public static void life(LivingEvent.LivingTickEvent e) {
        var en = e.getEntity();
        if (en.level().isClientSide || !en.getPersistentData().contains("fernLife")) return;
        int left = en.getPersistentData().getInt("fernLife") - 1;
        en.getPersistentData().putInt("fernLife", left);
        if (left <= 0) en.discard();
    }

    static void police(ServerLevel level, BlockPos pos, Player player) {
        for (int i = 0; i < 2; i++) {
            Entity cop = spawn(level, villager("Полиция", "minecraft:armorer", "fernTemp"),
                    pos.getX() + 0.5 + (i == 0 ? 1.5 : -1.5), pos.getY(), pos.getZ() + 0.5);
            if (cop != null) cop.getPersistentData().putInt("fernLife", 200);
        }
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-16, -4, -16), pos.offset(16, 4, 16))) {
            if (level.getBlockState(p).is(FernMod.FERN.get()) && !FernBlock.enclosed(level, p)) level.removeBlock(p, false);
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof BlockItem && !(s.getItem() instanceof SeedItem)) s.shrink((s.getCount() + 1) / 2);
        }
        for (int i = 0; i < 3; i++) {
            for (var item : new net.minecraft.world.item.Item[]{FernMod.LEAVES[i].get(), FernMod.SEEDS[i].get(), FernMod.TUBES[i].get()}) {
                player.getInventory().clearOrCountMatchingItems(st -> st.is(item), -1, player.inventoryMenu.getCraftSlots());
            }
        }
        player.sendSystemMessage(Component.literal("Полиция забрала папоротник и половину твоих блоков!"));
    }
}
