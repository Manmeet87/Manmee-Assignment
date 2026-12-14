package measles.model;

import java.util.Random;

/**
 * Strategy for a switchable public-health intervention. An intervention can
 * act once before the seed case is introduced, and can veto an infectious
 * person's contacts. Both hooks default to "do nothing", so each
 * implementation overrides only the hook it needs.
 */
public interface Intervention {

    /**
     * Called once, after immunity is assigned and the outbreak denominator
     * recorded, and before the seed case is chosen.
     */
    default void beforeSeeding(Population population, ImmunityAssigner assigner, Random rng) {
        // no-op by default
    }

    /**
     * Called when one of an infectious person's contact events fires.
     *
     * @return false to cancel that day's contacts
     */
    default boolean allowsContact(Person infectious) {
        return true;
    }

    /** @return a short description for reports */
    String describe();
}
