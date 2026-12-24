package com.chesy.atomworks.content.accelerator;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import java.util.Locale;

/** The two open sides of a beam pipe. */
public enum BeamShape implements StringRepresentable {
    NORTH_SOUTH(Direction.NORTH, Direction.SOUTH),
    EAST_WEST(Direction.EAST, Direction.WEST),
    NORTH_EAST(Direction.NORTH, Direction.EAST),
    SOUTH_EAST(Direction.SOUTH, Direction.EAST),
    SOUTH_WEST(Direction.SOUTH, Direction.WEST),
    NORTH_WEST(Direction.NORTH, Direction.WEST);

    public final Direction first;
    public final Direction second;

    BeamShape(Direction first, Direction second) {
        this.first = first;
        this.second = second;
    }

    /** Both sides have to be horizontal and different. */
    public static BeamShape of(Direction a, Direction b) {
        for (BeamShape shape : values()) {
            if (a != b && shape.has(a) && shape.has(b)) {
                return shape;
            }
        }
        throw new IllegalArgumentException("No beam pipe between " + a + " and " + b);
    }

    public static BeamShape straight(Direction.Axis axis) {
        return axis == Direction.Axis.X ? EAST_WEST : NORTH_SOUTH;
    }

    public boolean has(Direction side) {
        return side == first || side == second;
    }

    public Direction other(Direction side) {
        return side == first ? second : first;
    }

    public boolean isStraight() {
        return first == second.getOpposite();
    }

    public BeamShape rotate(Rotation rotation) {
        return of(rotation.rotate(first), rotation.rotate(second));
    }

    public BeamShape mirror(Mirror mirror) {
        return of(mirror.mirror(first), mirror.mirror(second));
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
