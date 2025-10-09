package com.example.evchargingapp;

import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.Reservation;

import java.io.OutputStream;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ QRCodeActivity.java — FINAL FIXED VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • For owners — Displays QR code for reservations.
 *   • For operators — Verifies reservation using QR scan.
 *   • Includes “Save QR to Gallery” feature.
 * ============================================================
 */
public class QRCodeActivity extends AppCompatActivity {

    private DBHelper dbHelper;
    private ImageView imgQRCode;
    private TextView txtDetails, txtTitle;
    private Button btnSave;

    private String nic, date, time, status, stationName, qrCode, reservationId;
    private boolean isOperatorMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_code);

        dbHelper = new DBHelper(this);

        // 🔹 Bind UI Elements
        imgQRCode = findViewById(R.id.imgQRCode);
        txtDetails = findViewById(R.id.txtDetails);
        txtTitle = findViewById(R.id.txtTitle);
        btnSave = findViewById(R.id.btnSave);

        // 🔹 Retrieve data from Intent
        nic = getIntent().getStringExtra("nic");
        date = getIntent().getStringExtra("date");
        time = getIntent().getStringExtra("time");
        status = getIntent().getStringExtra("status");
        stationName = getIntent().getStringExtra("stationName");
        qrCode = getIntent().getStringExtra("qrCode");
        reservationId = getIntent().getStringExtra("reservationId");
        isOperatorMode = getIntent().getBooleanExtra("isOperatorMode", false);

        txtDetails.setText("Reservation Details:\n" +
                "NIC: " + nic + "\nStation: " + stationName + "\nDate: " + date +
                "\nTime: " + time + "\nStatus: " + status);

        if (isOperatorMode) {
            txtTitle.setText("Operator Mode: Verify Reservation");
            verifyQrWithBackend(qrCode);
        } else {
            txtTitle.setText("Your Reservation QR Code");
            loadOwnerQrCode();
        }

        btnSave.setOnClickListener(v -> saveQrToGallery());
    }

    // ============================================================
    // 🔹 LOAD QR FOR OWNER
    // ============================================================
    private void loadOwnerQrCode() {
        if (qrCode == null || qrCode.isEmpty()) fetchQrFromBackend();
        else displayQrImage(qrCode);
    }

    private void fetchQrFromBackend() {
        String token = "Bearer " + dbHelper.getToken();
        Call<Reservation> call = dbHelper.apiService.getReservationQr(token, reservationId);

        call.enqueue(new Callback<Reservation>() {
            @Override
            public void onResponse(Call<Reservation> call, Response<Reservation> response) {
                if (response.isSuccessful() && response.body() != null) {
                    qrCode = response.body().getQrCode();
                    displayQrImage(qrCode);
                } else {
                    Toast.makeText(QRCodeActivity.this, "⚠ Could not fetch QR (" + response.code() + ")", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Reservation> call, Throwable t) {
                Toast.makeText(QRCodeActivity.this, "⚠ Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void displayQrImage(String qrData) {
        Bitmap qrBitmap = QRCodeUtils.generateQrBitmap(qrData);
        if (qrBitmap != null) imgQRCode.setImageBitmap(qrBitmap);
        else Toast.makeText(this, "❌ Failed to render QR.", Toast.LENGTH_SHORT).show();
    }

    // ============================================================
    // 🔹 VERIFY QR FOR OPERATOR
    // ============================================================
    private void verifyQrWithBackend(String qrValue) {
        if (qrValue == null || qrValue.isEmpty()) {
            Toast.makeText(this, "⚠ Invalid QR data.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String token = "Bearer " + dbHelper.getToken();
        DBHelper.QrVerifyDto dto = new DBHelper.QrVerifyDto(qrValue);

        dbHelper.apiService.verifyOperatorQr(token, dto).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    txtTitle.setText("✅ Booking Verified");
                    txtDetails.append("\n\nStatus: Completed");

                    // ✅ Update local cache using constants
                    dbHelper.getWritableDatabase().execSQL(
                            "UPDATE " + DBHelper.TABLE_RESERVATIONS +
                                    " SET " + DBHelper.RESERVATION_STATUS + "='Completed' " +
                                    "WHERE " + DBHelper.RESERVATION_QR + "=?",
                            new Object[]{qrValue});

                    Toast.makeText(QRCodeActivity.this, "✅ Reservation verified successfully.", Toast.LENGTH_LONG).show();
                } else {
                    txtTitle.setText("❌ Verification Failed");
                    Toast.makeText(QRCodeActivity.this, "⚠ Server rejected QR (" + response.code() + ")", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                txtTitle.setText("⚠ Network Error");
                Toast.makeText(QRCodeActivity.this, "⚠ " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ============================================================
    // 🔹 SAVE QR TO GALLERY
    // ============================================================
    private void saveQrToGallery() {
        imgQRCode.setDrawingCacheEnabled(true);
        Bitmap bitmap = imgQRCode.getDrawingCache();
        if (bitmap == null) {
            Toast.makeText(this, "⚠ No QR image to save.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 101);
            return;
        }

        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "EV_QR_" + System.currentTimeMillis() + ".png");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EV_QRCodes");

            OutputStream out = getContentResolver()
                    .openOutputStream(getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values));
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();

            Toast.makeText(this, "✅ QR saved to Gallery.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "❌ Failed to save QR: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
