package com.example.khidmatest;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText editName, editEmail, editPassword;
    private RadioGroup roleGroup;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        editName     = findViewById(R.id.editName);
        editEmail    = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        roleGroup    = findViewById(R.id.roleGroup);

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();

        findViewById(R.id.btnRegister).setOnClickListener(v -> registerUser());
        findViewById(R.id.btnLoginIfRegistered).setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class))
        );
    }

    private void registerUser() {
        String name     = editName.getText().toString().trim();
        String email    = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedRoleId = roleGroup.getCheckedRadioButtonId();
        if (selectedRoleId == -1) {
            Toast.makeText(this, "Select a role", Toast.LENGTH_SHORT).show();
            return;
        }

        String role = (selectedRoleId == R.id.radioWorker) ? "worker" : "customer";
        String collection = "worker".equals(role) ? "workers" : "customers";

        db.collection(collection)
                .get()
                .addOnSuccessListener(snapshots -> {
                    boolean nameTaken = false;
                    for (var doc : snapshots) {
                        String existingName = doc.getString("name");
                        if (existingName != null &&
                                existingName.trim().equalsIgnoreCase(name)) {
                            nameTaken = true;
                            break;
                        }
                    }

                    if (nameTaken) {
                        editName.setError("This name is already registered as a "
                                + role + ". Please use a different name.");
                        editName.requestFocus();
                        return;
                    }

                    createAccount(name, email, password, role);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Could not verify name. Try again.",
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void createAccount(String name, String email, String password, String role) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {

                    String uid = auth.getCurrentUser().getUid();

                    Map<String, Object> userData = new HashMap<>();
                    userData.put("name",  name);
                    userData.put("email", email);
                    userData.put("role",  role);

                    db.collection("users").document(uid)
                            .set(userData)
                            .addOnSuccessListener(aVoid -> {

                                Toast.makeText(this,
                                        "Registered successfully!",
                                        Toast.LENGTH_SHORT).show();

                                UserSession.role = role;

                                Intent intent;
                                if ("worker".equals(role)) {
                                    intent = new Intent(this, WorkerProfileActivity.class);
                                } else {
                                    intent = new Intent(this, ProfileActivity.class);
                                }
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                        | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                            });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Registration failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }
}