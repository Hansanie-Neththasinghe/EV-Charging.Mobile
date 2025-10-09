package com.example.evchargingapp;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.Reservation;

/**
 * ============================================================
 * ✅ ReservationSummaryActivity.java — FINAL PRODUCTION VERSION (2025.10)
 * ============================================================
 * PURPOSE:
 *   - Displays the reservation confirmation summary.
 *   - Fetches latest QR details (Base64 image or fallback text QR) via backend.
 *   - Supports offline fallback using locally cached QR data.
 *   - Allows viewing QR full-screen in QRCodeActivity.
 * ============================================================
 * ENDPOINT USED:
 *   🔹 GET /api/owners/reservations/{id}
 * ============================================================
 */
public class ReservationSummaryActivity extends AppCompatActivity {

    // ------------------------------------------------------------
    // 🔹 Instance Variables
    // ------------------------------------------------------------
    private DBHelper dbHelper;
    private String reservationId, nic, date, time, status, stationName, qrCode;

    private TextView txtSummary;
    private ImageView imgQrCode;
    private Button btnShowQrFull;

    // ============================================================
    // 🔹 onCreate — Entry Point
    // ============================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reservation_summary);

        dbHelper = new DBHelper(this);

        // 🔸 Bind UI Components
        txtSummary = findViewById(R.id.txtSummary);
        imgQrCode = findViewById(R.id.imgQrCode);
        btnShowQrFull = findViewById(R.id.btnShowQrFull);

        // 🔸 Retrieve passed Intent extras
        reservationId = getIntent().getStringExtra("reservationId");
        nic = getIntent().getStringExtra("nic");
        stationName = getIntent().getStringExtra("stationName");
        date = getIntent().getStringExtra("date");
        time = getIntent().getStringExtra("time");
        status = getIntent().getStringExtra("status");
        qrCode = getIntent().getStringExtra("qrCode");

        // 🔸 Fallback: Try fetching station name from local cache if missing
        if (stationName == null || stationName.isEmpty()) {
            stationName = resolveStationNameFromCache(nic, date, time);
        }

        // 🔸 Display basic details first
        displayReservationSummary();

        // 🔸 Fetch QR & updated info from backend if possible
        if (reservationId != null && !reservationId.isEmpty()) {
            fetchReservationFromBackend(reservationId);
        } else if (qrCode != null && !qrCode.isEmpty()) {
            displayQrImage(qrCode);
        } else {
            Toast.makeText(this, "⚠ No QR data available.", Toast.LENGTH_SHORT).show();
        }

        // 🔸 Button — Open QR in fullscreen viewer
        btnShowQrFull.setOnClickListener(v -> openQrFullView());
    }

    // ============================================================
    // 🔹 Fetch Reservation Details (GET /api/owners/reservations/{id})
    // ============================================================
    private void fetchReservationFromBackend(String reservationId) {
        String token = "Bearer " + dbHelper.getToken();

        dbHelper.apiService.getReservationById(token, reservationId)
                .enqueue(new retrofit2.Callback<Reservation>() {
                    @Override
                    public void onResponse(retrofit2.Call<Reservation> call, retrofit2.Response<Reservation> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Reservation reservation = response.body();

                            // ✅ Update local fields from API response
                            status = reservation.getStatus();
                            qrCode = extractQrCodeFromReservation(reservation);
                            date = reservation.getDate();
                            time = reservation.getTime();

                            displayReservationSummary();
                            displayQrImage(qrCode);

                            txtSummary.append("\n\n✅ Synced with backend successfully.");
                        } else {
                            Toast.makeText(ReservationSummaryActivity.this,
                                    "⚠ Failed to fetch reservation (HTTP " + response.code() + ")",
                                    Toast.LENGTH_LONG).show();
                            if (qrCode != null) displayQrImage(qrCode);
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<Reservation> call, Throwable t) {
                        Toast.makeText(ReservationSummaryActivity.this,
                                "⚠ Network error: " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                        if (qrCode != null) displayQrImage(qrCode);
                    }
                });
    }

    // ============================================================
    // 🔹 Extract QR from Reservation Object
    // ============================================================
    private String extractQrCodeFromReservation(Reservation reservation) {
        try {
            // ✅ Priority 1: New nested reservationQrDto (Base64 QR)
            if (reservation.getReservationQrDto() != null &&
                    reservation.getReservationQrDto().getImageBase64() != null &&
                    !reservation.getReservationQrDto().getImageBase64().isEmpty()) {
                return reservation.getReservationQrDto().getImageBase64();
            }

            // ✅ Priority 2: Old flat qrCode (legacy compatibility)
            if (reservation.getQrCode() != null && !reservation.getQrCode().isEmpty()) {
                return reservation.getQrCode();
            }

            // ✅ Nothing available
            return null;

        } catch (Exception e) {
            Toast.makeText(this, "⚠ Error reading QR data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    // ============================================================
    // 🔹 Decode or Generate QR Bitmap
    // ============================================================
    private void displayQrImage(String base64OrText) {
        if (base64OrText == null || base64OrText.isEmpty()) {
            Toast.makeText(this, "⚠ No QR code to display.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Bitmap qrBitmap;
            if (QRCodeUtils.isBase64Qr(base64OrText)) {
                qrBitmap = QRCodeUtils.decodeToBitmap(base64OrText);
            } else {
                qrBitmap = QRCodeUtils.generateQrBitmap(base64OrText);
            }
            imgQrCode.setImageBitmap(qrBitmap);
        } catch (Exception e) {
            Toast.makeText(this, "⚠ Error displaying QR: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ============================================================
    // 🔹 Display Reservation Summary
    // ============================================================
    private void displayReservationSummary() {
        String summaryText = String.format(
                "🔋 Reservation Summary\n\n" +
                        "🪪 NIC: %s\n" +
                        "📍 Station: %s\n" +
                        "📅 Date: %s\n" +
                        "⏰ Time: %s\n" +
                        "⚙ Status: %s",
                nic != null ? nic : "N/A",
                stationName != null ? stationName : "Unknown",
                date != null ? date : "N/A",
                time != null ? time : "N/A",
                status != null ? status : "Pending");

        txtSummary.setText(summaryText);
    }

    // ============================================================
    // 🔹 Open QR Fullscreen
    // ============================================================
    private void openQrFullView() {
        Intent intent = new Intent(this, QRCodeActivity.class);
        intent.putExtra("qrCode", qrCode);
        intent.putExtra("nic", nic);
        intent.putExtra("stationName", stationName);
        intent.putExtra("date", date);
        intent.putExtra("time", time);
        intent.putExtra("status", status);
        startActivity(intent);
    }

    // ============================================================
    // 🔹 Offline Fallback — Station Name from SQLite Cache
    // ============================================================
    private String resolveStationNameFromCache(String nic, String date, String time) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT station_name FROM reservations WHERE nic=? AND date=? AND time=?",
                new String[]{nic, date, time});

        String result = "Unknown Station";
        if (cursor != null && cursor.moveToFirst()) {
            result = cursor.getString(0);
            cursor.close();
        }
        return result;
    }
}
