package com.example.khidmatest;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WorkerProfileActivity extends DrawerActivity {

    private EditText editName, editPhone, editService, editDescription, editHourlyRate;
    private Spinner spinnerGovernorate;
    private TextView textCurrentRating;
    private FirebaseFirestore db;
    private String uid;

    private static final List<String> GOVERNORATES = Arrays.asList(
            "Select Governorate",
            "Amman", "Zarqa", "Irbid", "Balqa", "Aqaba", "Mafraq",
            "Jerash", "Ajloun", "Madaba", "Karak", "Tafilah", "Ma'an"
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!"worker".equals(UserSession.role)) { finish(); return; }

        getLayoutInflater().inflate(R.layout.activity_worker_profile, contentFrame, true);

        editName           = findViewById(R.id.editName);
        editPhone          = findViewById(R.id.editPhone);
        editService        = findViewById(R.id.editService);
        editDescription    = findViewById(R.id.editDescription);
        editHourlyRate     = findViewById(R.id.editHourlyRate);
        spinnerGovernorate = findViewById(R.id.spinnerGovernorate);
        textCurrentRating  = findViewById(R.id.textCurrentRating);

        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        db  = FirebaseFirestore.getInstance();

        setupGovernorateSpinner();
        loadProfile();
        findViewById(R.id.btnSave).setOnClickListener(v -> saveProfile());
    }

    private void setupGovernorateSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, GOVERNORATES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerGovernorate.setAdapter(adapter);
    }

    private void loadProfile() {
        db.collection("workers").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        editName.setText(doc.getString("name"));
                        editPhone.setText(doc.getString("phone"));
                        editService.setText(doc.getString("service"));
                        editDescription.setText(doc.getString("description"));

                        Double rate = doc.getDouble("hourlyRate");
                        if (rate != null) editHourlyRate.setText(String.valueOf(rate));

                        String savedGov = doc.getString("governorate");
                        if (savedGov != null) {
                            int index = GOVERNORATES.indexOf(savedGov);
                            if (index >= 0) spinnerGovernorate.setSelection(index);
                        }

                        Double rating    = doc.getDouble("rating");
                        Long ratingCount = doc.getLong("ratingCount");
                        if (rating != null && ratingCount != null && ratingCount > 0) {
                            textCurrentRating.setText(String.format(Locale.US,
                                    "Your Rating: ⭐ %.1f  (%d review%s)",
                                    rating, ratingCount, ratingCount == 1 ? "" : "s"));
                        } else {
                            textCurrentRating.setText("Your Rating: Not rated yet");
                        }

                    } else {
                        // First time — pre-fill name from registration
                        db.collection("users").document(uid).get()
                                .addOnSuccessListener(userDoc -> {
                                    String name = userDoc.getString("name");
                                    if (name != null) editName.setText(name);
                                });
                        textCurrentRating.setText("Your Rating: Not rated yet");
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading profile",
                                Toast.LENGTH_SHORT).show());
    }

    private void saveProfile() {
        String name          = editName.getText().toString().trim();
        String phone         = editPhone.getText().toString().trim();
        String service       = editService.getText().toString().trim();
        String description   = editDescription.getText().toString().trim();
        String hourlyRateStr = editHourlyRate.getText().toString().trim();
        String governorate   = spinnerGovernorate.getSelectedItem().toString();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(service)) {
            Toast.makeText(this, "Name and service are required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(phone)) {
            Toast.makeText(this, "Phone number is required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(hourlyRateStr)) {
            Toast.makeText(this, "Hourly rate is required", Toast.LENGTH_SHORT).show();
            return;
        }
        if ("Select Governorate".equals(governorate)) {
            Toast.makeText(this, "Please select your governorate", Toast.LENGTH_SHORT).show();
            return;
        }

        double hourlyRate;
        try {
            hourlyRate = Double.parseDouble(hourlyRateStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid hourly rate", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("name",        name);
        updates.put("phone",       phone);
        updates.put("service",     service);
        updates.put("description", description);
        updates.put("hourlyRate",  hourlyRate);
        updates.put("governorate", governorate);
        updates.put("userId",      uid);

        db.collection("workers").document(uid)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Profile saved!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onBackPressed() {
        Toast.makeText(this, "Please complete your profile first",
                Toast.LENGTH_SHORT).show();
    }
}