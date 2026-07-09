package com.example.khidmatest;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WorkerAdapter extends RecyclerView.Adapter<WorkerAdapter.WorkerViewHolder> {

    private final List<Worker> workerList     = new ArrayList<>();
    private final List<Worker> workerListFull = new ArrayList<>();
    private final OnRequestServiceClickListener listener;

    private String filterGovernorate = "";
    private String filterService     = "";
    private double filterMinRating   = 0;
    private double filterMaxRate     = 0;

    public interface OnRequestServiceClickListener {
        void onRequestServiceClick(Worker worker);
    }

    public WorkerAdapter(OnRequestServiceClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public WorkerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_worker, parent, false);
        return new WorkerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WorkerViewHolder holder, int position) {
        Worker worker = workerList.get(position);

        holder.textName.setText(worker.getName());
        holder.textService.setText(worker.getService());
        holder.textHourlyRate.setText(
                String.format(Locale.US, "$%.2f/hr", worker.getHourlyRate())
        );

        // Description
        if (holder.textDescription != null) {
            String desc = worker.getDescription();
            if (desc != null && !desc.isEmpty()) {
                holder.textDescription.setText(desc);
                holder.textDescription.setVisibility(View.VISIBLE);
            } else {
                holder.textDescription.setVisibility(View.GONE);
            }
        }

        // Governorate
        if (holder.textGovernorate != null) {
            String gov = worker.getGovernorate();
            if (gov != null && !gov.isEmpty()) {
                holder.textGovernorate.setText("📍 " + gov);
                holder.textGovernorate.setVisibility(View.VISIBLE);
            } else {
                holder.textGovernorate.setVisibility(View.GONE);
            }
        }

        // Rating
        if (worker.getRating() > 0) {
            holder.textRating.setText(
                    String.format(Locale.US, "⭐ %.1f", worker.getRating())
            );
        } else {
            holder.textRating.setText("Not rated yet");
        }

        holder.btnRequestService.setOnClickListener(v -> {
            if (listener != null) listener.onRequestServiceClick(worker);
        });
    }

    @Override
    public int getItemCount() { return workerList.size(); }

    public void search(String query) { applyAll(query); }

    public void applyFilters(String governorate, String service,
                             double minRating, double maxRate) {
        this.filterGovernorate = governorate == null ? "" : governorate;
        this.filterService     = service     == null ? "" : service;
        this.filterMinRating   = minRating;
        this.filterMaxRate     = maxRate;
        applyAll(null);
    }

    public void resetFilters() {
        filterGovernorate = "";
        filterService     = "";
        filterMinRating   = 0;
        filterMaxRate     = 0;
        applyAll(null);
    }

    private String lastQuery = "";

    private void applyAll(String query) {
        if (query != null) lastQuery = query.trim().toLowerCase(Locale.getDefault());
        workerList.clear();
        for (Worker w : workerListFull) {
            if (!lastQuery.isEmpty()) {
                if (!w.getName().toLowerCase().contains(lastQuery) &&
                        !w.getService().toLowerCase().contains(lastQuery)) continue;
            }
            if (!filterGovernorate.isEmpty() &&
                    !w.getGovernorate().equalsIgnoreCase(filterGovernorate)) continue;
            if (!filterService.isEmpty() &&
                    !w.getService().toLowerCase().contains(filterService.toLowerCase())) continue;
            if (filterMinRating > 0 && w.getRating() < filterMinRating) continue;
            if (filterMaxRate > 0 && w.getHourlyRate() > filterMaxRate) continue;
            workerList.add(w);
        }
        notifyDataSetChanged();
    }

    public int activeFilterCount() {
        int count = 0;
        if (!filterGovernorate.isEmpty()) count++;
        if (!filterService.isEmpty())     count++;
        if (filterMinRating > 0)          count++;
        if (filterMaxRate > 0)            count++;
        return count;
    }

    public String getFilterGovernorate() { return filterGovernorate; }
    public String getFilterService()     { return filterService; }
    public double getFilterMinRating()   { return filterMinRating; }
    public double getFilterMaxRate()     { return filterMaxRate; }

    public void updateWorkerList(List<Worker> newList) {
        workerList.clear();
        workerListFull.clear();
        workerList.addAll(newList);
        workerListFull.addAll(newList);
        notifyDataSetChanged();
    }

    static class WorkerViewHolder extends RecyclerView.ViewHolder {
        TextView textName, textService, textRating, textHourlyRate, textGovernorate, textDescription;
        Button btnRequestService;

        public WorkerViewHolder(@NonNull View itemView) {
            super(itemView);
            textName          = itemView.findViewById(R.id.textName);
            textService       = itemView.findViewById(R.id.textService);
            textRating        = itemView.findViewById(R.id.textRating);
            textHourlyRate    = itemView.findViewById(R.id.textHourlyRate);
            textGovernorate   = itemView.findViewById(R.id.textGovernorate);
            textDescription   = itemView.findViewById(R.id.textDescription);
            btnRequestService = itemView.findViewById(R.id.btnRequestService);
        }
    }
}