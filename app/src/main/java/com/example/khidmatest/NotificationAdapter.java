package com.example.khidmatest;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter
        extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    private final List<AppNotification> notifications = new ArrayList<>();

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppNotification notif = notifications.get(position);

        holder.tvMessage.setText(notif.getMessage());

        // Format timestamp
        String time = new SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                .format(new Date(notif.getTimestamp()));
        holder.tvTime.setText(time);

        // Highlight unread notifications
        holder.itemView.setAlpha(notif.isRead() ? 0.6f : 1.0f);
        holder.itemView.setBackgroundColor(
                notif.isRead()
                        ? 0xFFFFFFFF   // white
                        : 0xFFE8F4FD  // light blue tint for unread
        );

        // Mark as read when displayed
        if (!notif.isRead() && notif.getId() != null) {
            FirebaseFirestore.getInstance()
                    .collection("notifications")
                    .document(notif.getId())
                    .update("read", true);
        }
    }

    @Override
    public int getItemCount() { return notifications.size(); }

    public void setNotifications(List<AppNotification> list) {
        notifications.clear();
        notifications.addAll(list);
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage, tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvTime    = itemView.findViewById(R.id.tvNotifTime);
        }
    }
}