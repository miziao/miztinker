package com.mizi.miztinker.block;

import com.mizi.miztinker.modifier.register.MiztinkerBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.jetbrains.annotations.Nullable;

public class MaimaiFullBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, MaimaiCabinetShape.PARTS - 1);

    public MaimaiFullBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0f)
                .noOcclusion()
                .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return MaimaiCabinetShape.part(state.getValue(FACING), state.getValue(PART));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? MiztinkerBlocks.MAIMAI_FULL_BE.get().create(pos, state) : null;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return hasRoom(context.getLevel(), context.getClickedPos(), state, context) ? state : null;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        // Reflection swaps the two columns; move the origin with them so all twelve parts stay connected.
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(PART, state.getValue(PART) ^ 1);
    }

    private boolean hasRoom(Level level, BlockPos origin, BlockState state, @Nullable BlockPlaceContext context) {
        for (int part = 0; part < MaimaiCabinetShape.PARTS; part++) {
            BlockPos pos = origin.offset(MaimaiCabinetShape.offset(state.getValue(FACING), part));
            BlockState current = level.getBlockState(pos);
            BlockState expected = state.setValue(PART, part);
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (current.equals(expected)) continue;
            if (!current.getFluidState().isEmpty()
                    || !(context == null ? current.canBeReplaced() : current.canBeReplaced(context))) return false;
            if (context != null && !level.isUnobstructed(expected, pos, CollisionContext.empty())) return false;
        }
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        assemble(level, pos, state);
    }

    private void assemble(Level level, BlockPos pos, BlockState state) {
        for (int part = 1; part < MaimaiCabinetShape.PARTS; part++) {
            level.setBlock(pos.offset(MaimaiCabinetShape.offset(state.getValue(FACING), part)), state.setValue(PART, part), UPDATE_ALL);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Old saves contain only the origin block. Fill free space without overwriting an existing build.
        if (state.getValue(PART) == 0 && hasRoom(level, pos, state, null)) assemble(level, pos, state);
    }

    private BlockPos origin(BlockPos pos, BlockState state) {
        return pos.subtract(MaimaiCabinetShape.offset(state.getValue(FACING), state.getValue(PART)));
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(PART) != 0) {
            BlockPos origin = origin(pos, state);
            BlockState root = level.getBlockState(origin);
            if (root.equals(state.setValue(PART, 0))) {
                if (!player.isCreative()) dropResources(root, level, origin, level.getBlockEntity(origin), player, player.getMainHandItem());
                level.removeBlock(origin, false);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockPos origin = origin(pos, state);
            if (state.getValue(PART) != 0) {
                if (level.getBlockState(origin).equals(state.setValue(PART, 0))) level.destroyBlock(origin, true);
            } else {
                for (int part = 1; part < MaimaiCabinetShape.PARTS; part++) {
                    BlockPos other = origin.offset(MaimaiCabinetShape.offset(state.getValue(FACING), part));
                    if (level.getBlockState(other).equals(state.setValue(PART, part))) {
                        level.setBlock(other, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return this.getShape(state, world, pos, context);
    }
}
