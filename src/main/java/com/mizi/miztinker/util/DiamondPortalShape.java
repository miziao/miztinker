package com.mizi.miztinker.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public record DiamondPortalShape(BlockPos bottomLeft, Direction.Axis axis, int width, int height) {
    public static final int MIN_WIDTH = 2;
    public static final int MAX_WIDTH = 21;
    public static final int MIN_HEIGHT = 3;
    public static final int MAX_HEIGHT = 21;

    public DiamondPortalShape {
        bottomLeft = bottomLeft.immutable();
    }

    public static Optional<DiamondPortalShape> find(BlockPos inside, Direction.Axis axis,
                                                   Predicate<BlockPos> isInterior, Predicate<BlockPos> isFrame) {
        if (!axis.isHorizontal() || !isInterior.test(inside)) {
            return Optional.empty();
        }

        BlockPos bottom = inside.immutable();
        for (int moved = 0; moved < MAX_HEIGHT && isInterior.test(bottom.below()); moved++) {
            bottom = bottom.below();
        }
        if (!isFrame.test(bottom.below())) {
            return Optional.empty();
        }

        Direction left = axis == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        for (int moved = 0; moved < MAX_WIDTH && isInterior.test(bottom.relative(left)); moved++) {
            bottom = bottom.relative(left);
        }
        if (!isFrame.test(bottom.relative(left))) {
            return Optional.empty();
        }

        int width = 0;
        while (!isFrame.test(position(bottom, axis, width, 0))) {
            BlockPos cell = position(bottom, axis, width, 0);
            if (width == MAX_WIDTH || !isInterior.test(cell) || !isFrame.test(cell.below())) {
                return Optional.empty();
            }
            width++;
        }
        if (width < MIN_WIDTH) {
            return Optional.empty();
        }

        for (int height = 0; height <= MAX_HEIGHT; height++) {
            boolean topFrame = true;
            for (int column = 0; column < width; column++) {
                if (!isFrame.test(position(bottom, axis, column, height))) {
                    topFrame = false;
                    break;
                }
            }
            if (topFrame) {
                return height >= MIN_HEIGHT
                        ? Optional.of(new DiamondPortalShape(bottom, axis, width, height))
                        : Optional.empty();
            }
            if (height == MAX_HEIGHT
                    || !isFrame.test(position(bottom, axis, -1, height))
                    || !isFrame.test(position(bottom, axis, width, height))) {
                return Optional.empty();
            }
            for (int column = 0; column < width; column++) {
                if (!isInterior.test(position(bottom, axis, column, height))) {
                    return Optional.empty();
                }
            }
        }
        return Optional.empty();
    }

    /** Visits only the interior; frame blocks and optional corners are never replaced. */
    public void forEachInterior(Consumer<BlockPos> action) {
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                action.accept(position(bottomLeft, axis, column, row));
            }
        }
    }

    private static BlockPos position(BlockPos bottom, Direction.Axis axis, int column, int row) {
        return axis == Direction.Axis.X ? bottom.offset(column, row, 0) : bottom.offset(0, row, column);
    }
}
