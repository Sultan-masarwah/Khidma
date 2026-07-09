package com.example.khidmatest;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProfileActivity extends DrawerActivity {

    private TextInputEditText editName, editEmail, editPhone;
    private Spinner spinnerGovernorate;
    private Button btnSaveProfile;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userId;

    private static final List<String> GOVERNORATES = Arrays.asList(
            "Select Governorate",
            "Amman",
            "Zarqa",
            "Irbid",
            "Balqa",
            "Aqaba",
            "Mafraq",
            "Jerash",
            "Ajloun",
            "Madaba",
            "Karak",
            "Tafilah",
            "Ma'an"
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!"customer".equals(UserSession.role)) {
            finish();
            return;
        }

        getLayoutInflater().inflate(R.layout.activity_profile, contentFrame, true);

        mAuth  = FirebaseAuth.getInstance();
        db     = FirebaseFirestore.getInstance();
        userId = mAuth.getCurrentUser().getUid();

        editName           = findViewById(R.id.firstName);
        editEmail          = findViewById(R.id.email);
        editPhone          = findViewById(R.id.phone);
        spinnerGovernorate = findViewById(R.id.spinnerGovernorate);
        btnSaveProfile     = findViewById(R.id.btnSaveProfile);

        // Pre-fill email (read-only)
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) editEmail.setText(user.getEmail());

        setupGovernorateSpinner();
        loadProfile();
        btnSaveProfile.setOnClickListener(v -> saveProfile());
    }

    private void setupGovernorateSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                GOVERNORATES
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerGovernorate.setAdapter(adapter);
    }

    private void loadProfile() {
        db.collection("customers").document(userId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        editName.setText(doc.getString("name"));
                        editPhone.setText(doc.getString("phone"));

                        // Restore saved governorate
                        String savedGov = doc.getString("governorate");
                        if (savedGov != null) {
                            int index = GOVERNORATES.indexOf(savedGov);
                            if (index >= 0) spinnerGovernorate.setSelection(index);
                        }
                    } else {
                        // First time — pre-fill name from registration
                        db.collection("users").document(userId)
                                .get()
                                .addOnSuccessListener(userDoc -> {
                                    if (userDoc.exists()) {
                                        String name = userDoc.getString("name");
                                        if (name != null && !name.isEmpty())
                                            editName.setText(name);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading profile",
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void saveProfile() {
        String name        = editName.getText().toString().trim();
        String phone       = editPhone.getText().toString().trim();
        String governorate = spinnerGovernorate.getSelectedItem().toString();

        if (TextUtils.isEmpty(name)) {
            editName.setError("Name is required");
            editName.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(phone)) {
            editPhone.setError("Phone is required");
            editPhone.requestFocus();
            return;
        }
        if ("Select Governorate".equals(governorate)) {
            Toast.makeText(this, "Please select your governorate",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("name",        name);
        data.put("phone",       phone);
        data.put("governorate", governorate);
        data.put("email",       editEmail.getText().toString());
        data.put("userId",      userId);

        db.collection("customers").document(userId)
                .set(data)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Profile saved!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }

    @Override
    public void onBackPressed() {
        Toast.makeText(this, "Please complete your profile first",
                Toast.LENGTH_SHORT).show();
    }
}