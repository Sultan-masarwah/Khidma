package com.example.khidmatest;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminFeedbackActivity extends AppCompatActivity {

    private FeedbackAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView recycler;

    // All loaded feedback (unfiltered)
    private final List<Map<String, Object>> allData = new ArrayList<>();
    private final List<String> allIds = new ArrayList<>();

    // Active filter: "all", "open", "resolved"
    private String activeFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_feedback);

        // Back button
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.adminToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        recycler = findViewById(R.id.recyclerFeedback);
        tvEmpty  = findViewById(R.id.tvEmpty);
        tvEmpty.setText("No feedback submitted yet");

        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FeedbackAdapter();
        recycler.setAdapter(adapter);

        // Filter chips
        ChipGroup chipGroup = findViewById(R.id.chipGroupFilter);
        chipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if      (checkedId == R.id.chipAll)      activeFilter = "all";
            else if (checkedId == R.id.chipOpen)     activeFilter = "open";
            else if (checkedId == R.id.chipResolved) activeFilter = "resolved";
            applyFilter();
        });

        // Clear resolved button
        Button btnClearResolved = findViewById(R.id.btnClearResolved);
        btnClearResolved.setOnClickListener(v -> clearResolved());

        loadFeedback();
    }

    // ── Load ──────────────────────────────────────────────────────────────────

    private void loadFeedback() {
        FirebaseFirestore.getInstance()
                .collection("feedback")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (snapshots == null) return;

                    allData.clear();
                    allIds.clear();

                    for (QueryDocumentSnapshot doc : snapshots) {
                        allData.add(doc.getData());
                        allIds.add(doc.getId());
                    }

                    applyFilter();
                });
    }

    private void applyFilter() {
        List<Map<String, Object>> filtered = new ArrayList<>();
        List<String> filteredIds = new ArrayList<>();

        for (int i = 0; i < allData.size(); i++) {
            String status = str(allData.get(i), "status");
            if ("all".equals(activeFilter)
                    || activeFilter.equals(status)) {
                filtered.add(allData.get(i));
                filteredIds.add(allIds.get(i));
            }
        }

        adapter.setData(filtered, filteredIds);
        boolean empty = filtered.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ── Clear resolved ────────────────────────────────────────────────────────

    private void clearResolved() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        int count = 0;
        for (int i = 0; i < allData.size(); i++) {
            if ("resolved".equals(str(allData.get(i), "status"))) {
                db.collection("feedback").document(allIds.get(i)).delete();
                count++;
            }
        }
        if (count > 0) {
            Toast.makeText(this, count + " resolved feedback(s) cleared",
                    Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "No resolved feedback to clear",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String str(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    // ── Inner Adapter ─────────────────────────────────────────────────────────

    class FeedbackAdapter extends RecyclerView.Adapter<FeedbackAdapter.VH> {

        private final List<Map<String, Object>> data = new ArrayList<>();
        private final List<String> ids = new ArrayList<>();

        void setData(List<Map<String, Object>> newData, List<String> newIds) {
            data.clear(); ids.clear();
            data.addAll(newData); ids.addAll(newIds);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_feedback, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Map<String, Object> item = data.get(position);
            String id = ids.get(position);

            String name       = str(item, "userName");
            String role       = str(item, "userRole");
            String category   = str(item, "category");
            String message    = str(item, "message");
            String status     = str(item, "status");
            String targetName = str(item, "targetName");
            String adminReply = str(item, "adminReply");
            long   ts = item.get("timestamp") instanceof Long
                    ? (Long) item.get("timestamp") : 0L;

            holder.tvUser.setText(name.isEmpty() ? "Unknown User" : name);
            holder.tvCategory.setText(category);
            holder.tvMessage.setText(message);

            String time = new SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                    .format(new Date(ts));
            holder.tvMeta.setText(role.toUpperCase() + "  •  " + time);

            // Show complaint target if present
            if (!targetName.isEmpty()) {
                holder.tvTarget.setText("⚠️ Complaint against: " + targetName);
                holder.tvTarget.setVisibility(View.VISIBLE);
            } else {
                holder.tvTarget.setVisibility(View.GONE);
            }

            // Show existing admin reply if present
            if (!adminReply.isEmpty()) {
                holder.tvAdminReply.setText(adminReply);
                holder.layoutAdminReply.setVisibility(View.VISIBLE);
            } else {
                holder.layoutAdminReply.setVisibility(View.GONE);
            }

            boolean resolved = "resolved".equals(status);

            // Status bar color
            holder.statusBar.setBackgroundColor(
                    resolved ? Color.parseColor("#4CAF50")
                            : Color.parseColor("#FF6B35")
            );

            // Resolve button
            if (resolved) {
                holder.btnResolve.setText("✓ Resolved");
                holder.btnResolve.setEnabled(false);
                holder.btnResolve.setAlpha(0.5f);
            } else {
                holder.btnResolve.setText("Resolve");
                holder.btnResolve.setEnabled(true);
                holder.btnResolve.setAlpha(1.0f);
                holder.btnResolve.setOnClickListener(v ->
                        FirebaseFirestore.getInstance()
                                .collection("feedback").document(id)
                                .update("status", "resolved")
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(holder.itemView.getContext(),
                                                "Marked as resolved",
                                                Toast.LENGTH_SHORT).show()
                                )
                );
            }

            // Reply button — toggle input visibility
            holder.btnReply.setOnClickListener(v -> {
                boolean showing = holder.layoutReplyInput.getVisibility() == View.VISIBLE;
                holder.layoutReplyInput.setVisibility(showing ? View.GONE : View.VISIBLE);
            });

            // Send reply
            holder.btnSendReply.setOnClickListener(v -> {
                String replyText = holder.editReply.getText().toString().trim();
                if (TextUtils.isEmpty(replyText)) {
                    Toast.makeText(holder.itemView.getContext(),
                            "Reply cannot be empty", Toast.LENGTH_SHORT).show();
                    return;
                }

                Map<String, Object> updates = new HashMap<>();
                updates.put("adminReply", replyText);
                updates.put("status",     "resolved"); // auto-resolve on reply

                FirebaseFirestore.getInstance()
                        .collection("feedback").document(id)
                        .update(updates)
                        .addOnSuccessListener(unused -> {
                            Toast.makeText(holder.itemView.getContext(),
                                    "Reply sent", Toast.LENGTH_SHORT).show();
                            holder.layoutReplyInput.setVisibility(View.GONE);
                            holder.editReply.setText("");

                            // Show reply immediately in UI
                            holder.tvAdminReply.setText(replyText);
                            holder.layoutAdminReply.setVisibility(View.VISIBLE);
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(holder.itemView.getContext(),
                                        "Failed to send reply",
                                        Toast.LENGTH_SHORT).show()
                        );
            });
        }

        @Override
        public int getItemCount() { return data.size(); }

        class VH extends RecyclerView.ViewHolder {
            View statusBar;
            TextView tvUser, tvCategory, tvMeta, tvMessage, tvTarget, tvAdminReply;
            LinearLayout layoutAdminReply, layoutReplyInput;
            TextInputEditText editReply;
            Button btnReply, btnResolve, btnSendReply;

            VH(@NonNull View v) {
                super(v);
                statusBar        = v.findViewById(R.id.feedbackStatusBar);
                tvUser           = v.findViewById(R.id.tvFeedbackUser);
                tvCategory       = v.findViewById(R.id.tvFeedbackCategory);
                tvMeta           = v.findViewById(R.id.tvFeedbackMeta);
                tvMessage        = v.findViewById(R.id.tvFeedbackMessage);
                tvTarget         = v.findViewById(R.id.tvFeedbackTarget);
                tvAdminReply     = v.findViewById(R.id.tvAdminReply);
                layoutAdminReply = v.findViewById(R.id.layoutAdminReply);
                layoutReplyInput = v.findViewById(R.id.layoutReplyInput);
                editReply        = v.findViewById(R.id.editAdminReply);
                btnReply         = v.findViewById(R.id.btnReplyFeedback);
                btnResolve       = v.findViewById(R.id.btnResolveFeedback);
                btnSendReply     = v.findViewById(R.id.btnSendReply);
            }
        }
    }
}