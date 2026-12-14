package sim.kernel;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** The run loop: order, clock, horizon, stop, and scheduling rules. */
public class SimulationTest {

    @Test
    public void executesEventsInOrderAndMovesTheClock() {
        Simulation sim = new Simulation();
        List<Double> times = new ArrayList<>();
        for (double t : new double[] {3, 1, 2}) {
            sim.schedule(new Event(t) {
                @Override
                public void execute(Simulation s) {
                    times.add(s.now());
                }
            });
        }
        sim.run();
        assertEquals(List.of(1.0, 2.0, 3.0), times);
        assertEquals(3.0, sim.now(), 0.0);
        assertEquals(3, sim.getEventsExecuted());
        assertFalse(sim.reachedHorizon());
    }

    @Test
    public void eventsCanScheduleFurtherEvents() {
        Simulation sim = new Simulation();
        int[] count = {0};
        sim.schedule(new Event(0) {
            @Override
            public void execute(Simulation s) {
                count[0]++;
                if (count[0] < 10) {
                    s.schedule(cloneAt(s.now() + 1));
                }
            }

            Event cloneAt(double t) {
                Event self = this;
                return new Event(t) {
                    @Override
                    public void execute(Simulation s2) {
                        self.execute(s2);
                    }
                };
            }
        });
        sim.run();
        assertEquals(10, count[0]);
        assertEquals(9.0, sim.now(), 0.0);
    }

    @Test
    public void stopsAtTheHorizonAndLeavesLaterEventsQueued() {
        Simulation sim = new Simulation(365);
        List<Double> ran = new ArrayList<>();
        for (double t : new double[] {10, 365, 366, 500}) {
            sim.schedule(new Event(t) {
                @Override
                public void execute(Simulation s) {
                    ran.add(s.now());
                }
            });
        }
        sim.run();
        assertEquals(List.of(10.0, 365.0), ran);
        assertTrue(sim.reachedHorizon());
        assertEquals(2, sim.pendingEvents());
    }

    @Test
    public void stopEndsTheLoopAfterTheCurrentEvent() {
        Simulation sim = new Simulation();
        List<Double> ran = new ArrayList<>();
        sim.schedule(new Event(1) {
            @Override
            public void execute(Simulation s) {
                ran.add(s.now());
                s.stop();
            }
        });
        sim.schedule(new Event(2) {
            @Override
            public void execute(Simulation s) {
                ran.add(s.now());
            }
        });
        sim.run();
        assertEquals(List.of(1.0), ran);
        assertEquals(1, sim.pendingEvents());
    }

    @Test(expected = SchedulingException.class)
    public void cannotScheduleInThePast() {
        Simulation sim = new Simulation();
        sim.schedule(new Event(5) {
            @Override
            public void execute(Simulation s) {
                s.schedule(new Event(4) {
                    @Override
                    public void execute(Simulation s2) { }
                });
            }
        });
        sim.run();
    }

    @Test(expected = SchedulingException.class)
    public void negativeHorizonIsRejected() {
        new Simulation(-1);
    }

    @Test
    public void emptySimulationEndsImmediately() {
        Simulation sim = new Simulation(100);
        sim.run();
        assertEquals(0, sim.getEventsExecuted());
        assertFalse(sim.reachedHorizon());
    }
}
