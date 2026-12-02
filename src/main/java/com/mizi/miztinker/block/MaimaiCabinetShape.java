package com.mizi.miztinker.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A two-by-two floor pad, two cabinets and their overhead displays, split into local block shapes. */
public final class MaimaiCabinetShape {
    public static final int PARTS = 12;
    private static final VoxelShape[][] SHAPES = new VoxelShape[4][PARTS];
    private static final AABB[] BOUNDS = new AABB[4];

    static {
        VoxelShape north = Shapes.empty();
        for (double[] box : new double[][]{
                {0, 0, 0, 32, 1, 32},
                {0.5, 1, 12, 15.5, 32, 31.5}, {16.5, 1, 12, 31.5, 32, 31.5},
                {15.5, 1, 14, 16.5, 32, 31},
                {1, 15, 9.5, 15, 30, 12}, {17, 15, 9.5, 31, 30, 12},
                {1, 32, 18, 15, 38, 31.5}, {17, 32, 18, 31, 38, 31.5},
                {0, 38, 18, 32, 42, 32}}) {
            north = Shapes.or(north, Shapes.box(box[0] / 16, box[1] / 16, box[2] / 16,
                    box[3] / 16, box[4] / 16, box[5] / 16));
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape rotated = Shapes.empty();
            for (AABB box : north.toAabbs()) {
                double[] a = rotate(facing, box.minX, box.minZ);
                double[] b = rotate(facing, box.maxX, box.maxZ);
                rotated = Shapes.or(rotated, Shapes.box(Math.min(a[0], b[0]), box.minY, Math.min(a[1], b[1]),
                        Math.max(a[0], b[0]), box.maxY, Math.max(a[1], b[1])));
            }
            int index = facing.get2DDataValue();
            BOUNDS[index] = rotated.bounds();
            for (int part = 0; part < PARTS; part++) {
                BlockPos offset = offset(facing, part);
                SHAPES[index][part] = Shapes.join(rotated.move(-offset.getX(), -offset.getY(), -offset.getZ()),
                        Shapes.block(), BooleanOp.AND).optimize();
            }
        }
    }

    private MaimaiCabinetShape() {}

    private static double[] rotate(Direction facing, double x, double z) {
        return switch (facing) {
            case SOUTH -> new double[]{1 - x, 1 - z};
            case WEST -> new double[]{z, 1 - x};
            case EAST -> new double[]{1 - z, x};
            default -> new double[]{x, z};
        };
    }

    public static BlockPos offset(Direction facing, int part) {
        return BlockPos.ZERO.relative(facing.getClockWise(), part % 2)
                .relative(facing.getOpposite(), part / 2 % 2).above(part / 4);
    }

    public static VoxelShape part(Direction facing, int part) { return SHAPES[facing.get2DDataValue()][part]; }

    public static AABB bounds(Direction facing) { return BOUNDS[facing.get2DDataValue()]; }
}
