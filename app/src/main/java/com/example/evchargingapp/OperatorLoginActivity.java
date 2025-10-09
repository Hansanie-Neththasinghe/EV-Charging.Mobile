package com.example.evchargingapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ OperatorLoginActivity.java — FINAL UNIFIED VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • Handles login for Station Operators using the unified endpoint:
 *       → POST /api/Auth/login
 *   • Verifies user role == "STATION_OPERATOR" before granting access.
 *   • Stores JWT token, role, and email in SharedPreferences.
 *   • Redirects valid users to OperatorActivity (dashboard).
 *   • Shares same unified backend login structure with OwnerLoginActivity.
 * ============================================================
 */
public class OperatorLoginActivity extends AppCompatActivity {

    // ============================================================
    // 🔹 VARIABLES
    // ============================================================
    private DBHelper dbHelper;
    private SharedPreferences prefs;
    private EditText edtEmail, edtPassword;
    private Button btnLogin;

    // ============================================================
    // 🔹 onCreate() — Initialize UI and events
    // ============================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_operator_login);

        // ✅ Initialize DBHelper and SharedPreferences
        dbHelper = new DBHelper(this);
        prefs = getSharedPreferences("EVAppPrefs", Context.MODE_PRIVATE);

        // ✅ Bind UI elements
        edtEmail = findViewById(R.id.edtUsername);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);

        // ✅ Auto-redirect if already logged in as Station Operator
        String token = prefs.getString("jwtToken", null);
        String role = prefs.getString("userRole", null);
        if (token != null && !token.isEmpty() &&
                "STATION_OPERATOR".equalsIgnoreCase(role)) {
            startActivity(new Intent(this, OperatorActivity.class));
            finish();
            return;
        }

        // ✅ Handle login button
        btnLogin.setOnClickListener(v -> {
            String email = edtEmail.getText().toString().trim();
            String password = edtPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this,
                        "⚠ Please enter both email and password.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            authenticateOperator(email, password);
        });
    }

    // ============================================================
    // 🔹 authenticateOperator() — Unified login call
    // ============================================================
    private void authenticateOperator(String email, String password) {
        // Build unified login request body
        DBHelper.LoginRequest request = new DBHelper.LoginRequest(email, password);

        // Use shared Retrofit API service
        Call<DBHelper.AuthResponse> call = dbHelper.apiService.loginUser(request);

        call.enqueue(new Callback<DBHelper.AuthResponse>() {
            @Override
            public void onResponse(Call<DBHelper.AuthResponse> call, Response<DBHelper.AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    DBHelper.AuthResponse result = response.body();

                    // ---------- Verify role ----------
                    if (!"STATION_OPERATOR".equalsIgnoreCase(result.role)) {
                        Toast.makeText(OperatorLoginActivity.this,
                                "❌ Access denied. Only Station Operators can log in here.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // ---------- Save authenticated session ----------
                    dbHelper.saveAuthSession(result);

                    Toast.makeText(OperatorLoginActivity.this,
                            "✅ Login successful! Welcome Operator " + result.email,
                            Toast.LENGTH_SHORT).show();

                    // ---------- Redirect to operator dashboard ----------
                    startActivity(new Intent(OperatorLoginActivity.this, OperatorActivity.class));
                    finish();

                } else {
                    // Handle authentication errors
                    String msg = (response.code() == 401)
                            ? "❌ Invalid email or password."
                            : "⚠ Login failed. Please try again later.";
                    Toast.makeText(OperatorLoginActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<DBHelper.AuthResponse> call, Throwable t) {
                Toast.makeText(OperatorLoginActivity.this,
                        "⚠ Network error: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
