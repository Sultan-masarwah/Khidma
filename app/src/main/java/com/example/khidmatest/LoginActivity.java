package com.example.khidmatest;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText editEmail, editPassword;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        editEmail    = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        // if there is a logged-in user ignore this activity
        if (mAuth.getCurrentUser() != null) {
            loadUserRoleAndContinue(mAuth.getCurrentUser().getUid());
            return;
        }

        findViewById(R.id.btnLogin).setOnClickListener(v -> loginUser());

        findViewById(R.id.btnRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );
    }

    private void loginUser() {
        String email    = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            editEmail.setError("Email is required");
            editEmail.requestFocus();
            return; // ✅ stops here
        }

        if (TextUtils.isEmpty(password)) {
            editPassword.setError("Password is required");
            editPassword.requestFocus();
            return; // ✅ stops here
        }

        if (password.length() < 6) {
            editPassword.setError("Password must be at least 6 characters");
            editPassword.requestFocus();
            return; // ✅ stops here
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult ->
                        loadUserRoleAndContinue(mAuth.getCurrentUser().getUid())
                )
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Login failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void loadUserRoleAndContinue(String uid) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {

                    if (!doc.exists()) {
                        Toast.makeText(this, "User data not found",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String role = doc.getString("role");
                    UserSession.role = role;

                    if ("admin".equals(role)) {
                        startActivity(new Intent(this, AdminActivity.class));
                        finish();

                    } else if ("customer".equals(role)) {
                        checkCustomerProfile(uid);

                    } else if ("worker".equals(role)) {
                        checkWorkerProfile(uid);

                    } else {
                        startActivity(new Intent(this, MainActivity.class));
                        finish();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error loading user role",
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void checkCustomerProfile(String uid) {
        db.collection("customers").document(uid).get()
                .addOnSuccessListener(doc -> {
                    startActivity(new Intent(this,
                            doc.exists() ? MainActivity.class : ProfileActivity.class));
                    finish();
                });
    }

    private void checkWorkerProfile(String uid) {
        db.collection("workers").document(uid).get()
                .addOnSuccessListener(doc -> {
                    startActivity(new Intent(this,
                            doc.exists() ? MainActivity.class : WorkerProfileActivity.class));
                    finish();
                });
    }
}