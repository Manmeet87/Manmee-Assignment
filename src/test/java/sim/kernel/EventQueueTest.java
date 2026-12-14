package sim.kernel;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** Ordering rules of the event queue and the clock. */
public class EventQueueTest {

    /** A test event that records its label when executed. */
    static final class Mark extends Event {
        final String label;
        final List<String> log;

        Mark(double t, int priority, String label, List<String> log) {
            super(t, priority);
            this.label = label;
            this.log = log;
        }

        @Override
        public void execute(Simulation s) {
            log.add(label);
        }
    }

    @Test
    public void yieldsEventsInTimeOrderWhateverTheInsertionOrder() {
        EventQueue q = new EventQueue();
        List<String> log = new ArrayList<>();
        q.schedule(new Mark(5.0, 0, "c", log));
        q.schedule(new Mark(1.0, 0, "a", log));
        q.schedule(new Mark(3.0, 0, "b", log));
        assertEquals("a", ((Mark) q.next()).label);
        assertEquals("b", ((Mark) q.next()).label);
        assertEquals("c", ((Mark) q.next()).label);
        assertTrue(q.isEmpty());
    }

    @Test
    public void tiesAreBrokenByPriorityThenByOrderScheduled() {
        EventQueue q = new EventQueue();
        List<String> log = new ArrayList<>();
        q.schedule(new Mark(2.0, 1, "late-1", log));
        q.schedule(new Mark(2.0, 0, "first", log));
        q.schedule(new Mark(2.0, 1, "late-2", log));
        q.schedule(new Mark(2.0, 0, "second", log));
        assertEquals("first", ((Mark) q.next()).label);
        assertEquals("second", ((Mark) q.next()).label);
        assertEquals("late-1", ((Mark) q.next()).label);
        assertEquals("late-2", ((Mark) q.next()).label);
    }

    @Test
    public void largeRandomScheduleComesOutSorted() {
        EventQueue q = new EventQueue();
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < 5000; i++) {
            q.schedule(new Mark(r.nextInt(365), r.nextInt(3), "x", null));
        }
        Event prev = q.next();
        while (!q.isEmpty()) {
            Event e = q.next();
            assertTrue("out of order: " + prev + " then " + e, prev.compareTo(e) < 0);
            prev = e;
        }
    }

    @Test(expected = SchedulingException.class)
    public void nextOnEmptyQueueThrows() {
        new EventQueue().next();
    }

    @Test(expected = SchedulingException.class)
    public void nullEventIsRejected() {
        new EventQueue().schedule(null);
    }

    @Test(expected = SchedulingException.class)
    public void sameEventCannotBeScheduledTwice() {
        EventQueue q = new EventQueue();
        Mark m = new Mark(1, 0, "m", null);
        q.schedule(m);
        q.schedule(m);
    }

    @Test(expected = SchedulingException.class)
    public void eventTimeMustBeFinite() {
        new Mark(Double.NaN, 0, "nan", null);
    }

    @Test
    public void peekDoesNotRemove() {
        EventQueue q = new EventQueue();
        q.schedule(new Mark(1, 0, "a", null));
        assertNotNull(q.peek());
        assertEquals(1, q.size());
    }

    @Test(expected = SchedulingException.class)
    public void clockCannotGoBackwards() {
        Clock c = new Clock();
        c.advanceTo(10);
        c.advanceTo(9.5);
    }

    @Test
    public void clockAdvancesForwardAndToTheSameTime() {
        Clock c = new Clock();
        c.advanceTo(4);
        c.advanceTo(4);
        assertEquals(4.0, c.now(), 0.0);
    }
}
