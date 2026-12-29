package org.petero.droidfish.activities;

import java.nio.ByteBuffer;
import org.junit.Test;
import static org.junit.Assert.*;

public class ArFrameTrackerTest {
    private final ArFrameTracker tracker = new ArFrameTracker(4000);
    private final ArBoardGeometry board = new ArBoardGeometry(16,16,128,128);

    private ArFrameTracker.Plane plane(int shift, int light) {
        ByteBuffer bytes = ByteBuffer.allocate(160 * 176);
        for (int y = 0; y < 160; y++)
            for (int x = 0; x < 160; x++)
                bytes.put(y * 176 + x, (byte)(light + (((x - shift) * (37 + y) + y * 63) & 127)));
        return new ArFrameTracker.Plane(bytes,176,1,0,0,160,160,0);
    }

    @Test public void reusesStaticBoardButRefreshesPeriodically() {
        tracker.remember(plane(0,0), board, 100);
        assertEquals(16, tracker.track(plane(0, 4), 500).left, .01);
        assertNull(tracker.track(plane(0,0), 4100));
    }

    @Test public void tracksSmallTranslationsWithoutDrift() {
        tracker.remember(plane(0,0), board, 0);
        assertEquals(18, tracker.track(plane(2,0), 100).left, .01);
        assertEquals(15, tracker.track(plane(-1,0), 200).left, .01);
        assertNull(tracker.track(plane(7,0), 300));
    }

    @Test public void singleSquareChangeRequiresInference() {
        tracker.remember(plane(0,0), board, 0);
        ArFrameTracker.Plane next = plane(0,0);
        for (int y = 36; y < 44; y++)
            for (int x = 36; x < 44; x++)
                next.data.put(y * 176 + x, (byte)255);
        assertNull(tracker.track(next, 100));
    }

    @Test public void handlesRotationCropAndStride() {
        ByteBuffer bytes = ByteBuffer.allocate(80);
        for (int i = 0; i < 80; i++) bytes.put(i, (byte)i);
        int[] expected = {12,32,35,15};
        for (int i = 0; i < 4; i++) {
            ArFrameTracker.Plane p = new ArFrameTracker.Plane(bytes,10,1,2,1,4,3,i * 90);
            assertEquals(expected[i], p.at(0,0));
            assertEquals(expected[(i+2)%4], p.at(p.width - 1,p.height - 1));
        }
    }
}
