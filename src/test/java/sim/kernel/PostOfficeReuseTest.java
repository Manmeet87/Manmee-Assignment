package sim.kernel;

import static org.junit.Assert.*;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import org.junit.Test;

/**
 * Evidence that the kernel is reusable without changing a line: a single
 * counter post office, written only against sim.kernel. Nothing from the
 * measles packages is on this file's import list.
 */
public class PostOfficeReuseTest {

    /** The post office model: one clerk, a FIFO queue of customers. */
    static final class PostOffice {
        final Deque<Double> waiting = new ArrayDeque<>();
        boolean clerkBusy;
        int served;
        double totalWait;
        final Random rng;
        final double meanGap;
        final double serviceTime;

        PostOffice(Random rng, double meanGap, double serviceTime) {
            this.rng = rng;
            this.meanGap = meanGap;
            this.serviceTime = serviceTime;
        }

        double gap() {
            return -meanGap * Math.log(1 - rng.nextDouble());
        }
    }

    static final class Arrival extends Event {
        final PostOffice po;

        Arrival(double t, PostOffice po) {
            super(t);
            this.po = po;
        }

        @Override
        public void execute(Simulation sim) {
            if (po.clerkBusy) {
                po.waiting.addLast(sim.now());
            } else {
                po.clerkBusy = true;
                sim.schedule(new Departure(sim.now() + po.serviceTime, po));
            }
            sim.schedule(new Arrival(sim.now() + po.gap(), po));
        }
    }

    static final class Departure extends Event {
        final PostOffice po;

        Departure(double t, PostOffice po) {
            super(t);
            this.po = po;
        }

        @Override
        public void execute(Simulation sim) {
            po.served++;
            if (po.waiting.isEmpty()) {
                po.clerkBusy = false;
            } else {
                double arrived = po.waiting.removeFirst();
                po.totalWait += sim.now() - arrived;
                sim.schedule(new Departure(sim.now() + po.serviceTime, po));
            }
        }
    }

    @Test
    public void kernelRunsAnUnrelatedQueueingModel() {
        PostOffice po = new PostOffice(new Random(1), 2.0, 1.0);
        Simulation sim = new Simulation(8 * 60.0); // an eight-hour day in minutes
        sim.schedule(new Arrival(0, po));
        sim.run();
        assertTrue(sim.reachedHorizon());
        // About 240 customers arrive in 480 minutes with a mean gap of 2.
        assertTrue("served " + po.served, po.served > 180 && po.served < 300);
        // M/D/1 with load 0.5 has a mean wait of 0.5 minutes (Pollaczek-Khinchine).
        double meanWait = po.totalWait / po.served;
        assertTrue("mean wait " + meanWait, meanWait < 2.0);
    }

    @Test
    public void sameSeedGivesSameDay() {
        int[] served = new int[2];
        for (int i = 0; i < 2; i++) {
            PostOffice po = new PostOffice(new Random(42), 2.0, 1.0);
            Simulation sim = new Simulation(480);
            sim.schedule(new Arrival(0, po));
            sim.run();
            served[i] = po.served;
        }
        assertEquals(served[0], served[1]);
    }
}
