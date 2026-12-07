/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class TouchEventTest {

    @Test
    public void serializesTouchPhase() {
        TouchEvent event = TouchEvent.phase(TouchEvent.Action.MOVE, 12.5, 48, 0.75f);
        assertEquals("move", event.actionName());
        assertEquals("{\"action\":\"move\",\"x\":12.5,\"y\":48.0,\"pressure\":0.75}",
                event.toJson());
    }

    @Test
    public void serializesDoubleTapAndLongPress() {
        assertEquals("doubleTap", TouchEvent.doubleTap(4, 8, 1f).actionName());
        assertEquals("longPress", TouchEvent.longPress(4, 8, 1f).actionName());
    }

    @Test
    public void serializesSwipeDirectionAndVelocity() {
        TouchEvent event = TouchEvent.swipe(
                TouchEvent.SwipeDirection.END, 900.5, 120, 64, 0.5f);
        assertEquals(TouchEvent.Action.SWIPE, event.action());
        assertEquals(TouchEvent.SwipeDirection.END, event.direction());
        assertEquals("{\"action\":\"swipe\",\"x\":120.0,\"y\":64.0,\"pressure\":0.5,"
                + "\"direction\":\"end\",\"velocity\":900.5}", event.toJson());
    }

    @Test
    public void omitsDirectionForPlainTouch() {
        TouchEvent event = TouchEvent.phase(TouchEvent.Action.UP, 1, 2, 0.25f);
        assertNull(event.direction());
        assertEquals("{\"action\":\"up\",\"x\":1.0,\"y\":2.0,\"pressure\":0.25}",
                event.toJson());
    }

    @Test
    public void clampsNonFiniteCoordinates() {
        TouchEvent event = TouchEvent.phase(
                TouchEvent.Action.DOWN, Double.NaN, Double.POSITIVE_INFINITY, 0f);
        assertEquals("{\"action\":\"down\",\"x\":0,\"y\":0,\"pressure\":0.0}",
                event.toJson());
    }
}
