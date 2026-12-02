package com.mizi.miztinker.util;

import com.mizi.miztinker.block.DiamondPortalBlock;
import com.mizi.miztinker.modifier.register.MiztinkerBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import static com.mizi.miztinker.miztinker.MODID;

@Mod.EventBusSubscriber(modid = MODID)
public class PortalFrameDetector {

    @SubscribeEvent
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof Level level)) return;

        BlockPos pos = event.getPos();

        if (isMoltenDiamond(level, pos)) {
            if (attemptActivate(level, pos, Direction.Axis.X)) return;
            attemptActivate(level, pos, Direction.Axis.Z);
        }
    }

    private static boolean attemptActivate(Level level, BlockPos pos, Direction.Axis axis) {
        var found = DiamondPortalShape.find(pos, axis,
                target -> isValidInternalSpace(level, target), target -> isDiamondFrame(level, target));
        if (found.isEmpty()) {
            return false;
        }

        DiamondPortalShape shape = found.get();
        BlockState portal = MiztinkerBlocks.DIAMOND_CONTINENT_PORTAL.get().defaultBlockState()
                .setValue(DiamondPortalBlock.AXIS, axis);
        // As with vanilla portals, fill the entire opening before neighbor-shape checks run.
        shape.forEachInterior(target -> level.setBlock(target, portal, 18));

        level.playSound(null, shape.bottomLeft(), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    private static boolean isMoltenDiamond(Level level, BlockPos pos) {
        var fluid = level.getFluidState(pos);
        if (fluid.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.FLUIDS.getKey(fluid.getType());
        return id != null && id.getPath().contains("molten_diamond");
    }

    private static boolean isValidInternalSpace(Level level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.is(MiztinkerBlocks.DIAMOND_CONTINENT_PORTAL.get())) return false;
        if (state.isAir() || state.canBeReplaced()) return true;
        return isMoltenDiamond(level, pos);
    }

    private static boolean isDiamondFrame(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE);
    }
}
