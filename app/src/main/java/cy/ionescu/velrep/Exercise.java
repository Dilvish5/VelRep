package cy.ionescu.velrep;

/** An exercise from the built-in catalogue or one added by the user. */
public final class Exercise {
    public long id;
    public String name;
    public String muscle;
    public boolean custom;

    public Exercise() {
    }

    public Exercise(long id, String name, String muscle, boolean custom) {
        this.id = id;
        this.name = name;
        this.muscle = muscle;
        this.custom = custom;
    }

    @Override
    public String toString() {
        return name;
    }
}
