package measles.model;

import static org.junit.Assert.*;

import java.util.Random;
import org.junit.Test;

/** The A/B parameter tables, source mixes and the contact matrix value objects. */
public class EffectivenessAndMixTest {

    @Test
    public void setAMatchesTheBrief() {
        assertEquals(0.0, EffectivenessSet.A.protection(ImmunitySource.NONE, AgeBand.AGE_0_1), 0);
        assertEquals(0.947, EffectivenessSet.A.protection(ImmunitySource.ONE_DOSE, AgeBand.AGE_2_4), 0);
        assertEquals(0.995, EffectivenessSet.A.protection(ImmunitySource.TWO_DOSE, AgeBand.AGE_5_15), 0);
        assertEquals(0.90, EffectivenessSet.A.protection(ImmunitySource.NATURAL, AgeBand.AGE_30_44), 0);
        assertEquals(0.90, EffectivenessSet.A.protection(ImmunitySource.NATURAL, AgeBand.AGE_45_56), 0);
        assertEquals(0.99, EffectivenessSet.A.protection(ImmunitySource.NATURAL, AgeBand.AGE_57_64), 0);
        assertEquals(0.99, EffectivenessSet.A.protection(ImmunitySource.NATURAL, AgeBand.AGE_65_PLUS), 0);
    }

    @Test
    public void setBMatchesTheBrief() {
        assertEquals(0.0, EffectivenessSet.B.protection(ImmunitySource.NONE, AgeBand.AGE_0_1), 0);
        assertEquals(0.920, EffectivenessSet.B.protection(ImmunitySource.ONE_DOSE, AgeBand.AGE_2_4), 0);
        assertEquals(0.941, EffectivenessSet.B.protection(ImmunitySource.TWO_DOSE, AgeBand.AGE_5_15), 0);
        assertEquals(0.90, EffectivenessSet.B.protection(ImmunitySource.NATURAL, AgeBand.AGE_45_56), 0);
        assertEquals(0.99, EffectivenessSet.B.protection(ImmunitySource.NATURAL, AgeBand.AGE_65_PLUS), 0);
    }

    @Test
    public void setsParseFromText() {
        assertSame(EffectivenessSet.A, EffectivenessSet.parse("a"));
        assertSame(EffectivenessSet.B, EffectivenessSet.parse(" B "));
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownSetIsRejected() {
        EffectivenessSet.parse("C");
    }

    @Test(expected = IllegalArgumentException.class)
    public void mixMustSumToOne() {
        SourceMix.fromPercentages(50, 20, 20, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void mixRejectsNegativeShares() {
        new SourceMix(-0.1, 0.5, 0.6, 0);
    }

    @Test
    public void mixWithOneSourceAlwaysDrawsIt() {
        SourceMix m = SourceMix.fromPercentages(0, 0, 0, 100);
        Random r = new Random(1);
        for (int i = 0; i < 1000; i++) {
            assertEquals(ImmunitySource.NATURAL, m.draw(r));
        }
    }

    @Test
    public void catchUpRaisesOneDoseAtATime() {
        assertEquals(ImmunitySource.ONE_DOSE, ImmunitySource.NONE.plusOneDose());
        assertEquals(ImmunitySource.TWO_DOSE, ImmunitySource.ONE_DOSE.plusOneDose());
        assertFalse(ImmunitySource.TWO_DOSE.eligibleForCatchUp());
        assertFalse(ImmunitySource.NATURAL.eligibleForCatchUp());
    }

    @Test(expected = IllegalStateException.class)
    public void twoDosesCannotBeRaised() {
        ImmunitySource.TWO_DOSE.plusOneDose();
    }

    @Test(expected = IllegalArgumentException.class)
    public void contactMatrixMustBeNineByNine() {
        new ContactMatrix(new double[8][9]);
    }

    @Test(expected = IllegalArgumentException.class)
    public void contactMatrixRejectsNegativeRates() {
        double[][] r = new double[9][9];
        r[2][3] = -1;
        new ContactMatrix(r);
    }

    @Test
    public void ageBandsParseFromCsvLabels() {
        assertEquals(AgeBand.AGE_65_PLUS, AgeBand.fromLabel("65+y"));
        assertEquals(AgeBand.AGE_5_15, AgeBand.fromLabel(" 5-15y "));
        assertEquals(9, AgeBand.values().length);
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownAgeBandIsRejected() {
        AgeBand.fromLabel("15-25y");
    }
}
