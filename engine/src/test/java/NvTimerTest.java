import nv.utils.NvTimer;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

@DisplayName("NvTimer Unit Tests")
public class NvTimerTest {

    @Test
    @DisplayName("Timer counts down only when started and triggers onFinished once")
    void testTimerCountdownAndCallback() {
        AtomicInteger calls = new AtomicInteger(0);
        NvTimer timer = new NvTimer(500, calls::incrementAndGet);

        Assertions.assertFalse(timer.isStarted());
        Assertions.assertFalse(timer.isFinished());
        Assertions.assertFalse(timer.isActive());

        // Should not advance before start()
        timer.update(1.0f);
        Assertions.assertEquals(0.5f, timer.getRemaining(), 0.0001f);
        Assertions.assertEquals(0, calls.get());

        timer.start();
        Assertions.assertTrue(timer.isActive());

        timer.update(0.3f);
        Assertions.assertFalse(timer.isFinished());
        Assertions.assertEquals(0.2f, timer.getRemaining(), 0.0001f);

        timer.update(0.25f);
        Assertions.assertTrue(timer.isFinished());
        Assertions.assertFalse(timer.isStarted());
        Assertions.assertFalse(timer.isActive());
        Assertions.assertEquals(1, calls.get());

        // Subsequent updates do not re-trigger
        timer.update(1.0f);
        Assertions.assertEquals(1, calls.get());
    }

    @Test
    @DisplayName("Looping timer resets and restarts automatically on completion")
    void testLoopingTimer() {
        AtomicInteger calls = new AtomicInteger(0);
        NvTimer timer = new NvTimer(200, calls::incrementAndGet);
        timer.setIsLoop(true);
        timer.start();

        timer.update(0.25f);
        Assertions.assertEquals(1, calls.get());
        Assertions.assertTrue(timer.isStarted());
        Assertions.assertFalse(timer.isFinished());
        Assertions.assertEquals(0.2f, timer.getRemaining(), 0.0001f);

        timer.update(0.2f);
        Assertions.assertEquals(2, calls.get());
    }

    @Test
    @DisplayName("stop, reset, and setDuration manage timer state properly")
    void testStopResetAndSetDuration() {
        NvTimer timer = new NvTimer(1000);
        timer.start();
        timer.update(0.4f);
        timer.stop();

        Assertions.assertFalse(timer.isStarted());
        Assertions.assertFalse(timer.isActive());
        float pausedRemaining = timer.getRemaining();
        timer.update(0.5f);
        Assertions.assertEquals(pausedRemaining, timer.getRemaining(), 0.0001f);

        timer.reset();
        Assertions.assertEquals(1.0f, timer.getRemaining(), 0.0001f);
        Assertions.assertFalse(timer.isFinished());

        timer.setDuration(2500);
        Assertions.assertEquals(2.5f, timer.getRemaining(), 0.0001f);
    }
}
