package measles.model;

/**
 * Intervention (a): once a case enters INFECTIOUS_RASH it makes no further
 * transmission contacts. The person still recovers on schedule. Stateless,
 * so one shared instance is enough.
 */
public final class CaseIsolation implements Intervention {

    @Override
    public boolean allowsContact(Person infectious) {
        return infectious.getState() != DiseaseState.INFECTIOUS_RASH;
    }

    @Override
    public String describe() {
        return "case isolation";
    }
}
