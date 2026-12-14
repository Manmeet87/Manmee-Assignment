package measles.model;

import static org.junit.Assert.*;

import org.junit.Test;

/** A person's state can only change along the legal path; detection needs a rash. */
public class PersonTest {

    private Person exposed() {
        Person p = new Person(1, AgeBand.AGE_5_15);
        p.expose(7, 3.0);
        return p;
    }

    @Test
    public void exposureRecordsInfectorAndDay() {
        Person p = exposed();
        assertEquals(DiseaseState.EXPOSED, p.getState());
        assertEquals(7, p.getInfectedBy());
        assertEquals(3.0, p.getDayExposed(), 0.0);
    }

    @Test
    public void fullPathIsAccepted() {
        Person p = exposed();
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        p.moveTo(DiseaseState.INFECTIOUS_RASH);
        p.markDetected();
        p.moveTo(DiseaseState.RECOVERED);
        assertTrue(p.isDetected());
        assertEquals(DiseaseState.RECOVERED, p.getState());
    }

    @Test(expected = IllegalTransitionException.class)
    public void exposedCannotSkipToRash() {
        exposed().moveTo(DiseaseState.INFECTIOUS_RASH);
    }

    @Test(expected = IllegalTransitionException.class)
    public void susceptibleCannotBecomeInfectiousWithoutExposure() {
        new Person(2, AgeBand.AGE_0_1).moveTo(DiseaseState.INFECTIOUS_PRERASH);
    }

    @Test(expected = IllegalTransitionException.class)
    public void immunePersonCannotBeExposed() {
        Person p = new Person(3, AgeBand.AGE_65_PLUS);
        p.setInitialImmunity(true);
        p.expose(0, 1);
    }

    @Test(expected = IllegalTransitionException.class)
    public void detectionCannotPrecedeTheRash() {
        Person p = exposed();
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        p.markDetected();
    }

    @Test(expected = IllegalTransitionException.class)
    public void recoveredPersonCannotBeDetected() {
        Person p = exposed();
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        p.moveTo(DiseaseState.INFECTIOUS_RASH);
        p.moveTo(DiseaseState.RECOVERED);
        p.markDetected();
    }

    @Test(expected = IllegalTransitionException.class)
    public void immunityCannotBeResetDuringInfection() {
        exposed().setInitialImmunity(true);
    }

    @Test(expected = IllegalArgumentException.class)
    public void personNeedsABand() {
        new Person(1, null);
    }
}
