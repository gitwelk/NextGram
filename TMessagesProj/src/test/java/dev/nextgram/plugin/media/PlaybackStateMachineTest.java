package dev.nextgram.plugin.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.nextgram.plugin.v1.media.MediaPlaybackState;

public class PlaybackStateMachineTest {

    @Test
    public void followsPreparePlayPauseStopLifecycle() {
        PlaybackStateMachine machine = new PlaybackStateMachine();
        assertEquals(MediaPlaybackState.IDLE, machine.state());
        machine.prepareStarted();
        assertEquals(MediaPlaybackState.PREPARING, machine.state());
        assertFalse(machine.play());

        machine.prepared(10_000, 1_000);
        assertEquals(MediaPlaybackState.READY, machine.state());
        assertEquals(1_000, machine.positionMs());
        assertTrue(machine.play());
        assertEquals(MediaPlaybackState.PLAYING, machine.state());

        machine.position(4_000);
        machine.pause();
        assertEquals(MediaPlaybackState.PAUSED, machine.state());
        assertEquals(4_000, machine.positionMs());

        machine.stop();
        assertEquals(MediaPlaybackState.STOPPED, machine.state());
        assertEquals(0, machine.positionMs());
    }

    @Test
    public void completionResetsPositionForReplay() {
        PlaybackStateMachine machine = new PlaybackStateMachine();
        machine.prepareStarted();
        machine.prepared(2_000, 0);
        machine.play();
        machine.completed();
        assertEquals(MediaPlaybackState.COMPLETED, machine.state());
        assertEquals(2_000, machine.positionMs());
        assertTrue(machine.play());
        assertEquals(MediaPlaybackState.PLAYING, machine.state());
    }

    @Test
    public void seekClampsToDuration() {
        PlaybackStateMachine machine = new PlaybackStateMachine();
        machine.prepareStarted();
        machine.prepared(5_000, 0);
        machine.seek(9_000);
        assertEquals(5_000, machine.positionMs());
        machine.seek(-10);
        assertEquals(0, machine.positionMs());
    }

    @Test
    public void failureIsTerminal() {
        PlaybackStateMachine machine = new PlaybackStateMachine();
        machine.prepareStarted();
        machine.failed();
        assertEquals(MediaPlaybackState.ERROR, machine.state());
        assertFalse(machine.play());
        machine.completed();
        assertEquals(MediaPlaybackState.ERROR, machine.state());
    }
}
