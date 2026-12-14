package measles.model;

/**
 * Strategy: the probability that an immunity source actually protects its
 * holder. Implementations are immutable and shared by every run (Flyweight).
 */
public interface ImmunityEffectiveness {

    /**
     * @param source the person's immunity source
     * @param band   the person's age band (natural immunity depends on age)
     * @return a probability in [0, 1]
     */
    double protection(ImmunitySource source, AgeBand band);

    /** @return a short name for reports, such as "A (Perry)" */
    String displayName();
}
