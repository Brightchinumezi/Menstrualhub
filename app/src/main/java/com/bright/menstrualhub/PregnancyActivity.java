package com.bright.menstrualhub;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.util.Calendar;

public class PregnancyActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pregnancy);

        TextInputEditText lmp = findViewById(R.id.lmpDate);
        TextInputEditText testDate = findViewById(R.id.pregnancyTestDate);
        TextInputEditText notes = findViewById(R.id.pregnancyNotes);
        Spinner result = findViewById(R.id.testResultSpinner);
        result.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Not tested", "Positive", "Negative", "Unclear"}));

        findViewById(R.id.savePregnancy).setOnClickListener(v -> {
            String lmpDate = value(lmp);
            String testDateValue = value(testDate);
            if (!lmpDate.isEmpty() && !validDate(lmpDate)) {
                Toast.makeText(this, "Use YYYY-MM-DD for the last menstrual period.", Toast.LENGTH_LONG).show();
                return;
            }
            if (!testDateValue.isEmpty() && !validDate(testDateValue)) {
                Toast.makeText(this, "Use YYYY-MM-DD for the test date.", Toast.LENGTH_LONG).show();
                return;
            }
            long userId = new AuthManager(this).getSessionUserId();
            new HealthRepository(this).savePregnancy(userId, lmpDate, testDateValue,
                    result.getSelectedItem().toString(), value(notes));
            String estimate = pregnancyEstimate(lmpDate);
            ((TextView) findViewById(R.id.pregnancyEstimate)).setText(estimate);
            Toast.makeText(this, "Pregnancy record saved.", Toast.LENGTH_SHORT).show();
        });
    }

    private String pregnancyEstimate(String lmpDate) {
        if (lmpDate.isEmpty()) return "Enter a last menstrual period to estimate a due date.";
        try {
            Calendar lmp = Calendar.getInstance();
            lmp.setTime(HealthRepository.ISO.parse(lmpDate));
            Calendar due = (Calendar) lmp.clone();
            due.add(Calendar.DAY_OF_YEAR, 280);
            return "Estimated due date: " + HealthRepository.ISO.format(due.getTime()) +
                    "\nDates are estimates only and a clinician should confirm gestational age.";
        } catch (ParseException e) {
            return "Enter a valid last menstrual period.";
        }
    }

    private boolean validDate(String date) {
        try {
            HealthRepository.ISO.setLenient(false);
            HealthRepository.ISO.parse(date);
            return date.matches("\\d{4}-\\d{2}-\\d{2}");
        } catch (ParseException e) {
            return false;
        }
    }

    private String value(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
