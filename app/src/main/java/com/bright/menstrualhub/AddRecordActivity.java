package com.bright.menstrualhub;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.util.Calendar;
import java.util.Locale;

public class AddRecordActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_record);

        Spinner flow = findViewById(R.id.flowSpinner);
        flow.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Light", "Medium", "Heavy", "Very heavy"}));
        TextInputEditText start = findViewById(R.id.startDate);
        TextInputEditText end = findViewById(R.id.endDate);
        TextInputEditText symptoms = findViewById(R.id.symptoms);
        TextInputEditText notes = findViewById(R.id.notes);
        SeekBar pain = findViewById(R.id.painSlider);
        Calendar today = Calendar.getInstance();
        start.setText(HealthRepository.ISO.format(today.getTime()));

        findViewById(R.id.saveRecord).setOnClickListener(v -> {
            String startDate = value(start);
            String endDate = value(end);
            if (!validDate(startDate) || (!endDate.isEmpty() && !validDate(endDate))) {
                Toast.makeText(this, "Use valid YYYY-MM-DD dates.", Toast.LENGTH_LONG).show();
                return;
            }
            long userId = new AuthManager(this).getSessionUserId();
            long id = new HealthRepository(this).addCycle(userId, startDate, endDate,
                    flow.getSelectedItem().toString(), value(symptoms), pain.getProgress(), value(notes));
            if (id > 0) {
                Toast.makeText(this, "Record saved.", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Unable to save record.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean validDate(String date) {
        HealthRepository.ISO.setLenient(false);
        try {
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
