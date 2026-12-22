package cy.ionescu.velrep;

/** One logged set: an exercise, a day, a weight and a number of repetitions. */
public final class SetEntry {
    public long id;
    public long exerciseId;
    /** ISO date, yyyy-MM-dd. */
    public String day;
    /** 0 means no external weight (bodyweight). */
    public double weight;
    public int reps;

    // Filled in from the exercises table when the set is read.
    public String exerciseName;
    public String muscle;

    public SetEntry() {
    }

    public SetEntry(String day, double weight, int reps) {
        this.day = day;
        this.weight = weight;
        this.reps = reps;
    }
}
