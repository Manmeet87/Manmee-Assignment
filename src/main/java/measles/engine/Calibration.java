package measles.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import measles.data.DataPack;

/**
 * A systematic hand-style search over p: run the transmission check at each
 * value in a grid and report which values land inside 12-18 and which is
 * closest to the target of 15. No fitting method is used, as the brief asks.
 */
public final class Calibration {

    private final DataPack data;
    private final ScenarioConfig base;

    public Calibration(DataPack data, ScenarioConfig base) {
        this.data = data;
        this.base = base;
    }

    /**
     * @param from  first p
     * @param to    last p (inclusive)
     * @param step  grid step
     * @throws InvalidConfigurationException if the grid is empty or a p is out of range
     */
    public List<ReproductionCheck.Result> search(double from, double to, double step)
            throws InvalidConfigurationException {
        if (!(step > 0) || from > to) {
            throw new InvalidConfigurationException(
                    "calibration grid needs from <= to and step > 0, got " + from + ":" + to + ":" + step);
        }
        List<ReproductionCheck.Result> out = new ArrayList<>();
        int steps = (int) Math.round((to - from) / step);
        for (int k = 0; k <= steps; k++) {
            double p = Math.round((from + k * step) * 10000.0) / 10000.0;
            ScenarioConfig c = base.toBuilder().transmissionProbability(p).build();
            out.add(new ReproductionCheck(data, c).run(null));
        }
        return Collections.unmodifiableList(out);
    }

    /** @return the result whose realised R is closest to 15 */
    public static ReproductionCheck.Result closestToTarget(List<ReproductionCheck.Result> results) {
        ReproductionCheck.Result best = null;
        for (ReproductionCheck.Result r : results) {
            if (best == null || Math.abs(r.realisedR() - ReproductionCheck.TARGET)
                    < Math.abs(best.realisedR() - ReproductionCheck.TARGET)) {
                best = r;
            }
        }
        return best;
    }
}
