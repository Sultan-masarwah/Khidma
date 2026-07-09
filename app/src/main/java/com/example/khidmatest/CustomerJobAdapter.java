package com.example.khidmatest;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CustomerJobAdapter
        extends RecyclerView.Adapter<CustomerJobAdapter.ViewHolder> {

    private final List<Job> jobs = new ArrayList<>();

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_customer_job, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Job job = jobs.get(position);

        holder.workerName.setText(job.getWorkerName());
        holder.service.setText("Service: " + job.getService());
        holder.rate.setText("Rate: $" + job.getHourlyRate() + "/hr");

        String status = job.getStatus();
        holder.status.setText(status.toUpperCase());

        // Status bar color
        switch (status) {
            case "pending":
                holder.statusBar.setBackgroundColor(Color.parseColor("#FF6B35"));
                break;
            case "accepted":
                holder.statusBar.setBackgroundColor(Color.parseColor("#4CAF50"));
                break;
            case "completed":
                holder.statusBar.setBackgroundColor(Color.parseColor("#2196F3"));
                break;
            default:
                holder.statusBar.setBackgroundColor(Color.parseColor("#9E9E9E"));
                break;
        }

        // Show worker phone only when accepted
        if ("accepted".equals(status)) {
            holder.layoutPhone.setVisibility(View.VISIBLE);
            holder.tvPhone.setText("Loading...");
            FirebaseFirestore.getInstance()
                    .collection("workers")
                    .document(job.getWorkerId())
                    .get()
                    .addOnSuccessListener(doc -> {
                        String phone = doc.getString("phone");
                        holder.tvPhone.setText(
                                (phone != null && !phone.isEmpty())
                                        ? phone
                                        : "Not provided");
                    });
        } else {
            holder.layoutPhone.setVisibility(View.GONE);
        }

        // Cancel — only for pending
        if ("pending".equals(status)) {
            holder.btnCancel.setVisibility(View.VISIBLE);
            holder.btnCancel.setOnClickListener(v -> showCancelDialog(holder, job));
        } else {
            holder.btnCancel.setVisibility(View.GONE);
        }

        // Rate — only for completed and not yet rated
        if ("completed".equals(status) && job.getRating() == null) {
            holder.btnRate.setVisibility(View.VISIBLE);
            holder.btnRate.setOnClickListener(v -> showRatingDialog(holder, job));
        } else {
            holder.btnRate.setVisibility(View.GONE);
        }
    }

    // ── Cancel dialog ─────────────────────────────────────────────────────────

    private void showCancelDialog(ViewHolder holder, Job job) {
        new AlertDialog.Builder(holder.itemView.getContext())
                .setTitle("Cancel Request")
                .setMessage("Cancel your request for " + job.getWorkerName() + "?")
                .setPositiveButton("Yes, Cancel", (d, w) -> {

                    FirebaseFirestore db = FirebaseFirestore.getInstance();
                    db.collection("jobs").document(job.getId()).delete();

                    Map<String, Object> notif = new HashMap<>();
                    notif.put("userId", job.getWorkerId());
                    notif.put("message",
                            "❌ A customer cancelled their request for "
                                    + job.getService());
                    notif.put("read", false);
                    notif.put("timestamp", System.currentTimeMillis());

                    db.collection("notifications").add(notif);

                    Toast.makeText(holder.itemView.getContext(),
                            "Request cancelled", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("No", null)
                .show();
    }

    // ── Rating dialog — FIXED + notification ──────────────────────────────────

    private void showRatingDialog(ViewHolder holder, Job job) {
        String[] options = {"⭐ 1", "⭐⭐ 2", "⭐⭐⭐ 3", "⭐⭐⭐⭐ 4", "⭐⭐⭐⭐⭐ 5"};

        new AlertDialog.Builder(holder.itemView.getContext())
                .setTitle("Rate " + job.getWorkerName())
                .setItems(options, (dialog, which) -> {

                    int newRating = which + 1;
                    FirebaseFirestore db = FirebaseFirestore.getInstance();

                    // Save rating on job
                    db.collection("jobs")
                            .document(job.getId())
                            .update("rating", newRating);

                    // Update running average correctly
                    db.collection("workers")
                            .document(job.getWorkerId())
                            .get()
                            .addOnSuccessListener(doc -> {

                                double totalRatings = 0;
                                long ratingCount = 0;

                                if (doc.exists()) {
                                    Double tr = doc.getDouble("totalRatings");
                                    Long rc = doc.getLong("ratingCount");
                                    if (tr != null) totalRatings = tr;
                                    if (rc != null) ratingCount = rc;
                                }

                                totalRatings += newRating;
                                ratingCount++;

                                double avg = Math.round(
                                        (totalRatings / ratingCount) * 10.0
                                ) / 10.0;

                                Map<String, Object> updates = new HashMap<>();
                                updates.put("totalRatings", totalRatings);
                                updates.put("ratingCount", ratingCount);
                                updates.put("rating", avg);

                                // ✅ UPDATE WORKER + SEND NOTIFICATION
                                db.collection("workers")
                                        .document(job.getWorkerId())
                                        .update(updates)
                                        .addOnSuccessListener(unused -> {

                                            Map<String, Object> notif =
                                                    new HashMap<>();
                                            notif.put("userId",
                                                    job.getWorkerId());
                                            notif.put("message",
                                                    "⭐ You received a new rating from "
                                                            + job.getCustomerName());
                                            notif.put("read", false);
                                            notif.put("timestamp",
                                                    System.currentTimeMillis());

                                            db.collection("notifications")
                                                    .add(notif);
                                        });
                            });

                    holder.btnRate.setVisibility(View.GONE);
                    Toast.makeText(holder.itemView.getContext(),
                            "Thanks for rating!", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public int getItemCount() {
        return jobs.size();
    }

    public void setJobs(List<Job> list) {
        jobs.clear();
        jobs.addAll(list);
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        View statusBar;
        TextView workerName, service, rate, status, tvPhone;
        LinearLayout layoutPhone;
        Button btnRate, btnCancel;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            statusBar = itemView.findViewById(R.id.statusBar);
            workerName = itemView.findViewById(R.id.textWorkerName);
            service = itemView.findViewById(R.id.textService);
            rate = itemView.findViewById(R.id.textRate);
            status = itemView.findViewById(R.id.textStatus);
            tvPhone = itemView.findViewById(R.id.textWorkerPhone);
            layoutPhone = itemView.findViewById(R.id.layoutWorkerPhone);
            btnRate = itemView.findViewById(R.id.btnRate);
            btnCancel = itemView.findViewById(R.id.btnCancel);
        }
    }
}