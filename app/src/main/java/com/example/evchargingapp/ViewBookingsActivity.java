package com.example.evchargingapp;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.Reservation;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ ViewBookingsActivity.java — FINAL VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • Displays all ACTIVE (Pending / Approved) reservations for the logged-in EV Owner.
 *   • Allows:
 *       → Editing existing reservations (via PATCH endpoint)
 *       → Cancelling (mark as cancelled, still retrievable)
 *       → Deleting reservation permanently (via DELETE endpoint)
 *   • Uses correct backend endpoints:
 *       - GET    /api/owners/reservations
 *       - DELETE /api/owners/reservations/{id}
 *   • Supports offline fallback using SQLite cache.
 * ============================================================
 */
public class ViewBookingsActivity extends AppCompatActivity {

    // ============================================================
    // 🔹 CLASS VARIABLES
    // ============================================================
    private DBHelper dbHelper;
    private LinearLayout container;
    private final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    // ============================================================
    // 🔹 onCreate — Initialize Activity
    // ============================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_bookings);

        dbHelper = new DBHelper(this);
        container = findViewById(R.id.containerBookings);

        // ✅ Validate login session (JWT)
        String token = dbHelper.getToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "⚠ Please log in again.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, RoleSelectActivity.class));
            finish();
            return;
        }

        // ✅ Fetch all reservations
        fetchActiveReservations();
    }

    // ============================================================
    // 🔹 Fetch active reservations (Pending / Approved)
    // ============================================================
    private void fetchActiveReservations() {
        String token = "Bearer " + dbHelper.getToken();

        dbHelper.apiService.getAllReservations(token)
                .enqueue(new Callback<List<Reservation>>() {
                    @Override
                    public void onResponse(Call<List<Reservation>> call, Response<List<Reservation>> res) {
                        if (res.isSuccessful() && res.body() != null) {
                            List<Reservation> reservations = res.body();
                            container.removeAllViews();
                            boolean found = false;

                            for (Reservation r : reservations) {
                                if (!"Completed".equalsIgnoreCase(r.getStatus())) {
                                    inflateReservationCard(r);
                                    // ✅ Cache offline
                                    dbHelper.addReservation(
                                            "local",
                                            r.getStationId(),
                                            r.getStationName() != null ? r.getStationName() : "Unknown",
                                            r.getDate(),
                                            r.getTime(),
                                            r.getQrCode(),
                                            r.getStatus());
                                    found = true;
                                }
                            }

                            if (!found) showEmptyMessage();

                        } else {
                            Toast.makeText(ViewBookingsActivity.this,
                                    "⚠ Server error (" + res.code() + ") — showing cached bookings.",
                                    Toast.LENGTH_SHORT).show();
                            loadFromCache();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Reservation>> call, Throwable t) {
                        Toast.makeText(ViewBookingsActivity.this,
                                "⚠ Network error: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        loadFromCache();
                    }
                });
    }

    // ============================================================
    // 🔹 Inflate booking card (with Modify, Cancel, Delete)
    // ============================================================
    private void inflateReservationCard(Reservation r) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_reservation, container, false);

        TextView txtStation = card.findViewById(R.id.txtStation);
        TextView txtDate = card.findViewById(R.id.txtDate);
        TextView txtTime = card.findViewById(R.id.txtTime);
        TextView txtStatus = card.findViewById(R.id.txtStatus);
        Button btnModify = card.findViewById(R.id.btnModify);
        Button btnCancel = card.findViewById(R.id.btnCancel);
        Button btnDelete = card.findViewById(R.id.btnDelete); // ✅ NEW DELETE BUTTON

        txtStation.setText("📍 " + (r.getStationName() != null ? r.getStationName() : "Unknown Station"));
        txtDate.setText("📅 " + r.getDate());
        txtTime.setText("⏰ " + r.getTime());
        txtStatus.setText("🟢 Status: " + r.getStatus());

        boolean canModifyOrCancel = canModifyOrCancel(r);

        if (canModifyOrCancel) {
            // 🔹 Modify (Update)
            btnModify.setOnClickListener(v -> {
                Intent i = new Intent(this, ReservationActivity.class);
                i.putExtra("reservationId", r.getId());
                startActivity(i);
            });

            // 🔹 Cancel (Mark as cancelled but not deleted)
            btnCancel.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Cancel Reservation")
                    .setMessage("Do you want to cancel this reservation?")
                    .setPositiveButton("Yes", (d, w) -> cancelReservation(r))
                    .setNegativeButton("No", null)
                    .show());

            // 🔹 Delete permanently
            btnDelete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Delete Reservation")
                    .setMessage("⚠ Are you sure you want to permanently delete this reservation?")
                    .setPositiveButton("Delete", (d, w) -> deleteReservation(r))
                    .setNegativeButton("Cancel", null)
                    .show());
        } else {
            btnModify.setEnabled(false);
            btnCancel.setEnabled(false);
            btnDelete.setEnabled(false);
        }

        container.addView(card);
    }

    // ============================================================
    // 🔹 Check if modification/cancellation/deletion allowed (>12h before start)
    // ============================================================
    private boolean canModifyOrCancel(Reservation r) {
        try {
            Date bookingDate = dateTimeFormat.parse(r.getDate() + " " + r.getTime());
            Calendar min = Calendar.getInstance();
            min.add(Calendar.HOUR_OF_DAY, 12);
            return bookingDate.after(min.getTime());
        } catch (Exception e) {
            return false;
        }
    }

    // ============================================================
    // 🔹 Cancel Reservation (soft cancel — backend cancel logic)
    // ============================================================
    private void cancelReservation(Reservation r) {
        String token = "Bearer " + dbHelper.getToken();

        dbHelper.apiService.cancelReservation(token, r.getId())
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> res) {
                        if (res.isSuccessful()) {
                            dbHelper.cancelReservationLocal(r.getId());
                            Toast.makeText(ViewBookingsActivity.this,
                                    "✅ Reservation cancelled successfully.",
                                    Toast.LENGTH_SHORT).show();
                            recreate();
                        } else {
                            Toast.makeText(ViewBookingsActivity.this,
                                    "⚠ Cancel failed (code " + res.code() + ")",
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        Toast.makeText(ViewBookingsActivity.this,
                                "⚠ Network issue: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ============================================================
    // 🔹 Delete Reservation (DELETE /api/owners/reservations/{id})
    // ============================================================
    private void deleteReservation(Reservation r) {
        String token = "Bearer " + dbHelper.getToken();

        dbHelper.apiService.deleteReservation(token, r.getId())
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> res) {
                        if (res.isSuccessful()) {
                            dbHelper.cancelReservationLocal(r.getId());
                            Toast.makeText(ViewBookingsActivity.this,
                                    "🗑️ Reservation deleted permanently.",
                                    Toast.LENGTH_SHORT).show();
                            recreate();
                        } else {
                            Toast.makeText(ViewBookingsActivity.this,
                                    "⚠ Delete failed (code " + res.code() + ")",
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        Toast.makeText(ViewBookingsActivity.this,
                                "⚠ Network issue: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ============================================================
    // 🔹 Load from cache (offline fallback)
    // ============================================================
    private void loadFromCache() {
        try (Cursor c = dbHelper.getUpcomingReservations("local")) {
            if (c != null && c.moveToFirst()) {
                do {
                    Reservation r = new Reservation(
                            c.getString(c.getColumnIndexOrThrow("reservation_id")),
                            "local",
                            c.getString(c.getColumnIndexOrThrow("station_id")),
                            c.getString(c.getColumnIndexOrThrow("date")),
                            c.getString(c.getColumnIndexOrThrow("time")),
                            c.getString(c.getColumnIndexOrThrow("status")),
                            c.getString(c.getColumnIndexOrThrow("qr_code"))
                    );
                    r.setStationName(c.getString(c.getColumnIndexOrThrow("station_name")));
                    inflateReservationCard(r);
                } while (c.moveToNext());
            } else {
                showEmptyMessage();
            }
        } catch (Exception e) {
            Toast.makeText(this, "⚠ Cache read error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            showEmptyMessage();
        }
    }

    // ============================================================
    // 🔹 Show empty message when no bookings
    // ============================================================
    private void showEmptyMessage() {
        TextView msg = new TextView(this);
        msg.setText("No active reservations found.");
        msg.setTextSize(16f);
        msg.setPadding(16, 16, 16, 16);
        container.addView(msg);
    }
}
