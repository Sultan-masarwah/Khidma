package com.example.khidmatest;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class DrawerActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    protected DrawerLayout drawerLayout;
    protected NavigationView navigationView;
    protected Toolbar toolbar;
    protected FrameLayout contentFrame;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drawer);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout   = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        contentFrame   = findViewById(R.id.contentFrame);

        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, 0, 0);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        drawerByRole();
        loadNavHeader();
        listenForUnreadNotifications();
    }

    // ── Populate nav header with real name + role ─────────────────────────────

    private void loadNavHeader() {
        View header = navigationView.getHeaderView(0);
        TextView tvName = header.findViewById(R.id.navHeaderName);
        TextView tvRole = header.findViewById(R.id.navHeaderRole);

        if (UserSession.role != null) {
            String roleLabel = UserSession.role.substring(0, 1).toUpperCase()
                    + UserSession.role.substring(1);
            tvRole.setText(roleLabel + " Account");
        }

        // Load real name from Firestore
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        FirebaseFirestore.getInstance()
                .collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("name");
                    if (name != null && !name.isEmpty()) {
                        tvName.setText(name);
                    }
                });
    }



    private void drawerByRole() {
        Menu menu = navigationView.getMenu();

        if ("customer".equals(UserSession.role)) {
            menu.findItem(R.id.nav_my_jobs).setVisible(false);
            menu.findItem(R.id.nav_earnings).setVisible(false);
        }

        if ("worker".equals(UserSession.role)) {
            menu.findItem(R.id.nav_browse_workers).setVisible(false);
            menu.findItem(R.id.nav_my_requests).setVisible(false);
        }
    }

    // ── Live unread notification badge

    private void listenForUnreadNotifications() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        FirebaseFirestore.getInstance()
                .collection("notifications")
                .whereEqualTo("userId", uid)
                .whereEqualTo("read", false)
                .addSnapshotListener((snapshots, error) -> {
                    if (snapshots == null || error != null) return;

                    int unread = snapshots.size();
                    MenuItem notifItem = navigationView.getMenu()
                            .findItem(R.id.nav_notifications);
                    if (notifItem == null) return;

                    notifItem.setTitle(unread > 0
                            ? "Notifications  🔴 " + unread
                            : "Notifications");
                });
    }

    // ── Profile enforcement ───────────────────────────────────────────────────

    @Override
    protected void onResume() {
        super.onResume();
        enforceProfileCompletion();
    }

    protected void enforceProfileCompletion() {
        if (UserSession.role == null) return;

        String uid = FirebaseAuth.getInstance().getUid();
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        if ("customer".equals(UserSession.role)) {
            db.collection("customers").document(uid).get()
                    .addOnSuccessListener(doc -> {
                        if (!doc.exists() && !(this instanceof ProfileActivity)) {
                            startActivity(new Intent(this, ProfileActivity.class));
                            finish();
                        }
                    });

        } else if ("worker".equals(UserSession.role)) {
            db.collection("workers").document(uid).get()
                    .addOnSuccessListener(doc -> {
                        if (!doc.exists() && !(this instanceof WorkerProfileActivity)) {
                            startActivity(new Intent(this, WorkerProfileActivity.class));
                            finish();
                        }
                    });
        }
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.homePage) {
            startActivity(new Intent(this, MainActivity.class));

        } else if (id == R.id.nav_profile) {
            if ("worker".equals(UserSession.role)) {
                startActivity(new Intent(this, WorkerProfileActivity.class));
            } else {
                startActivity(new Intent(this, ProfileActivity.class));
            }

        } else if (id == R.id.nav_browse_workers) {
            startActivity(new Intent(this, WorkersActivity.class));

        } else if (id == R.id.nav_my_requests) {
            startActivity(new Intent(this, MyRequestsActivity.class));

        } else if (id == R.id.nav_my_jobs) {
            startActivity(new Intent(this, MyJobsActivity.class));

        } else if (id == R.id.nav_earnings) {
            startActivity(new Intent(this, WorkerEarningsActivity.class));

        } else if (id == R.id.nav_notifications) {
            startActivity(new Intent(this, NotificationsActivity.class));

        } else if (id == R.id.nav_feedback) {
            startActivity(new Intent(this, FeedbackActivity.class));

        } else if (id == R.id.nav_my_feedback) {
            startActivity(new Intent(this, MyFeedbackActivity.class));

        } else if (id == R.id.nav_logout) {
            FirebaseAuth.getInstance().signOut();
            UserSession.role = null;
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
}