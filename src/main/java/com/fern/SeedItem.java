package com.fern;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

public class SeedItem extends Item {
    private final int gene;

    public SeedItem(int gene) {
        super(new Item.Properties());
        this.gene = gene;
    }

    static int gen(ItemStack s) {
        return s.hasTag() ? Math.max(1, Math.min(10, s.getTag().getInt("gen"))) : 1;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPlaceContext place = new BlockPlaceContext(ctx);
        BlockState state = FernMod.FERN.get().defaultBlockState()
                .setValue(FernBlock.GENE, gene)
                .setValue(FernBlock.GEN, gen(ctx.getItemInHand()));
        if (!place.canPlace() || !state.canSurvive(level, place.getClickedPos())
                || !FernBlock.water(level, place.getClickedPos())) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlock(place.getClickedPos(), state, 3);
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack s, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("fernmod.gen", gen(s)));
    }
}
