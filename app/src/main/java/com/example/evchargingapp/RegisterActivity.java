package com.example.evchargingapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.User;
import com.example.evchargingapp.models.User.Vehicle;

import java.io.IOException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ RegisterActivity.java — FINAL WORKING VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   - Register new EV Owners using endpoint /api/owners/signup
 *   - Validates form inputs
 *   - Handles backend errors safely (400, 404, 500)
 * ============================================================
 */
public class RegisterActivity extends AppCompatActivity {

    private EditText edtNic, edtName, edtEmail, edtPhone, edtPassword;
    private EditText edtVehicleMake, edtVehicleModel, edtVehiclePlate;
    private Button btnRegister;

    private DBHelper dbHelper;
    private static final String TAG = "RegisterActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        edtNic = findViewById(R.id.edtNic);
        edtName = findViewById(R.id.edtName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPhone = findViewById(R.id.edtPhone);
        edtPassword = findViewById(R.id.edtPassword);
        edtVehicleMake = findViewById(R.id.edtVehicleMake);
        edtVehicleModel = findViewById(R.id.edtVehicleModel);
        edtVehiclePlate = findViewById(R.id.edtVehiclePlate);
        btnRegister = findViewById(R.id.btnRegister);

        dbHelper = new DBHelper(this);

        btnRegister.setOnClickListener(v -> attemptRegistration());
    }

    // ============================================================
    // 🔹 Validate & Attempt Registration
    // ============================================================
    private void attemptRegistration() {
        String nic = edtNic.getText().toString().trim();
        String name = edtName.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String password = edtPassword.getText().toString().trim();
        String make = edtVehicleMake.getText().toString().trim();
        String model = edtVehicleModel.getText().toString().trim();
        String plate = edtVehiclePlate.getText().toString().trim();

        // ---------- Validation ----------
        if (TextUtils.isEmpty(nic) || TextUtils.isEmpty(name) ||
                TextUtils.isEmpty(email) || TextUtils.isEmpty(phone) ||
                TextUtils.isEmpty(password)) {
            Toast.makeText(this, "⚠ Please fill in all required fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "⚠ Invalid email format.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isPasswordStrong(password)) {
            Toast.makeText(this,
                    "⚠ Password must contain uppercase, lowercase, number, and symbol.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        Vehicle vehicle = null;
        if (!make.isEmpty() || !model.isEmpty() || !plate.isEmpty()) {
            vehicle = new Vehicle(make, model, plate);
        }

        User.SignupRequest signupRequest = new User.SignupRequest(
                nic, name, email, phone, password, vehicle);

        Log.i(TAG, "📡 Sending signup request → /api/owners/signup");

        // ---------- API Call ----------
        dbHelper.apiService.registerOwner(signupRequest).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(RegisterActivity.this,
                            "✅ Account created successfully! Please log in.",
                            Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    handleErrorResponse(response);
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Log.e(TAG, "❌ Network failure: " + t.getMessage(), t);
                Toast.makeText(RegisterActivity.this,
                        "⚠ Network error: " + t.getLocalizedMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // ============================================================
    // 🔹 Error Handler
    // ============================================================
    private void handleErrorResponse(Response<?> response) {
        int code = response.code();
        String msg;

        try {
            if (response.errorBody() != null) {
                String serverMsg = response.errorBody().string();
                Log.e(TAG, "Server returned (" + code + "): " + serverMsg);

                if (code == 404)
                    msg = "❌ Registration endpoint not found. Check API route (/api/owners/signup).";
                else if (code == 400 && serverMsg.contains("email"))
                    msg = "⚠ Email already in use.";
                else if (code == 400 && serverMsg.contains("nic"))
                    msg = "⚠ NIC already registered.";
                else
                    msg = "❌ Registration failed (Code " + code + ")";
            } else {
                msg = "❌ Unknown server error (" + code + ")";
            }
        } catch (IOException e) {
            msg = "⚠ Error reading server response.";
            Log.e(TAG, "Error parsing errorBody()", e);
        }

        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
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
