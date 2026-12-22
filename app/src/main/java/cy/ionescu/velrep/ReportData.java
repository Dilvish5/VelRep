package cy.ionescu.velrep;

import java.util.ArrayList;
import java.util.List;

/** Everything a progress report shows, read from the database once and then rendered as text or PDF. */
public final class ReportData {
    public String periodLabel = "";
    /** First and last day that actually have data in the period; null when there is none. */
    public String firstDay;
    public String lastDay;
    public String generatedDay = "";
    public String unit = "kg";
    public Metric metric = Metric.MAX_WEIGHT;
    /** True when the report covers one exercise only; the overall summary is then left out. */
    public boolean singleExercise;

    public int workouts;
    public int sets;
    public int reps;
    public double volume;

    public final List<MuscleCount> muscles = new ArrayList<>();
    public final List<ExerciseReport> exercises = new ArrayList<>();

    public static final class MuscleCount {
        public final String muscle;
        public final int sets;

        public MuscleCount(String muscle, int sets) {
            this.muscle = muscle;
            this.sets = sets;
        }
    }

    public static final class ExerciseReport {
        public final Exercise exercise;
        /** Oldest first. */
        public final List<Session> sessions;

        public ExerciseReport(Exercise exercise, List<Session> sessions) {
            this.exercise = exercise;
            this.sessions = sessions;
        }
    }
}
