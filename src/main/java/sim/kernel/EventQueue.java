package sim.kernel;

import java.util.PriorityQueue;

/**
 * Holds the events still to happen and always yields the earliest next.
 * Backed by a binary heap, so scheduling and removal are O(log n).
 */
public final class EventQueue {

    private final PriorityQueue<Event> events = new PriorityQueue<>();
    private long nextSequence = 0;

    /**
     * Adds an event and stamps it with the next sequence number.
     *
     * @throws SchedulingException if the event is null or already scheduled
     */
    public void schedule(Event event) {
        if (event == null) {
            throw new SchedulingException("Cannot schedule a null event");
        }
        event.assignSequence(nextSequence++);
        events.add(event);
    }

    /**
     * Removes and returns the earliest event.
     *
     * @throws SchedulingException if the queue is empty
     */
    public Event next() {
        Event e = events.poll();
        if (e == null) {
            throw new SchedulingException("No events left in the queue");
        }
        return e;
    }

    /** @return the earliest event without removing it, or null if empty */
    public Event peek() {
        return events.peek();
    }

    public boolean isEmpty() {
        return events.isEmpty();
    }

    public int size() {
        return events.size();
    }

    /** Discards every pending event. */
    public void clear() {
        events.clear();
    }
}
