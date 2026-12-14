package measles.model;

import java.util.Map;
import java.util.Random;

/**
 * Assigns immunity in two stages (Step 2 of the guidance):
 * <ol>
 * <li>draw a source from the band's {@link SourceMix};</li>
 * <li>draw again, independently, against the effectiveness of that source:
 *     success means the person starts RECOVERED, failure SUSCEPTIBLE.</li>
 * </ol>
 * The random number generator is injected so results are reproducible.
 */
public final class ImmunityAssigner {

    private final ImmunityEffectiveness effectiveness;
    private final Random rng;

    public ImmunityAssigner(ImmunityEffectiveness effectiveness, Random rng) {
        if (effectiveness == null || rng == null) {
            throw new IllegalArgumentException("effectiveness and rng are required");
        }
        this.effectiveness = effectiveness;
        this.rng = rng;
    }

    /**
     * Assigns a source and a protection outcome to every person.
     *
     * @param mixes             source mix per band
     * @param fullySusceptible  if true, every source is forced to NONE
     */
    public void assign(Population population, Map<AgeBand, SourceMix> mixes, boolean fullySusceptible) {
        for (AgeBand band : AgeBand.values()) {
            SourceMix mix = fullySusceptible ? SourceMix.allNone() : mixes.get(band);
            if (mix == null) {
                throw new IllegalArgumentException("no source mix for band " + band);
            }
            for (Person p : population.inBand(band)) {
                ImmunitySource source = mix.draw(rng);
                p.setSource(source);
                p.setInitialImmunity(isProtected(source, band));
            }
        }
    }

    /**
     * One independent draw against the effectiveness of a source.
     * Exposed so the catch-up campaign can re-draw at a new source.
     */
    public boolean isProtected(ImmunitySource source, AgeBand band) {
        double e = effectiveness.protection(source, band);
        // NONE has effectiveness 0; skip the draw so fully susceptible mode
        // consumes the same random numbers whatever the effectiveness set.
        return e > 0 && rng.nextDouble() < e;
    }
}
