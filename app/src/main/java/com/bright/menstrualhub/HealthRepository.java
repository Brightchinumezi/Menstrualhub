package com.bright.menstrualhub;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class HealthRepository {
    public static final SimpleDateFormat ISO = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final Context context;
    private final DatabaseHelper dbHelper;

    public static class CycleRecord {
        public final long id;
        public final String startDate;
        public final String endDate;
        public final String flow;
        public final String symptoms;
        public final int painLevel;
        public final String notes;
        public CycleRecord(long id, String startDate, String endDate, String flow,
                           String symptoms, int painLevel, String notes) {
            this.id = id;
            this.startDate = startDate;
            this.endDate = endDate;
            this.flow = flow;
            this.symptoms = symptoms;
            this.painLevel = painLevel;
            this.notes = notes;
        }
    }

    public HealthRepository(Context context) {
        this.context = context.getApplicationContext();
        dbHelper = new DatabaseHelper(context);
    }

    public long addCycle(long userId, String startDate, String endDate, String flow,
                         String symptoms, int painLevel, String notes) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("start_date", startDate);
        values.put("end_date", endDate);
        values.put("flow", flow);
        values.put("symptoms", symptoms);
        values.put("pain_level", painLevel);
        values.put("notes", notes);
        values.put("created_at", System.currentTimeMillis());
        return db.insert("cycles", null, values);
    }

    public ArrayList<CycleRecord> getCycles(long userId) {
        ArrayList<CycleRecord> records = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT id,start_date,end_date,flow,symptoms,pain_level,notes FROM cycles " +
                        "WHERE user_id=? ORDER BY start_date DESC",
                new String[]{String.valueOf(userId)})) {
            while (c.moveToNext()) {
                records.add(new CycleRecord(c.getLong(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getString(4), c.getInt(5), c.getString(6)));
            }
        }
        return records;
    }

    public int getAverageCycleLength(ArrayList<CycleRecord> records) {
        if (records.size() < 2) return 28;
        ArrayList<Long> starts = new ArrayList<>();
        for (CycleRecord record : records) {
            try {
                Calendar day = Calendar.getInstance();
                day.setTime(ISO.parse(record.startDate));
                starts.add(day.getTimeInMillis());
            } catch (ParseException ignored) {
            }
        }
        if (starts.size() < 2) return 28;
        long total = 0;
        int count = 0;
        for (int i = 0; i < starts.size() - 1; i++) {
            long diff = Math.abs(starts.get(i) - starts.get(i + 1));
            total += diff / 86400000L;
            count++;
        }
        int average = count == 0 ? 28 : (int) (total / count);
        return Math.max(21, Math.min(45, average));
    }

    public String getCycleInsight(ArrayList<CycleRecord> records) {
        if (records.isEmpty()) return "Log your first period to begin cycle estimates.";
        int average = getAverageCycleLength(records);
        try {
            Calendar start = Calendar.getInstance();
            start.setTime(ISO.parse(records.get(0).startDate));
            Calendar ovulation = (Calendar) start.clone();
            ovulation.add(Calendar.DAY_OF_YEAR, average - 14);
            Calendar fertileStart = (Calendar) ovulation.clone();
            fertileStart.add(Calendar.DAY_OF_YEAR, -5);
            Calendar fertileEnd = (Calendar) ovulation.clone();
            fertileEnd.add(Calendar.DAY_OF_YEAR, 1);
            Calendar nextPeriod = (Calendar) start.clone();
            nextPeriod.add(Calendar.DAY_OF_YEAR, average);
            return "Estimated next period: " + ISO.format(nextPeriod.getTime()) +
                    "\nOvulation: " + ISO.format(ovulation.getTime()) +
                    "\nFertile window: " + ISO.format(fertileStart.getTime()) +
                    " to " + ISO.format(fertileEnd.getTime()) +
                    "\nAverage cycle: " + average + " days";
        } catch (ParseException e) {
            return "Average cycle: " + average + " days";
        }
    }

    public ArrayList<String> getScreeningFindings(ArrayList<CycleRecord> records) {
        ArrayList<String> findings = new ArrayList<>();
        if (records.isEmpty()) {
            findings.add("No cycle data yet. Logging patterns can help a clinician assess changes.");
            return findings;
        }
        int average = getAverageCycleLength(records);
        if (average < 21) findings.add("Cycles appear shorter than 21 days. This may warrant clinician review.");
        if (average > 35) findings.add("Cycles appear longer than 35 days. This may suggest irregular ovulation.");
        for (CycleRecord record : records) {
            if (record.painLevel >= 8) {
                findings.add("A severe pain rating was logged. Seek urgent care for sudden or incapacitating pain.");
                break;
            }
        }
        if (findings.isEmpty()) {
            findings.add("No alert pattern is apparent from the records entered.");
        }
        findings.add("This is screening guidance, not a diagnosis.");
        return findings;
    }

    public void savePregnancy(long userId, String lmp, String testDate, String testResult, String notes) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String dueDate = null;
        try {
            Calendar due = Calendar.getInstance();
            due.setTime(ISO.parse(lmp));
            due.add(Calendar.DAY_OF_YEAR, 280);
            dueDate = ISO.format(due.getTime());
        } catch (Exception ignored) {
        }
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("lmp_date", lmp);
        values.put("estimated_due_date", dueDate);
        values.put("pregnancy_test_date", testDate);
        values.put("test_result", testResult);
        values.put("notes", notes);
        values.put("updated_at", System.currentTimeMillis());
        db.insert("pregnancy", null, values);
    }
}
