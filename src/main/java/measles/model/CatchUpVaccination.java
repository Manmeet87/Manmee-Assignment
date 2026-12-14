package measles.model;

import java.util.Random;

/**
 * Intervention (b): once, at the start of the simulation, each person whose
 * source is NONE or ONE_DOSE is selected with probability c (the coverage)
 * and receives one additional dose. A selected person who is still
 * SUSCEPTIBLE has their immunity re-drawn at the new source's effectiveness;
 * someone already immune stays immune. The 0-1y band is not eligible.
 */
public final class CatchUpVaccination implements Intervention {

    private final double coverage;
    private int dosesGiven;

    /**
     * @param coverage the proportion of eligible people who get a dose, in [0, 1]
     * @throws IllegalArgumentException if coverage is outside [0, 1]
     */
    public CatchUpVaccination(double coverage) {
        if (Double.isNaN(coverage) || coverage < 0 || coverage > 1) {
            throw new IllegalArgumentException("catch-up coverage must be in [0, 1], was " + coverage);
        }
        this.coverage = coverage;
    }

    @Override
    public void beforeSeeding(Population population, ImmunityAssigner assigner, Random rng) {
        dosesGiven = 0;
        for (AgeBand band : AgeBand.values()) {
            if (band.isInfant()) {
                continue; // 0-1y are not yet eligible
            }
            for (Person p : population.inBand(band)) {
                if (!p.getSource().eligibleForCatchUp()) {
                    continue;
                }
                if (rng.nextDouble() < coverage) {
                    p.setSource(p.getSource().plusOneDose());
                    dosesGiven++;
                    if (p.isSusceptible()) {
                        p.setInitialImmunity(assigner.isProtected(p.getSource(), band));
                    }
                }
            }
        }
    }

    public double getCoverage() {
        return coverage;
    }

    /** @return the doses given in the last call of beforeSeeding */
    public int getDosesGiven() {
        return dosesGiven;
    }

    @Override
    public String describe() {
        return String.format("catch-up vaccination (c = %.2f)", coverage);
    }
}
