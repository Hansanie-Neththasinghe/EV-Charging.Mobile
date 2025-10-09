package com.example.evchargingapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * ============================================================
 * ✅ RoleSelectActivity.java — FINAL UNIFIED VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • Acts as the entry screen of the EV Charging app.
 *   • Allows user to choose between:
 *       1️⃣ EV Owner  → Login / Register
 *       2️⃣ Station Operator → Login only
 *   • Detects if a valid session already exists and auto-redirects
 *     the user to the correct dashboard (Owner or Operator).
 * ============================================================
 */
public class RoleSelectActivity extends AppCompatActivity {

    // ============================================================
    // 🔹 CLASS VARIABLES
    // ============================================================
    private SharedPreferences prefs;
    private Button btnOwner, btnOperator;
    private ImageView logo;

    // ============================================================
    // 🔹 onCreate() — Initialize UI and handle redirection
    // ============================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_select);

        // ---------- Bind UI ----------
        btnOwner = findViewById(R.id.btnOwner);
        btnOperator = findViewById(R.id.btnOperator);
        logo = findViewById(R.id.appLogo);

        // ---------- Load shared session ----------
        prefs = getSharedPreferences("EVAppPrefs", Context.MODE_PRIVATE);
        String token = prefs.getString("jwtToken", null);
        String role = prefs.getString("userRole", null);

        // ============================================================
        // 🔹 AUTO-LOGIN HANDLER
        // ============================================================
        if (token != null && !token.isEmpty() && role != null && !role.isEmpty()) {
            // ✅ User is already authenticated → redirect by stored role
            switch (role.toUpperCase()) {
                case "EV_OWNER":
                    startActivity(new Intent(this, DashboardActivity.class));
                    finish();
                    return;

                case "STATION_OPERATOR":
                    startActivity(new Intent(this, OperatorActivity.class));
                    finish();
                    return;

                case "BACKOFFICE":
                case "OPERATOR":
                    Toast.makeText(this,
                            "👋 Admin/Operator access — dashboard coming soon.",
                            Toast.LENGTH_LONG).show();
                    // Optional: startActivity(new Intent(this, AdminDashboardActivity.class));
                    finish();
                    return;
            }
        }

        // ============================================================
        // 🔹 ROLE SELECTION BUTTONS
        // ============================================================

        // 1️⃣ EV Owner → Go to OwnerLoginActivity
        btnOwner.setOnClickListener(v -> {
            Toast.makeText(this,
                    "Opening EV Owner Login...",
                    Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(this, OwnerLoginActivity.class);
            // Send role context if needed
            intent.putExtra("selectedRole", "EV_OWNER");
            startActivity(intent);
        });

        // 2️⃣ Station Operator → Go to OperatorLoginActivity
        btnOperator.setOnClickListener(v -> {
            Toast.makeText(this,
                    "Opening Station Operator Login...",
                    Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(this, OperatorLoginActivity.class);
            intent.putExtra("selectedRole", "STATION_OPERATOR");
            startActivity(intent);
        });
    }
}
