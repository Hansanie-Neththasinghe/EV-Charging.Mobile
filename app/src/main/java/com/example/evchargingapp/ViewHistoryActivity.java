package com.example.evchargingapp;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.Reservation;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ ViewHistoryActivity.java — FINAL FIXED VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • Fetches COMPLETED reservations using JWT-based authentication.
 *   • Uses correct endpoint → GET /api/owners/reservations
 *   • Filters only completed records (status = "Completed").
 *   • Supports offline cache fallback (SQLite).
 * ============================================================
 */
public class ViewHistoryActivity extends AppCompatActivity {

    private DBHelper dbHelper;
    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_history);

        dbHelper = new DBHelper(this);
        container = findViewById(R.id.containerHistory);

        // ✅ Validate login session before proceeding
        String token = dbHelper.getToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "⚠ Please log in again.", Toast.LENGTH_LONG).show();
            showEmptyMessage();
            return;
        }

        fetchCompletedReservations();
    }

    // ============================================================
    // 🔹 Fetch all reservations, filter only COMPLETED ones
    // ============================================================
    private void fetchCompletedReservations() {
        String token = "Bearer " + dbHelper.getToken();

        Call<List<Reservation>> call = dbHelper.apiService.getAllReservations(token);
        call.enqueue(new Callback<List<Reservation>>() {
            @Override
            public void onResponse(Call<List<Reservation>> call, Response<List<Reservation>> res) {
                if (res.isSuccessful() && res.body() != null) {
                    List<Reservation> allReservations = res.body();
                    boolean found = false;

                    for (Reservation r : allReservations) {
                        if ("Completed".equalsIgnoreCase(r.getStatus())) {
                            addHistoryCard(r);
                            dbHelper.addReservation(
                                    "local",
                                    r.getStationId(),
                                    r.getStationName() != null ? r.getStationName() : "Unknown",
                                    r.getDate(),
                                    r.getTime(),
                                    r.getQrCode(),
                                    r.getStatus()
                            );
                            found = true;
                        }
                    }

                    if (!found) {
                        showEmptyMessage();
                    }
                } else {
                    Toast.makeText(ViewHistoryActivity.this,
                            "⚠ Server error (" + res.code() + ") — showing offline cache.",
                            Toast.LENGTH_SHORT).show();
                    loadFromCache();
                }
            }

            @Override
            public void onFailure(Call<List<Reservation>> call, Throwable t) {
                Toast.makeText(ViewHistoryActivity.this,
                        "⚠ Network error: " + t.getMessage(),
                        Toast.LENGTH_SHORT).show();
                loadFromCache();
            }
        });
    }

    // ============================================================
    // 🔹 Add one completed reservation card
    // ============================================================
    private void addHistoryCard(Reservation r) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(32, 32, 32, 32);
        card.setBackgroundResource(R.drawable.rounded_input);
        card.setElevation(8f);

        TextView tv = new TextView(this);
        tv.setText("📍 Station: " + r.getStationName() +
                "\n📅 Date: " + r.getDate() +
                "\n⏰ Time: " + r.getTime() +
                "\n✅ Status: " + r.getStatus() +
                "\n🔗 QR Code: " + (r.getQrCode() != null ? r.getQrCode() : "N/A"));
        tv.setTextSize(16f);

        card.addView(tv);
        container.addView(card);
    }

    // ============================================================
    // 🔹 Offline Fallback — Load completed reservations from SQLite
    // ============================================================
    private void loadFromCache() {
        Cursor c = dbHelper.getCompletedReservations("local");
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
                addHistoryCard(r);
            } while (c.moveToNext());
            c.close();
        } else {
            showEmptyMessage();
        }
    }

    // ============================================================
    // 🔹 Fallback Message (No Data)
    // ============================================================
    private void showEmptyMessage() {
        TextView msg = new TextView(this);
        msg.setText("No completed reservations found.");
        msg.setTextSize(16f);
        msg.setPadding(16, 16, 16, 16);
        container.addView(msg);
    }
}
