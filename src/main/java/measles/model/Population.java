package measles.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The synthetic population of one health board for one run.
 *
 * <p>People are held in one list and also indexed by band in an
 * {@code EnumMap<AgeBand, List<Person>>}, so choosing a random contact in a
 * band is a single array lookup rather than a scan of the whole population.
 * EnumMap also iterates in the fixed band order, which keeps runs
 * reproducible.</p>
 *
 * <p>Every run builds a fresh population (no copying between runs).</p>
 */
public final class Population {

    private final List<Person> everyone;
    private final Map<AgeBand, List<Person>> byBand;

    private Population(List<Person> everyone, Map<AgeBand, List<Person>> byBand) {
        this.everyone = everyone;
        this.byBand = byBand;
    }

    /**
     * Factory: creates one Person per head in each band. Only the band is set;
     * immunity is assigned separately by {@link ImmunityAssigner}.
     *
     * @param counts people per band; every band must be present and non-negative
     * @throws IllegalArgumentException if a band is missing or a count is negative
     */
    public static Population build(Map<AgeBand, Integer> counts) {
        int total = 0;
        for (AgeBand b : AgeBand.values()) {
            Integer c = counts.get(b);
            if (c == null) {
                throw new IllegalArgumentException("no population count for band " + b);
            }
            if (c < 0) {
                throw new IllegalArgumentException("negative population for band " + b + ": " + c);
            }
            total += c;
        }
        List<Person> all = new ArrayList<>(total);
        Map<AgeBand, List<Person>> index = new EnumMap<>(AgeBand.class);
        int id = 0;
        for (AgeBand b : AgeBand.values()) {
            int c = counts.get(b);
            List<Person> list = new ArrayList<>(c);
            for (int i = 0; i < c; i++) {
                Person p = new Person(id++, b);
                list.add(p);
                all.add(p);
            }
            index.put(b, list);
        }
        return new Population(all, index);
    }

    /** @return every person, in id order (unmodifiable) */
    public List<Person> everyone() {
        return Collections.unmodifiableList(everyone);
    }

    /** @return the people in one band (unmodifiable) */
    public List<Person> inBand(AgeBand band) {
        return Collections.unmodifiableList(byBand.get(band));
    }

    public int size() {
        return everyone.size();
    }

    public int sizeOf(AgeBand band) {
        return byBand.get(band).size();
    }

    public Person byId(int id) {
        return everyone.get(id);
    }

    /**
     * Picks a person uniformly at random from a band.
     *
     * @return the person, or null if the band is empty
     */
    public Person randomMember(AgeBand band, Random rng) {
        List<Person> list = byBand.get(band);
        if (list.isEmpty()) {
            return null;
        }
        return list.get(rng.nextInt(list.size()));
    }

    /** @return the number of people currently SUSCEPTIBLE */
    public int countSusceptible() {
        int n = 0;
        for (Person p : everyone) {
            if (p.isSusceptible()) {
                n++;
            }
        }
        return n;
    }

    /** @return the SUSCEPTIBLE people, in id order */
    public List<Person> susceptibles() {
        List<Person> s = new ArrayList<>();
        for (Person p : everyone) {
            if (p.isSusceptible()) {
                s.add(p);
            }
        }
        return s;
    }

    /** @return people per immunity source, for checking the assignment */
    public Map<ImmunitySource, Integer> countBySource(AgeBand band) {
        Map<ImmunitySource, Integer> m = new EnumMap<>(ImmunitySource.class);
        for (ImmunitySource s : ImmunitySource.values()) {
            m.put(s, 0);
        }
        for (Person p : byBand.get(band)) {
            m.merge(p.getSource(), 1, Integer::sum);
        }
        return m;
    }
}
