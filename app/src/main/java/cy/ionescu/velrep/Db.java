package cy.ionescu.velrep;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Local SQLite storage: the exercise catalogue and every logged set.
 * A "workout" is simply all the sets logged on one day.
 */
public final class Db extends SQLiteOpenHelper {
    private static final String FILE = "velrep.db";
    private static final int VERSION = 1;

    static final String SQL_CREATE_EXERCISES =
            "CREATE TABLE exercises ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL COLLATE NOCASE UNIQUE, "
                    + "muscle TEXT NOT NULL, "
                    + "custom INTEGER NOT NULL DEFAULT 0)";

    static final String SQL_CREATE_SETS =
            "CREATE TABLE sets ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "exercise_id INTEGER NOT NULL REFERENCES exercises(_id) ON DELETE CASCADE, "
                    + "day TEXT NOT NULL, "
                    + "weight REAL NOT NULL DEFAULT 0, "
                    + "reps INTEGER NOT NULL, "
                    + "created_at INTEGER NOT NULL)";

    static final String SQL_CREATE_INDEX_DAY = "CREATE INDEX idx_sets_day ON sets(day)";
    static final String SQL_CREATE_INDEX_EXERCISE = "CREATE INDEX idx_sets_exercise ON sets(exercise_id, day)";

    static final String SQL_EXERCISES =
            "SELECT _id, name, muscle, custom FROM exercises ORDER BY name COLLATE NOCASE";

    static final String SQL_EXERCISE =
            "SELECT _id, name, muscle, custom FROM exercises WHERE _id = ?";

    /** Args: first day of the "recent" window, limit. Most often used recently first, then most used overall. */
    static final String SQL_FREQUENT =
            "SELECT e._id, e.name, e.muscle, e.custom, "
                    + "SUM(CASE WHEN d.day >= ? THEN 1 ELSE 0 END) AS recent, COUNT(*) AS total "
                    + "FROM exercises e "
                    + "JOIN (SELECT DISTINCT exercise_id, day FROM sets) d ON d.exercise_id = e._id "
                    + "GROUP BY e._id "
                    + "ORDER BY recent DESC, total DESC, e.name COLLATE NOCASE "
                    + "LIMIT ?";

    static final String SQL_SETS_OF_DAY =
            "SELECT s._id, s.exercise_id, s.day, s.weight, s.reps, e.name, e.muscle "
                    + "FROM sets s JOIN exercises e ON e._id = s.exercise_id "
                    + "WHERE s.day = ? ORDER BY s._id";

    static final String SQL_SETS_OF_EXERCISE_DAY =
            "SELECT s._id, s.exercise_id, s.day, s.weight, s.reps, e.name, e.muscle "
                    + "FROM sets s JOIN exercises e ON e._id = s.exercise_id "
                    + "WHERE s.exercise_id = ? AND s.day = ? ORDER BY s._id";

    static final String SQL_SETS_OF_EXERCISE_RANGE =
            "SELECT s._id, s.exercise_id, s.day, s.weight, s.reps, e.name, e.muscle "
                    + "FROM sets s JOIN exercises e ON e._id = s.exercise_id "
                    + "WHERE s.exercise_id = ? AND s.day >= ? AND s.day <= ? ORDER BY s.day, s._id";

    static final String SQL_PREVIOUS_DAY =
            "SELECT MAX(day) FROM sets WHERE exercise_id = ? AND day < ?";

    static final String SQL_BEST_SET =
            "SELECT s._id, s.exercise_id, s.day, s.weight, s.reps, e.name, e.muscle "
                    + "FROM sets s JOIN exercises e ON e._id = s.exercise_id "
                    + "WHERE s.exercise_id = ? ORDER BY s.weight DESC, s.reps DESC, s.day LIMIT 1";

    static final String SQL_COUNT_SETS =
            "SELECT COUNT(*) FROM sets WHERE exercise_id = ?";

    static final String SQL_DAYS_IN_RANGE =
            "SELECT DISTINCT day FROM sets WHERE day >= ? AND day <= ?";

    static final String SQL_HISTORY =
            "SELECT day, COUNT(DISTINCT exercise_id), COUNT(*), SUM(reps), SUM(weight * reps) "
                    + "FROM sets GROUP BY day ORDER BY day DESC";

    static final String SQL_HISTORY_NAMES =
            "SELECT s.day, e.name FROM sets s JOIN exercises e ON e._id = s.exercise_id "
                    + "GROUP BY s.day, s.exercise_id ORDER BY s.day DESC, MIN(s._id)";

    static final String SQL_TOTALS =
            "SELECT COUNT(DISTINCT day), COUNT(*), COALESCE(SUM(reps), 0), COALESCE(SUM(weight * reps), 0), "
                    + "MIN(day), MAX(day) FROM sets WHERE day >= ? AND day <= ?";

    static final String SQL_MUSCLES =
            "SELECT e.muscle, COUNT(*) AS n FROM sets s JOIN exercises e ON e._id = s.exercise_id "
                    + "WHERE s.day >= ? AND s.day <= ? GROUP BY e.muscle ORDER BY n DESC, e.muscle";

    static final String SQL_EXERCISES_IN_RANGE =
            "SELECT e._id, e.name, e.muscle, e.custom, COUNT(DISTINCT s.day) AS days "
                    + "FROM sets s JOIN exercises e ON e._id = s.exercise_id "
                    + "WHERE s.day >= ? AND s.day <= ? "
                    + "GROUP BY e._id ORDER BY days DESC, e.name COLLATE NOCASE";

    static final String SQL_ALL_SETS =
            "SELECT s._id, s.exercise_id, s.day, s.weight, s.reps, e.name, e.muscle "
                    + "FROM sets s JOIN exercises e ON e._id = s.exercise_id ORDER BY s.day, s._id";

    private static Db instance;

    public static synchronized Db get(Context context) {
        if (instance == null) instance = new Db(context.getApplicationContext());
        return instance;
    }

    private Db(Context context) {
        super(context, FILE, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_EXERCISES);
        db.execSQL(SQL_CREATE_SETS);
        db.execSQL(SQL_CREATE_INDEX_DAY);
        db.execSQL(SQL_CREATE_INDEX_EXERCISE);
        for (String[] row : SeedExercises.ALL) {
            ContentValues v = new ContentValues();
            v.put("name", row[0]);
            v.put("muscle", row[1]);
            v.put("custom", 0);
            db.insert("exercises", null, v);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the only schema so far.
    }

    // ---------------------------------------------------------------- exercises

    public List<Exercise> exercises() {
        return queryExercises(SQL_EXERCISES, null);
    }

    public Exercise exercise(long id) {
        List<Exercise> list = queryExercises(SQL_EXERCISE, args(id));
        return list.isEmpty() ? null : list.get(0);
    }

    /** Exercises the user does most often: recent habits first, then all-time favourites. */
    public List<Exercise> frequentExercises(int limit) {
        String recentFrom = LocalDate.now().minusDays(90).toString();
        return queryExercises(SQL_FREQUENT, new String[]{recentFrom, String.valueOf(limit)});
    }

    /** Exercises with at least one set in the range, most often trained first. */
    public List<Exercise> exercisesInRange(String from, String to) {
        return queryExercises(SQL_EXERCISES_IN_RANGE, new String[]{from, to});
    }

    /** @return the new id, or -1 if an exercise with this name already exists */
    public long addExercise(String name, String muscle) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("muscle", muscle);
        v.put("custom", 1);
        try {
            return getWritableDatabase().insertOrThrow("exercises", null, v);
        } catch (SQLiteConstraintException e) {
            return -1;
        }
    }

    /** @return false if another exercise already has this name */
    public boolean updateExercise(long id, String name, String muscle) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("muscle", muscle);
        try {
            getWritableDatabase().update("exercises", v, "_id = ?", args(id));
            return true;
        } catch (SQLiteConstraintException e) {
            return false;
        }
    }

    /** Deletes the exercise together with all of its logged sets. */
    public void deleteExercise(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("sets", "exercise_id = ?", args(id));
            db.delete("exercises", "_id = ?", args(id));
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // --------------------------------------------------------------------- sets

    public long addSet(long exerciseId, String day, double weight, int reps) {
        ContentValues v = new ContentValues();
        v.put("exercise_id", exerciseId);
        v.put("day", day);
        v.put("weight", weight);
        v.put("reps", reps);
        v.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("sets", null, v);
    }

    public void updateSet(long id, double weight, int reps) {
        ContentValues v = new ContentValues();
        v.put("weight", weight);
        v.put("reps", reps);
        getWritableDatabase().update("sets", v, "_id = ?", args(id));
    }

    public void deleteSet(long id) {
        getWritableDatabase().delete("sets", "_id = ?", args(id));
    }

    public void deleteExerciseDay(long exerciseId, String day) {
        getWritableDatabase().delete("sets", "exercise_id = ? AND day = ?",
                new String[]{String.valueOf(exerciseId), day});
    }

    public void deleteDay(String day) {
        getWritableDatabase().delete("sets", "day = ?", new String[]{day});
    }

    /** The days in a range (inclusive) that have at least one set. */
    public Set<String> daysWithSets(String from, String to) {
        Set<String> out = new HashSet<>();
        try (Cursor c = getReadableDatabase().rawQuery(SQL_DAYS_IN_RANGE, new String[]{from, to})) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return out;
    }

    /** All sets logged on a day, in the order they were entered. */
    public List<SetEntry> setsOfDay(String day) {
        return querySets(SQL_SETS_OF_DAY, new String[]{day});
    }

    public List<SetEntry> sets(long exerciseId, String day) {
        return querySets(SQL_SETS_OF_EXERCISE_DAY, new String[]{String.valueOf(exerciseId), day});
    }

    /** The last day before {@code day} on which the exercise was done, or null. */
    public String previousDay(long exerciseId, String day) {
        try (Cursor c = getReadableDatabase().rawQuery(SQL_PREVIOUS_DAY,
                new String[]{String.valueOf(exerciseId), day})) {
            return c.moveToFirst() && !c.isNull(0) ? c.getString(0) : null;
        }
    }

    /** The heaviest set ever logged for the exercise, or null. */
    public SetEntry bestSet(long exerciseId) {
        List<SetEntry> list = querySets(SQL_BEST_SET, args(exerciseId));
        return list.isEmpty() ? null : list.get(0);
    }

    public int countSets(long exerciseId) {
        try (Cursor c = getReadableDatabase().rawQuery(SQL_COUNT_SETS, args(exerciseId))) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /** Sessions of one exercise in a date range, oldest first. */
    public List<Session> sessions(long exerciseId, String from, String to) {
        List<SetEntry> sets = querySets(SQL_SETS_OF_EXERCISE_RANGE,
                new String[]{String.valueOf(exerciseId), from, to});
        List<Session> out = new ArrayList<>();
        Session current = null;
        for (SetEntry s : sets) {
            if (current == null || !current.day.equals(s.day)) {
                current = new Session(s.day);
                out.add(current);
            }
            current.sets.add(s);
        }
        return out;
    }

    // ------------------------------------------------------------------ history

    public static final class DaySummary {
        public String day;
        public int exercises;
        public int sets;
        public int reps;
        public double volume;
        public String names = "";
    }

    /** One entry per day with at least one set, newest first. */
    public List<DaySummary> history() {
        List<DaySummary> out = new ArrayList<>();
        Map<String, DaySummary> byDay = new HashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery(SQL_HISTORY, null)) {
            while (c.moveToNext()) {
                DaySummary d = new DaySummary();
                d.day = c.getString(0);
                d.exercises = c.getInt(1);
                d.sets = c.getInt(2);
                d.reps = c.getInt(3);
                d.volume = c.getDouble(4);
                out.add(d);
                byDay.put(d.day, d);
            }
        }
        try (Cursor c = getReadableDatabase().rawQuery(SQL_HISTORY_NAMES, null)) {
            while (c.moveToNext()) {
                DaySummary d = byDay.get(c.getString(0));
                if (d != null) d.names = d.names.isEmpty() ? c.getString(1) : d.names + ", " + c.getString(1);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ reports

    public static final class Totals {
        public int workouts;
        public int sets;
        public int reps;
        public double volume;
        public String firstDay;
        public String lastDay;
    }

    public Totals totals(String from, String to) {
        Totals t = new Totals();
        try (Cursor c = getReadableDatabase().rawQuery(SQL_TOTALS, new String[]{from, to})) {
            if (c.moveToFirst()) {
                t.workouts = c.getInt(0);
                t.sets = c.getInt(1);
                t.reps = c.getInt(2);
                t.volume = c.getDouble(3);
                t.firstDay = c.isNull(4) ? null : c.getString(4);
                t.lastDay = c.isNull(5) ? null : c.getString(5);
            }
        }
        return t;
    }

    public List<ReportData.MuscleCount> muscleCounts(String from, String to) {
        List<ReportData.MuscleCount> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(SQL_MUSCLES, new String[]{from, to})) {
            while (c.moveToNext()) {
                out.add(new ReportData.MuscleCount(c.getString(0), c.getInt(1)));
            }
        }
        return out;
    }

    /**
     * Collects everything a report needs.
     *
     * @param onlyExerciseId restrict the report to one exercise, or -1 for all of them
     */
    public ReportData report(Period period, LocalDate today, long onlyExerciseId, Metric metric, String unit) {
        String from = period.from(today);
        String to = period.to(today);

        ReportData d = new ReportData();
        d.periodLabel = period.label;
        d.generatedDay = today.toString();
        d.unit = unit;
        d.metric = metric;
        d.singleExercise = onlyExerciseId >= 0;

        Totals t = totals(from, to);
        d.workouts = t.workouts;
        d.sets = t.sets;
        d.reps = t.reps;
        d.volume = t.volume;
        d.firstDay = t.firstDay;
        d.lastDay = t.lastDay;
        d.muscles.addAll(muscleCounts(from, to));

        for (Exercise e : exercisesInRange(from, to)) {
            if (onlyExerciseId >= 0 && e.id != onlyExerciseId) continue;
            List<Session> sessions = sessions(e.id, from, to);
            if (sessions.isEmpty()) continue;
            d.exercises.add(new ReportData.ExerciseReport(e, sessions));
            if (d.singleExercise) {
                d.firstDay = sessions.get(0).day;
                d.lastDay = sessions.get(sessions.size() - 1).day;
            }
        }
        return d;
    }

    /** The whole log as CSV: one line per set. */
    public String csv(String unit) {
        StringBuilder sb = new StringBuilder("date,exercise,muscle_group,set,weight_" + unit + ",reps\n");
        String lastKey = "";
        int setNo = 0;
        for (SetEntry s : querySets(SQL_ALL_SETS, null)) {
            String key = s.day + "/" + s.exerciseId;
            setNo = key.equals(lastKey) ? setNo + 1 : 1;
            lastKey = key;
            sb.append(s.day).append(',')
                    .append(csvField(s.exerciseName)).append(',')
                    .append(csvField(s.muscle)).append(',')
                    .append(setNo).append(',')
                    .append(Fmt.plain(s.weight)).append(',')
                    .append(s.reps).append('\n');
        }
        return sb.toString();
    }

    static String csvField(String s) {
        if (s.indexOf(',') < 0 && s.indexOf('"') < 0 && s.indexOf('\n') < 0) return s;
        return '"' + s.replace("\"", "\"\"") + '"';
    }

    // ------------------------------------------------------------------ helpers

    private static String[] args(long id) {
        return new String[]{String.valueOf(id)};
    }

    private List<Exercise> queryExercises(String sql, String[] args) {
        List<Exercise> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) {
                out.add(new Exercise(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3) != 0));
            }
        }
        return out;
    }

    private List<SetEntry> querySets(String sql, String[] args) {
        List<SetEntry> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) {
                SetEntry s = new SetEntry();
                s.id = c.getLong(0);
                s.exerciseId = c.getLong(1);
                s.day = c.getString(2);
                s.weight = c.getDouble(3);
                s.reps = c.getInt(4);
                s.exerciseName = c.getString(5);
                s.muscle = c.getString(6);
                out.add(s);
            }
        }
        return out;
    }
}
