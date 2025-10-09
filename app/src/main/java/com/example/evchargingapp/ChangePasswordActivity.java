package com.example.evchargingapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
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
 * ✅ ChangePasswordActivity.java — FINAL SECURE VERSION (2025.4)
 * ============================================================
 * PURPOSE:
 *   • Allows logged-in EV Owners to securely update their password.
 *   • Uses endpoint PATCH /api/owners/me/password
 *   • Validates new password strength and match.
 *   • On success, redirects user back to ProfileActivity.
 * ============================================================
 */
public class ChangePasswordActivity extends AppCompatActivity {

    private EditText edtNewPassword, edtConfirmPassword;
    private Button btnSubmit, btnCancel;
    private DBHelper dbHelper;
    private String token;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        dbHelper = new DBHelper(this);
        token = "Bearer " + dbHelper.getToken();

        // ---------- Bind UI ----------
        edtNewPassword = findViewById(R.id.edtNewPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnSubmit = findViewById(R.id.btnSubmitPassword);
        btnCancel = findViewById(R.id.btnCancelPassword);

        // ---------- Button Actions ----------
        btnSubmit.setOnClickListener(v -> attemptPasswordChange());
        btnCancel.setOnClickListener(v -> finish());
    }

    // ============================================================
    // 🔹 Attempt to change password
    // ============================================================
    private void attemptPasswordChange() {
        String newPassword = edtNewPassword.getText().toString().trim();
        String confirmPassword = edtConfirmPassword.getText().toString().trim();

        // ---------- Validation ----------
        if (TextUtils.isEmpty(newPassword) || TextUtils.isEmpty(confirmPassword)) {
            Toast.makeText(this, "⚠ Please fill in both fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            Toast.makeText(this, "⚠ Passwords do not match.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isPasswordStrong(newPassword)) {
            Toast.makeText(this,
                    "⚠ Password must include uppercase, lowercase, number, and symbol.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // ---------- Call API ----------
        DBHelper.ChangePasswordRequest dto = new DBHelper.ChangePasswordRequest(newPassword);

        dbHelper.apiService.changePassword(token, dto).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(ChangePasswordActivity.this,
                            "✅ Password updated successfully!", Toast.LENGTH_LONG).show();

                    Intent i = new Intent(ChangePasswordActivity.this, ProfileActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(i);
                    finish();
                } else if (response.code() == 401) {
                    Toast.makeText(ChangePasswordActivity.this,
                            "⚠ Session expired. Please log in again.", Toast.LENGTH_LONG).show();
                    dbHelper.logout();
                    startActivity(new Intent(ChangePasswordActivity.this, RoleSelectActivity.class));
                    finish();
                } else {
                    Toast.makeText(ChangePasswordActivity.this,
                            "❌ Failed to update password (" + response.code() + ")", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(ChangePasswordActivity.this,
                        "⚠ Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ============================================================
    // 🔹 Password Strength Checker
    // ============================================================
    private boolean isPasswordStrong(String password) {
        return password.length() >= 8 &&
                password.matches(".*[A-Z].*") &&
                password.matches(".*[a-z].*") &&
                password.matches(".*\\d.*") &&
                password.matches(".*[@#$%^&+=!].*");
    }
}
