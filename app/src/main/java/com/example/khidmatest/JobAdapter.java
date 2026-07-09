package com.example.khidmatest;

import android.app.AlertDialog;
import android.graphics.Color;
import android.text.InputFilter;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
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

public class JobAdapter extends RecyclerView.Adapter<JobAdapter.JobViewHolder> {

    private final List<Job> jobs = new ArrayList<>();

    private static final int COLOR_PENDING   = Color.parseColor("#FF6B35");
    private static final int COLOR_ACCEPTED  = Color.parseColor("#4CAF50");
    private static final int COLOR_COMPLETED = Color.parseColor("#2196F3");
    private static final int COLOR_REJECTED  = Color.parseColor("#9E9E9E");

    @NonNull
    @Override
    public JobViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_job, parent, false);
        return new JobViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull JobViewHolder holder, int position) {
        Job job = jobs.get(position);

        holder.customerName.setText("Customer: " + job.getCustomerName());
        holder.service.setText("Service: "       + job.getService());
        holder.rate.setText("Rate: $"            + job.getHourlyRate() + "/hr");
        holder.status.setText("Status: "         + job.getStatus().toUpperCase());

        // Colored left border + status text color
        switch (job.getStatus()) {
            case "pending":
                holder.statusBar.setBackgroundColor(COLOR_PENDING);
                holder.status.setTextColor(COLOR_PENDING);
                break;
            case "accepted":
                holder.statusBar.setBackgroundColor(COLOR_ACCEPTED);
                holder.status.setTextColor(COLOR_ACCEPTED);
                break;
            case "completed":
                holder.statusBar.setBackgroundColor(COLOR_COMPLETED);
                holder.status.setTextColor(COLOR_COMPLETED);
                break;
            default:
                holder.statusBar.setBackgroundColor(COLOR_REJECTED);
                holder.status.setTextColor(COLOR_REJECTED);
                break;
        }

        // Always reset button visibility
        holder.btnAccept.setVisibility(View.GONE);
        holder.btnReject.setVisibility(View.GONE);
        holder.btnComplete.setVisibility(View.GONE);

        switch (job.getStatus()) {
            case "pending":
                holder.btnAccept.setVisibility(View.VISIBLE);
                holder.btnReject.setVisibility(View.VISIBLE);
                break;
            case "accepted":
                holder.btnComplete.setVisibility(View.VISIBLE);
                break;
        }

        holder.btnAccept.setOnClickListener(v -> {
            updateStatus(job.getId(), "accepted", 0);
            sendNotification(job.getCustomerId(),
                    "✅ Your request for \"" + job.getService()
                            + "\" was accepted by " + job.getWorkerName() + "!");
        });

        holder.btnReject.setOnClickListener(v ->{
            new AlertDialog.Builder(v.getContext()).setTitle("Rejecting an offer")
                    .setMessage("are you sure u wanna reject it").setPositiveButton("Yes",(dialog,which) ->{
                        updateStatus(job.getId(),"rejected",0);
                        sendNotification(job.getCustomerId(),
                                "❌ Your request for \"" + job.getService()
                                        + "\" was declined by " + job.getWorkerName() + ".");
                    }).setNegativeButton("Cancel",null).show();
        });

        holder.btnComplete.setOnClickListener(v -> showHoursDialog(holder, job));
    }


    /*holder.btnReject.setOnClickListener(v -> {
            updateStatus(job.getId(), "rejected", 0);
            sendNotification(job.getCustomerId(),
                    "❌ Your request for \"" + job.getService()
                            + "\" was declined by " + job.getWorkerName() + ".");
        });*/

    private void showHoursDialog(JobViewHolder holder, Job job) {
        int dp = (int) (holder.itemView.getContext()
                .getResources().getDisplayMetrics().density * 16);

        // ── Hours field ──

        EditText inputHours = new EditText(holder.itemView.getContext());
        inputHours.setInputType(InputType.TYPE_CLASS_NUMBER);
        inputHours.setHint("e.g. 2");
        inputHours.setPadding(dp, dp / 2, dp, dp / 2);
        inputHours.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(2) });

        // ── Minutes field ─────────────────────────────────────────────────────
        EditText inputMinutes = new EditText(holder.itemView.getContext());
        inputMinutes.setInputType(InputType.TYPE_CLASS_NUMBER);
        inputMinutes.setHint("e.g. 30");
        inputMinutes.setPadding(dp, dp / 2, dp, dp / 2);

        inputMinutes.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(2) });

        // ── Labels ────────────────────────────────────────────────────────────
        TextView labelHours = new TextView(holder.itemView.getContext());
        labelHours.setText("Hours");
        labelHours.setPadding(dp, dp, dp, 0);

        TextView labelMinutes = new TextView(holder.itemView.getContext());
        labelMinutes.setText("Minutes  (0 – 59)");
        labelMinutes.setPadding(dp, dp, dp, 0);


        LinearLayout layout = new LinearLayout(holder.itemView.getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.addView(labelHours);
        layout.addView(inputHours);
        layout.addView(labelMinutes);
        layout.addView(inputMinutes);

        new AlertDialog.Builder(holder.itemView.getContext())
                .setTitle("Mark Job as Completed")
                .setMessage("How long did the job take?")
                .setView(layout)
                .setPositiveButton("Confirm", (dialog, which) -> {

                    String rawHours   = inputHours.getText().toString().trim();
                    String rawMinutes = inputMinutes.getText().toString().trim();

                    // ── Validation ────────────────────────────────────────────

                    // Both fields empty
                    if (rawHours.isEmpty() && rawMinutes.isEmpty()) {
                        Toast.makeText(holder.itemView.getContext(),
                                "Please enter hours and/or minutes",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int hours   = 0;
                    int minutes = 0;

                    // Parse hours if provided
                    if (!rawHours.isEmpty()) {
                        try {
                            hours = Integer.parseInt(rawHours);
                        } catch (NumberFormatException e) {
                            Toast.makeText(holder.itemView.getContext(),
                                    "Invalid hours value",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (hours < 0) {
                            Toast.makeText(holder.itemView.getContext(),
                                    "Hours cannot be negative",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }

                    // Parse minutes if provided
                    if (!rawMinutes.isEmpty()) {
                        try {
                            minutes = Integer.parseInt(rawMinutes);
                        } catch (NumberFormatException e) {
                            Toast.makeText(holder.itemView.getContext(),
                                    "Invalid minutes value",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (minutes < 0 || minutes > 59) {
                            Toast.makeText(holder.itemView.getContext(),
                                    "Minutes must be between 0 and 59",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }

                    // Both zero → no time entered
                    if (hours == 0 && minutes == 0) {
                        Toast.makeText(holder.itemView.getContext(),
                                "Time worked must be greater than 0",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // ── Convert to decimal hours for earnings calculation ──────
                    // e.g. 2h 30m → 2 + (30/60.0) = 2.5
                    double totalHours = hours + (minutes / 60.0);

                    // Round to 4 decimal places to avoid floating point noise
                    totalHours = Math.round(totalHours * 10000.0) / 10000.0;

                    updateStatus(job.getId(), "completed", totalHours);
                    sendNotification(job.getCustomerId(),
                            "🏁 Your job \"" + job.getService()
                                    + "\" was completed by " + job.getWorkerName()
                                    + ". Please rate your experience!");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ── Firestore helpers ─────────────────────────────────────────────────────

    private void updateStatus(String jobId, String newStatus, double hoursWorked) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        if ("completed".equals(newStatus)) {
            updates.put("hoursWorked", hoursWorked);
        }
        FirebaseFirestore.getInstance()
                .collection("jobs").document(jobId).update(updates);
    }

    private void sendNotification(String recipientUserId, String message) {
        Map<String, Object> notif = new HashMap<>();
        notif.put("userId",    recipientUserId);
        notif.put("message",   message);
        notif.put("read",      false);
        notif.put("timestamp", System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection("notifications").add(notif);
    }

    // ── Boilerplate ───────────────────────────────────────────────────────────

    @Override
    public int getItemCount() { return jobs.size(); }

    public void setJobs(List<Job> list) {
        jobs.clear();
        jobs.addAll(list);
        notifyDataSetChanged();
    }

    // ── ViewHolder ────────────────────────────────────────────────────────────

    static class JobViewHolder extends RecyclerView.ViewHolder {
        View statusBar;
        TextView customerName, service, rate, status;
        Button btnAccept, btnReject, btnComplete;

        JobViewHolder(@NonNull View itemView) {
            super(itemView);
            statusBar    = itemView.findViewById(R.id.statusBar);
            customerName = itemView.findViewById(R.id.textCustomerName);
            service      = itemView.findViewById(R.id.textService);
            rate         = itemView.findViewById(R.id.textRate);
            status       = itemView.findViewById(R.id.textStatus);
            btnAccept    = itemView.findViewById(R.id.btnAccept);
            btnReject    = itemView.findViewById(R.id.btnReject);
            btnComplete  = itemView.findViewById(R.id.btnComplete);
        }
    }
}