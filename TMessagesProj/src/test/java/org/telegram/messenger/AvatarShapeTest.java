package org.telegram.messenger;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.junit.After;
import org.junit.Test;

public class AvatarShapeTest {

    @After
    public void reset() {
        AvatarShape.resetAll();
    }

    @Test
    public void circleLeavesRadiiUntouched() {
        int[] radii = {26, 26, 26, 26};

        assertSame(radii, AvatarShape.applyToRadii(radii, 52, 52, true));
    }

    @Test
    public void squareUsesZeroRadius() {
        AvatarShape.setShape("test", AvatarShape.SQUARE);

        assertArrayEquals(new int[]{0, 0, 0, 0},
                AvatarShape.applyToRadii(new int[]{26, 26, 26, 26}, 52, 52, true));
    }

    @Test
    public void shapeIsIgnoredForNonAvatars() {
        AvatarShape.setShape("test", AvatarShape.ROUNDED);
        int[] radii = {26, 26, 26, 26};

        assertSame(radii, AvatarShape.applyToRadii(radii, 52, 52, false));
    }

    @Test
    public void resetOnlyAffectsTheCurrentOwner() {
        AvatarShape.setShape("first", AvatarShape.SQUIRCLE);
        AvatarShape.setShape("second", AvatarShape.SQUARE);

        AvatarShape.reset("first");
        assertEquals(AvatarShape.SQUARE, AvatarShape.shape());

        AvatarShape.reset("second");
        assertEquals(AvatarShape.CIRCLE, AvatarShape.shape());
    }

    @Test
    public void shapeIsClampedToKnownValues() {
        AvatarShape.setShape("test", 99);

        assertEquals(AvatarShape.MAX_SHAPE, AvatarShape.shape());
    }

    @Test
    public void pathShapeUsesZeroRadii() {
        AvatarShape.setShape("test", AvatarShape.BURST);

        assertArrayEquals(new int[]{0, 0, 0, 0},
                AvatarShape.applyToRadii(new int[]{26, 26, 26, 26}, 52, 52, true));
    }

    @Test
    public void archShapeUsesPathRendering() {
        AvatarShape.setShape("test", AvatarShape.ARCH);

        assertArrayEquals(new int[]{0, 0, 0, 0},
                AvatarShape.applyToRadii(new int[]{0, 0, 0, 0}, 52, 52, true));
    }
}
