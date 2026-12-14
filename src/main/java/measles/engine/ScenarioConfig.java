package measles.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import measles.model.CaseIsolation;
import measles.model.CatchUpVaccination;
import measles.model.EffectivenessSet;
import measles.model.ImmunityEffectiveness;
import measles.model.Intervention;

/**
 * Every setting of an experiment. Immutable; made with a {@link Builder}
 * whose {@code build()} checks every field, so an invalid configuration can
 * never exist. The same object can be shared safely with a worker thread.
 */
public final class ScenarioConfig {

    /** The default transmission probability before calibration. */
    public static final double DEFAULT_P = 0.15;

    private final String healthBoard;
    private final int runs;
    private final long baseSeed;
    private final double transmissionProbability;
    private final ImmunityEffectiveness effectiveness;
    private final boolean caseIsolation;
    private final boolean catchUp;
    private final double catchUpCoverage;
    private final boolean fullySusceptible;
    private final DiseaseParameters disease;

    private ScenarioConfig(Builder b) {
        this.healthBoard = b.healthBoard;
        this.runs = b.runs;
        this.baseSeed = b.baseSeed;
        this.transmissionProbability = b.transmissionProbability;
        this.effectiveness = b.effectiveness;
        this.caseIsolation = b.caseIsolation;
        this.catchUp = b.catchUp;
        this.catchUpCoverage = b.catchUpCoverage;
        this.fullySusceptible = b.fullySusceptible;
        this.disease = b.disease;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** @return a builder pre-filled with this configuration's values */
    public Builder toBuilder() {
        return new Builder()
                .healthBoard(healthBoard).runs(runs).baseSeed(baseSeed)
                .transmissionProbability(transmissionProbability)
                .effectiveness(effectiveness).caseIsolation(caseIsolation)
                .catchUp(catchUp).catchUpCoverage(catchUpCoverage)
                .fullySusceptible(fullySusceptible).disease(disease);
    }

    /**
     * Creates fresh intervention objects for one run (Factory Method).
     * A new list each time, because the catch-up campaign counts its doses.
     */
    public List<Intervention> createInterventions() {
        List<Intervention> list = new ArrayList<>(2);
        if (catchUp) {
            list.add(new CatchUpVaccination(catchUpCoverage));
        }
        if (caseIsolation) {
            list.add(new CaseIsolation());
        }
        return Collections.unmodifiableList(list);
    }

    public String healthBoard() {
        return healthBoard;
    }

    public int runs() {
        return runs;
    }

    public long baseSeed() {
        return baseSeed;
    }

    public double transmissionProbability() {
        return transmissionProbability;
    }

    public ImmunityEffectiveness effectiveness() {
        return effectiveness;
    }

    public boolean caseIsolation() {
        return caseIsolation;
    }

    public boolean catchUp() {
        return catchUp;
    }

    public double catchUpCoverage() {
        return catchUpCoverage;
    }

    public boolean fullySusceptible() {
        return fullySusceptible;
    }

    public DiseaseParameters disease() {
        return disease;
    }

    /** One line describing the settings, for report headers. */
    public String describe() {
        return String.format("board=%s, N=%d, seed=%d, p=%.3f, set=%s, isolation=%s, catch-up=%s%s, fully susceptible=%s",
                healthBoard, runs, baseSeed, transmissionProbability, effectiveness.displayName(),
                onOff(caseIsolation), onOff(catchUp),
                catchUp ? String.format(" (c=%.2f)", catchUpCoverage) : "",
                onOff(fullySusceptible));
    }

    private static String onOff(boolean b) {
        return b ? "on" : "off";
    }

    /** Builder (creational pattern): defaults, then a checked build(). */
    public static final class Builder {
        private String healthBoard;
        private int runs = 100;
        private long baseSeed = 2026;
        private double transmissionProbability = DEFAULT_P;
        private ImmunityEffectiveness effectiveness = EffectivenessSet.A;
        private boolean caseIsolation;
        private boolean catchUp;
        private double catchUpCoverage = 0.5;
        private boolean fullySusceptible;
        private DiseaseParameters disease = DiseaseParameters.standard();

        private Builder() { }

        public Builder healthBoard(String v) {
            this.healthBoard = v;
            return this;
        }

        public Builder runs(int v) {
            this.runs = v;
            return this;
        }

        public Builder baseSeed(long v) {
            this.baseSeed = v;
            return this;
        }

        public Builder transmissionProbability(double v) {
            this.transmissionProbability = v;
            return this;
        }

        public Builder effectiveness(ImmunityEffectiveness v) {
            this.effectiveness = v;
            return this;
        }

        public Builder caseIsolation(boolean v) {
            this.caseIsolation = v;
            return this;
        }

        public Builder catchUp(boolean v) {
            this.catchUp = v;
            return this;
        }

        public Builder catchUpCoverage(double v) {
            this.catchUpCoverage = v;
            return this;
        }

        public Builder fullySusceptible(boolean v) {
            this.fullySusceptible = v;
            return this;
        }

        public Builder disease(DiseaseParameters v) {
            this.disease = v;
            return this;
        }

        /**
         * @throws InvalidConfigurationException naming the first invalid setting
         */
        public ScenarioConfig build() throws InvalidConfigurationException {
            if (healthBoard == null || healthBoard.isBlank()) {
                throw new InvalidConfigurationException("a health board must be chosen");
            }
            if (runs < 1) {
                throw new InvalidConfigurationException("number of runs must be at least 1, was " + runs);
            }
            if (Double.isNaN(transmissionProbability) || transmissionProbability < 0
                    || transmissionProbability > 1) {
                throw new InvalidConfigurationException(
                        "transmission probability p must be between 0 and 1, was " + transmissionProbability);
            }
            if (effectiveness == null) {
                throw new InvalidConfigurationException("an effectiveness parameter set (A or B) is required");
            }
            if (Double.isNaN(catchUpCoverage) || catchUpCoverage < 0 || catchUpCoverage > 1) {
                throw new InvalidConfigurationException(
                        "catch-up coverage c must be between 0 and 1, was " + catchUpCoverage);
            }
            if (disease == null) {
                throw new InvalidConfigurationException("disease parameters are required");
            }
            return new ScenarioConfig(this);
        }
    }
}
