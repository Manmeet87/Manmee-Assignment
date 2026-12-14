package measles.model;

import static measles.model.DiseaseState.*;
import static org.junit.Assert.*;

import org.junit.Test;

/** The transition table: the legal path, and that no state can be skipped. */
public class DiseaseStateTest {

    @Test
    public void theFourLegalTransitionsAreAllowed() {
        assertTrue(SUSCEPTIBLE.canMoveTo(EXPOSED));
        assertTrue(EXPOSED.canMoveTo(INFECTIOUS_PRERASH));
        assertTrue(INFECTIOUS_PRERASH.canMoveTo(INFECTIOUS_RASH));
        assertTrue(INFECTIOUS_RASH.canMoveTo(RECOVERED));
    }

    @Test
    public void exactlyFourOfTheTwentyFivePairsAreAllowed() {
        int allowed = 0;
        for (DiseaseState a : values()) {
            for (DiseaseState b : values()) {
                if (a.canMoveTo(b)) {
                    allowed++;
                }
            }
        }
        assertEquals(4, allowed);
    }

    @Test
    public void noStateCanBeSkipped() {
        assertFalse(SUSCEPTIBLE.canMoveTo(INFECTIOUS_PRERASH));
        assertFalse(SUSCEPTIBLE.canMoveTo(INFECTIOUS_RASH));
        assertFalse(SUSCEPTIBLE.canMoveTo(RECOVERED));
        assertFalse(EXPOSED.canMoveTo(INFECTIOUS_RASH));
        assertFalse(EXPOSED.canMoveTo(RECOVERED));
        assertFalse(INFECTIOUS_PRERASH.canMoveTo(RECOVERED));
    }

    @Test
    public void noStateGoesBackwardsAndRecoveredIsFinal() {
        assertFalse(EXPOSED.canMoveTo(SUSCEPTIBLE));
        assertFalse(INFECTIOUS_RASH.canMoveTo(INFECTIOUS_PRERASH));
        for (DiseaseState s : values()) {
            assertFalse("RECOVERED -> " + s, RECOVERED.canMoveTo(s));
            assertFalse(s + " to itself", s.canMoveTo(s));
        }
        assertTrue(RECOVERED.isFinal());
    }

    @Test
    public void onlyTheTwoInfectiousStatesAreInfectious() {
        assertTrue(INFECTIOUS_PRERASH.isInfectious());
        assertTrue(INFECTIOUS_RASH.isInfectious());
        assertFalse(SUSCEPTIBLE.isInfectious());
        assertFalse(EXPOSED.isInfectious());
        assertFalse(RECOVERED.isInfectious());
    }
}
