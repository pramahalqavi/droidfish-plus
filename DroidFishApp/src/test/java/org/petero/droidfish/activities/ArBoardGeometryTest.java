package org.petero.droidfish.activities;

import org.junit.Test;
import static org.junit.Assert.*;

public class ArBoardGeometryTest {
    @Test public void centersInBothViews() {
        ArBoardGeometry b = new ArBoardGeometry(10, 20, 800, 800);
        int[] squares = {0, 7, 56, 63, 12, 28};
        int[] x = {60, 760, 60, 760, 460, 460};
        int[] y = {770, 770, 70, 70, 670, 470};
        for (int i = 0; i < squares.length; i++) {
            assertEquals(x[i], b.x(squares[i], false), .01);
            assertEquals(y[i], b.y(squares[i], false), .01);
            assertEquals(820 - x[i], b.x(squares[i], true), .01);
            assertEquals(840 - y[i], b.y(squares[i], true), .01);
        }
    }

    @Test public void unpadsPortraitAndLandscape() {
        ArBoardGeometry portrait = ArBoardGeometry.fromModel(.25f,.25f,.5f,.5f,
                640,80,0,480,640,960,1280);
        assertEquals(160, portrait.left, .01);
        assertEquals(320, portrait.top, .01);
        assertTrue(portrait.fits(960,1280));
        ArBoardGeometry landscape = ArBoardGeometry.fromModel(.25f,.25f,.5f,.5f,
                640,0,80,640,480,1280,960);
        assertEquals(320, landscape.left, .01);
        assertEquals(160, landscape.top, .01);
        assertFalse(landscape.fits(900,960));
        assertFalse(new ArBoardGeometry(0,0,200,400).fits(500,500));
    }
}
