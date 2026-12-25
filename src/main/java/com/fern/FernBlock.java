package com.fern;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public class FernBlock extends BushBlock {
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 3);
    public static final IntegerProperty GENE = IntegerProperty.create("gene", 0, 2);
    public static final IntegerProperty GEN = IntegerProperty.create("gen", 1, 10);

    public FernBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(GENE, 0).setValue(GEN, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AGE, GENE, GEN);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isSolidRender(level, pos);
    }

    private static boolean near(Level level, BlockPos pos, Block block) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -2, -4), pos.offset(4, 4, 4))) {
            BlockState s = level.getBlockState(p);
            if (s.is(block) && (!s.hasProperty(LampBlock.LIT) || s.getValue(LampBlock.LIT))) return true;
        }
        return false;
    }

    static final int ROOM = 400;

    private static boolean wall(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.hasProperty(BlockStateProperties.OPEN)) return !s.getValue(BlockStateProperties.OPEN);
        return s.getBlock() instanceof CrossCollisionBlock || s.isCollisionShapeFullBlock(level, p);
    }

    // подвал: комната, закрытая со всех сторон (не больше ROOM блоков внутри)
    static boolean enclosed(Level level, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start.immutable());
        queue.add(start.immutable());
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            if (level.canSeeSky(p)) return false;
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (wall(level, n) || !seen.add(n)) continue;
                if (seen.size() > ROOM) return false;
                queue.add(n);
            }
        }
        return true;
    }

    static boolean water(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 0, 2))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBiome(pos).value().coldEnoughToSnow(pos) && !near(level, pos, FernMod.HEATER.get())) {
            level.destroyBlock(pos, false);
            return;
        }
        int age = state.getValue(AGE);
        if (age < 3 && enclosed(level, pos) && water(level, pos) && near(level, pos, FernMod.LAMP.get()) && random.nextInt(3) == 0) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 2);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack tool = player.getItemInHand(hand);
        if (!tool.is(Items.SHEARS) || state.getValue(AGE) < 3) return InteractionResult.PASS;
        if (!level.isClientSide) {
            for (int i = 0; i < 2; i++) {
                int gene = state.getValue(GENE);
                if (gene < 2 && level.random.nextInt(100) < 15) gene++;
                ItemStack leaf = new ItemStack(FernMod.LEAVES[gene].get());
                leaf.getOrCreateTag().putInt("gen", state.getValue(GEN));
                Block.popResource(level, pos, leaf);
            }
            level.removeBlock(pos, false);
            level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1f, 1f);
        }
        return InteractionResult.SUCCESS;
    }
}
