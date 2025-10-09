package com.example.evchargingapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.journeyapps.barcodescanner.CaptureActivity;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ OperatorActivity.java — FINAL UNIFIED VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • Secure dashboard for Station Operators.
 *   • Allows QR scanning & verification via unified token-based API.
 *   • Ensures only users with role == "STATION_OPERATOR" can access.
 *   • Uses ZXing for QR scanning and verifies reservations online.
 *   • On success, marks reservation "Completed" in local SQLite.
 *   • Supports logout with full session clear + redirect.
 * ============================================================
 */
public class OperatorActivity extends AppCompatActivity {

    // ============================================================
    // 🔹 VARIABLES
    // ============================================================
    private DBHelper dbHelper;
    private SharedPreferences prefs;
    private TextView txtResult;
    private Button btnScanQR, btnLogout;

    // ============================================================
    // 🔹 onCreate() — Validate session & initialize UI
    // ============================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_operator);

        dbHelper = new DBHelper(this);
        prefs = getSharedPreferences("EVAppPrefs", Context.MODE_PRIVATE);

        txtResult = findViewById(R.id.txtResult);
        btnScanQR = findViewById(R.id.btnScanQR);
        btnLogout = findViewById(R.id.btnLogout);

        // ✅ Step 1: Validate active operator session
        String token = prefs.getString("jwtToken", null);
        String role = prefs.getString("userRole", null);
        String email = prefs.getString("userEmail", "Unknown");

        if (token == null || token.isEmpty() || role == null || role.isEmpty()) {
            Toast.makeText(this, "⚠ Session expired. Please log in again.", Toast.LENGTH_LONG).show();
            logoutAndRedirect();
            return;
        }

        if (!"STATION_OPERATOR".equalsIgnoreCase(role)) {
            Toast.makeText(this, "❌ Access denied. Only Station Operators can view this page.", Toast.LENGTH_LONG).show();
            logoutAndRedirect();
            return;
        }

        Toast.makeText(this, "👋 Welcome Operator: " + email, Toast.LENGTH_SHORT).show();

        // ✅ Step 2: QR Scanner setup
        btnScanQR.setOnClickListener(v -> startQrScanner());

        // ✅ Step 3: Logout button setup
        btnLogout.setOnClickListener(v -> {
            prefs.edit().clear().apply();
            Toast.makeText(this, "✅ Logged out successfully.", Toast.LENGTH_SHORT).show();
            Intent i = new Intent(this, RoleSelectActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
    }

    // ============================================================
    // 🔹 Helper: Logout & redirect
    // ============================================================
    private void logoutAndRedirect() {
        prefs.edit().clear().apply();
        Intent intent = new Intent(this, RoleSelectActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // ============================================================
    // 🔹 Start QR scanner (ZXing)
    // ============================================================
    private void startQrScanner() {
        IntentIntegrator integrator = new IntentIntegrator(OperatorActivity.this);
        integrator.setPrompt("📷 Scan Reservation QR Code");
        integrator.setBeepEnabled(true);
        integrator.setOrientationLocked(true);
        integrator.setCaptureActivity(CaptureActivity.class); // ✅ Uses ZXing’s Capture Activity
        integrator.initiateScan();
    }

    // ============================================================
    // 🔹 Handle QR Scan result
    // ============================================================
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);

        if (result != null && result.getContents() != null) {
            String qrText = result.getContents().trim();
            txtResult.setText("🔍 Scanned QR:\n" + qrText);

            if (qrText.isEmpty()) {
                Toast.makeText(this, "⚠ Empty QR code detected.", Toast.LENGTH_SHORT).show();
                return;
            }

            verifyReservation(qrText);
        } else {
            Toast.makeText(this, "⚠ Scan cancelled or invalid QR code.", Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // 🔹 Verify reservation using backend API
    // ============================================================
    private void verifyReservation(String qrToken) {
        String tokenHeader = "Bearer " + dbHelper.getToken();
        DBHelper.QrVerifyDto dto = new DBHelper.QrVerifyDto(qrToken);

        txtResult.append("\n\n⏳ Verifying reservation...");

        Call<Void> call = dbHelper.apiService.verifyOperatorQr(tokenHeader, dto);
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                // ✅ Success (200)
                if (response.isSuccessful()) {
                    txtResult.append("\n\n✅ Booking verified successfully!");
                    Toast.makeText(OperatorActivity.this,
                            "✅ Booking verified successfully.", Toast.LENGTH_LONG).show();

                    // ✅ Mark reservation completed locally
                    dbHelper.markReservationCompleted(qrToken);
                    return;
                }

                // ❌ Specific errors
                switch (response.code()) {
                    case 400:
                        txtResult.append("\n\n❌ Invalid or already verified QR Code.");
                        Toast.makeText(OperatorActivity.this,
                                "❌ Invalid or already used QR code.", Toast.LENGTH_LONG).show();
                        break;
                    case 404:
                        txtResult.append("\n\n❌ Reservation not found on server.");
                        Toast.makeText(OperatorActivity.this,
                                "❌ Reservation not found on server.", Toast.LENGTH_LONG).show();
                        break;
                    default:
                        txtResult.append("\n\n⚠ Server error (" + response.code() + ")");
                        Toast.makeText(OperatorActivity.this,
                                "⚠ Server responded with code " + response.code(),
                                Toast.LENGTH_LONG).show();
                        break;
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                txtResult.append("\n\n⚠ Network error: " + t.getMessage());
                Toast.makeText(OperatorActivity.this,
                        "⚠ Unable to connect. Check your internet connection.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
