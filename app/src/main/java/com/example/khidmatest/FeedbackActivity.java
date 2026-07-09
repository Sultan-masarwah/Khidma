package com.example.khidmatest;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FeedbackActivity extends DrawerActivity {

    private Spinner spinnerCategory;
    private TextInputEditText editMessage;
    private FirebaseFirestore db;
    private String uid;

    // Complaint target section
    private LinearLayout layoutComplaintTarget;
    private TextView tvComplaintTargetLabel, tvComplaintLoading, tvNoHistory;
    private RecyclerView recyclerComplaintTargets;
    private ComplaintTargetAdapter targetAdapter;

    // Selected complaint target (null if not a complaint or none selected)
    private String selectedTargetId   = null;
    private String selectedTargetName = null;

    private static final List<String> CATEGORIES = Arrays.asList(
            "Select Category",
            "Bug / App Issue",
            "Worker Complaint",
            "Customer Complaint",
            "Payment Issue",
            "Suggestion",
            "Other"
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getLayoutInflater().inflate(R.layout.activity_feedback, contentFrame, true);

        db  = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        spinnerCategory        = findViewById(R.id.spinnerCategory);
        editMessage            = findViewById(R.id.editMessage);
        layoutComplaintTarget  = findViewById(R.id.layoutComplaintTarget);
        tvComplaintTargetLabel = findViewById(R.id.tvComplaintTargetLabel);
        tvComplaintLoading     = findViewById(R.id.tvComplaintLoading);
        tvNoHistory            = findViewById(R.id.tvNoHistory);
        recyclerComplaintTargets = findViewById(R.id.recyclerComplaintTargets);
        Button btnSubmit       = findViewById(R.id.btnSubmitFeedback);

        recyclerComplaintTargets.setLayoutManager(new LinearLayoutManager(this));
        recyclerComplaintTargets.setNestedScrollingEnabled(false);
        targetAdapter = new ComplaintTargetAdapter();
        recyclerComplaintTargets.setAdapter(targetAdapter);

        // Setup category spinner
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CATEGORIES
        );
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(catAdapter);

        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                onCategorySelected(CATEGORIES.get(pos));
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnSubmit.setOnClickListener(v -> submitFeedback());
    }

    // ── Category selection logic ──────────────────────────────────────────────

    private void onCategorySelected(String category) {
        // Reset target selection
        selectedTargetId   = null;
        selectedTargetName = null;
        targetAdapter.clearSelection();

        if ("Worker Complaint".equals(category)) {
            layoutComplaintTarget.setVisibility(View.VISIBLE);
            tvComplaintTargetLabel.setText("Who are you complaining about?");
            loadComplaintTargets("worker"); // customer sees their workers

        } else if ("Customer Complaint".equals(category)) {
            layoutComplaintTarget.setVisibility(View.VISIBLE);
            tvComplaintTargetLabel.setText("Who are you complaining about?");
            loadComplaintTargets("customer"); // worker sees their customers

        } else {
            layoutComplaintTarget.setVisibility(View.GONE);
            targetAdapter.setTargets(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        }
    }

    // ── Load targets from completed jobs ─────────────────────────────────────

    private void loadComplaintTargets(String targetRole) {
        tvComplaintLoading.setVisibility(View.VISIBLE);
        tvNoHistory.setVisibility(View.GONE);
        recyclerComplaintTargets.setVisibility(View.GONE);

        // Determine query field based on current user role
        String queryField = "customer".equals(UserSession.role) ? "customerId" : "workerId";
        String nameField  = "worker".equals(targetRole)         ? "workerName" : "customerName";
        String idField    = "worker".equals(targetRole)         ? "workerId"   : "customerId";

        db.collection("jobs")
                .whereEqualTo(queryField, uid)
                .whereEqualTo("status", "completed")
                .get()
                .addOnSuccessListener(query -> {
                    tvComplaintLoading.setVisibility(View.GONE);

                    // Deduplicate by target ID
                    List<String> names   = new ArrayList<>();
                    List<String> ids     = new ArrayList<>();
                    List<String> details = new ArrayList<>();
                    List<String> seenIds = new ArrayList<>();

                    for (QueryDocumentSnapshot doc : query) {
                        String targetId   = doc.getString(idField);
                        String targetName = doc.getString(nameField);
                        String service    = doc.getString("service");

                        if (targetId != null && !seenIds.contains(targetId)) {
                            seenIds.add(targetId);
                            ids.add(targetId);
                            names.add(targetName != null ? targetName : "Unknown");
                            details.add(service != null ? "Service: " + service : "");
                        }
                    }

                    if (ids.isEmpty()) {
                        tvNoHistory.setVisibility(View.VISIBLE);
                        recyclerComplaintTargets.setVisibility(View.GONE);
                    } else {
                        tvNoHistory.setVisibility(View.GONE);
                        recyclerComplaintTargets.setVisibility(View.VISIBLE);
                        targetAdapter.setTargets(ids, names, details);
                    }
                })
                .addOnFailureListener(e -> {
                    tvComplaintLoading.setVisibility(View.GONE);
                    tvNoHistory.setText("Failed to load. Please try again.");
                    tvNoHistory.setVisibility(View.VISIBLE);
                });
    }

    // ── Submit feedback ───────────────────────────────────────────────────────

    private void submitFeedback() {
        String category = spinnerCategory.getSelectedItem().toString();
        String message  = editMessage.getText().toString().trim();

        if ("Select Category".equals(category)) {
            Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }

        // If complaint category — must select a target
        boolean isComplaint = "Worker Complaint".equals(category)
                || "Customer Complaint".equals(category);

        if (isComplaint && selectedTargetId == null) {
            Toast.makeText(this,
                    "Please select who you are complaining about",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(message)) {
            editMessage.setError("Please describe your feedback");
            editMessage.requestFocus();
            return;
        }
        if (message.length() < 10) {
            editMessage.setError("Feedback is too short");
            editMessage.requestFocus();
            return;
        }

        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("name");
                    if (name == null) name = doc.getString("email");

                    Map<String, Object> feedback = new HashMap<>();
                    feedback.put("userId",    uid);
                    feedback.put("userName",  name);
                    feedback.put("userRole",  UserSession.role);
                    feedback.put("category",  category);
                    feedback.put("message",   message);
                    feedback.put("status",    "open");
                    feedback.put("timestamp", System.currentTimeMillis());

                    // Attach complaint target if applicable
                    if (isComplaint && selectedTargetId != null) {
                        feedback.put("targetId",   selectedTargetId);
                        feedback.put("targetName", selectedTargetName);
                    }

                    db.collection("feedback").add(feedback)
                            .addOnSuccessListener(ref -> {
                                Toast.makeText(this,
                                        "Feedback submitted. Thank you!",
                                        Toast.LENGTH_LONG).show();
                                editMessage.setText("");
                                spinnerCategory.setSelection(0);
                                selectedTargetId   = null;
                                selectedTargetName = null;
                                targetAdapter.clearSelection();
                                layoutComplaintTarget.setVisibility(View.GONE);
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            "Failed to submit. Please try again.",
                                            Toast.LENGTH_SHORT).show()
                            );
                });
    }

    // ── Complaint Target Adapter ──────────────────────────────────────────────

    class ComplaintTargetAdapter
            extends RecyclerView.Adapter<ComplaintTargetAdapter.VH> {

        private final List<String> ids     = new ArrayList<>();
        private final List<String> names   = new ArrayList<>();
        private final List<String> details = new ArrayList<>();
        private int selectedPosition = -1;

        void setTargets(List<String> newIds, List<String> newNames,
                        List<String> newDetails) {
            ids.clear(); names.clear(); details.clear();
            ids.addAll(newIds);
            names.addAll(newNames);
            details.addAll(newDetails);
            selectedPosition = -1;
            notifyDataSetChanged();
        }

        void clearSelection() {
            selectedPosition = -1;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_complaint_target, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            boolean selected = (position == selectedPosition);

            holder.tvName.setText(names.get(position));
            holder.tvDetail.setText(details.get(position));
            holder.tvCheck.setVisibility(selected ? View.VISIBLE : View.GONE);
            holder.selectionBar.setBackgroundColor(
                    selected ? 0xFF6200EE : 0xFFDDDDDD
            );

            holder.itemView.setOnClickListener(v -> {
                int prev = selectedPosition;
                selectedPosition   = holder.getAdapterPosition();
                selectedTargetId   = ids.get(selectedPosition);
                selectedTargetName = names.get(selectedPosition);
                notifyItemChanged(prev);
                notifyItemChanged(selectedPosition);
            });
        }

        @Override
        public int getItemCount() { return ids.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvDetail, tvCheck;
            View selectionBar;

            VH(@NonNull View v) {
                super(v);
                tvName       = v.findViewById(R.id.tvTargetName);
                tvDetail     = v.findViewById(R.id.tvTargetDetail);
                tvCheck      = v.findViewById(R.id.tvCheck);
                selectionBar = v.findViewById(R.id.viewSelectionBar);
            }
        }
    }
}