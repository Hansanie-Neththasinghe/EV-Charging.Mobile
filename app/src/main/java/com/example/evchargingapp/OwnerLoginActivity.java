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
 * ✅ OwnerLoginActivity.java — FINAL UNIFIED VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • Handles login for *all* user roles (EV_OWNER, STATION_OPERATOR, BACKOFFICE, OPERATOR)
 *     using the unified endpoint: /api/Auth/login
 *   • Detects user role and redirects to the correct dashboard.
 *   • Stores JWT token + user info in SharedPreferences for session persistence.
 *   • Provides navigation to registration screen for new EV owners.
 * ============================================================
 */
public class OwnerLoginActivity extends AppCompatActivity {

    // ============================================================
    // 🔹 CLASS VARIABLES
    // ============================================================
    private DBHelper dbHelper;
    private SharedPreferences prefs;
    private EditText edtEmail, edtPassword;
    private Button btnLogin, btnRegister;

    // ============================================================
    // 🔹 onCreate() — Initialize UI and events
    // ============================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_login);

        dbHelper = new DBHelper(this);
        prefs = getSharedPreferences("EVAppPrefs", Context.MODE_PRIVATE);

        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        // ✅ If already logged in, auto-redirect based on role
        String token = prefs.getString("jwtToken", null);
        String role = prefs.getString("userRole", null);
        if (token != null && !token.isEmpty() && role != null && !role.isEmpty()) {
            redirectByRole(role);
            finish();
            return;
        }

        // 🔹 Handle login button
        btnLogin.setOnClickListener(v -> {
            String email = edtEmail.getText().toString().trim();
            String password = edtPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "⚠ Please enter both email and password.", Toast.LENGTH_SHORT).show();
                return;
            }

            authenticateUser(email, password);
        });

        // 🔹 Go to register screen (only for EV owners)
        btnRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    // ============================================================
    // 🔹 authenticateUser() — Calls unified backend login
    // ============================================================
    private void authenticateUser(String email, String password) {
        // Build request object
        DBHelper.LoginRequest request = new DBHelper.LoginRequest(email, password);

        // Call unified API endpoint
        Call<DBHelper.AuthResponse> call = dbHelper.apiService.loginUser(request);

        call.enqueue(new Callback<DBHelper.AuthResponse>() {
            @Override
            public void onResponse(Call<DBHelper.AuthResponse> call, Response<DBHelper.AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    DBHelper.AuthResponse result = response.body();

                    // ✅ Save full session details
                    dbHelper.saveAuthSession(result);

                    // ✅ Feedback to user
                    Toast.makeText(OwnerLoginActivity.this,
                            "✅ Login successful! Role: " + result.role,
                            Toast.LENGTH_SHORT).show();

                    // ✅ Redirect based on role
                    redirectByRole(result.role);

                    // ✅ End current activity
                    finish();

                } else {
                    // Handle invalid credentials or server issue
                    String msg = (response.code() == 401)
                            ? "❌ Invalid email or password."
                            : "⚠ Login failed. Try again later.";
                    Toast.makeText(OwnerLoginActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<DBHelper.AuthResponse> call, Throwable t) {
                Toast.makeText(OwnerLoginActivity.this,
                        "⚠ Network error: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // ============================================================
    // 🔹 redirectByRole() — Navigate to proper screen
    // ============================================================
    private void redirectByRole(String role) {
        if (role == null) {
            Toast.makeText(this, "⚠ Invalid user role.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent;
        switch (role.toUpperCase()) {
            case "EV_OWNER":
                intent = new Intent(this, DashboardActivity.class);
                startActivity(intent);
                break;

            case "STATION_OPERATOR":
                intent = new Intent(this, OperatorActivity.class);
                startActivity(intent);
                break;

            case "BACKOFFICE":
            case "OPERATOR":
                Toast.makeText(this,
                        "👋 Welcome, Admin/Operator! (Admin panel coming soon)",
                        Toast.LENGTH_LONG).show();
                // Optional: startActivity(new Intent(this, AdminDashboardActivity.class));
                break;

            default:
                Toast.makeText(this, "⚠ Unknown role: " + role, Toast.LENGTH_SHORT).show();
                break;
        }
    }
}
