package com.example.khidmatest;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WorkerEarningsAdapter
        extends RecyclerView.Adapter<WorkerEarningsAdapter.ViewHolder> {

    private final List<Job> jobs = new ArrayList<>();

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_earning, parent, false); // ✅ clean layout
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Job job = jobs.get(position);

        double hours = job.getHoursWorked();
        double total = job.getHourlyRate() * hours;

        holder.customerName.setText("Customer: " + job.getCustomerName());
        holder.service.setText("Service: "       + job.getService());
        holder.hoursWorked.setText(String.format(Locale.US,
                "Hours worked: %.1f hr%s", hours, hours == 1.0 ? "" : "s"));
        holder.earned.setText(String.format(Locale.US,
                "Earned: $%.2f", total));
    }

    @Override
    public int getItemCount() { return jobs.size(); }

    public void setJobs(List<Job> list) {
        jobs.clear();
        jobs.addAll(list);
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView customerName, service, hoursWorked, earned;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            customerName = itemView.findViewById(R.id.textCustomerName);
            service      = itemView.findViewById(R.id.textService);
            hoursWorked  = itemView.findViewById(R.id.textHoursWorked);
            earned       = itemView.findViewById(R.id.textEarned);
        }
    }
}