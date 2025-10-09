package com.example.evchargingapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.User;
import com.example.evchargingapp.models.User.Vehicle;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ ProfileActivity.java — FINAL CLEAN VERSION (2025.6)
 * ============================================================
 * PURPOSE:
 *   • Displays and updates the EV Owner profile.
 *   • Handles both nested & flat vehicle structures automatically
 *     using getVehicleSafe() from User.java.
 *   • Includes offline caching, update, and deactivate features.
 * ============================================================
 */
public class ProfileActivity extends AppCompatActivity {

    private EditText edtNic, edtName, edtEmail, edtPhone;
    private EditText edtVehicleMake, edtVehicleModel, edtVehiclePlate;
    private Button btnUpdate, btnDeactivate, btnChangePassword;

    private DBHelper dbHelper;
    private SharedPreferences prefs;
    private String token, role, email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // ============================================================
        // 🔹 Initialize Helpers
        // ============================================================
        dbHelper = new DBHelper(this);
        prefs = getSharedPreferences("EVAppPrefs", Context.MODE_PRIVATE);

        token = "Bearer " + dbHelper.getToken();
        role = prefs.getString("userRole", "");
        email = prefs.getString("userEmail", "Unknown");

        // Check for valid session
        if (TextUtils.isEmpty(dbHelper.getToken()) || !"EV_OWNER".equalsIgnoreCase(role)) {
            Toast.makeText(this, "⚠ Unauthorized access. Please log in again.", Toast.LENGTH_LONG).show();
            logoutAndRedirect();
            return;
        }

        // ============================================================
        // 🔹 Bind UI Components
        // ============================================================
        edtNic = findViewById(R.id.edtProfileNic);
        edtName = findViewById(R.id.edtProfileName);
        edtEmail = findViewById(R.id.edtProfileEmail);
        edtPhone = findViewById(R.id.edtProfilePhone);
        edtVehicleMake = findViewById(R.id.edtProfileVehicleMake);
        edtVehicleModel = findViewById(R.id.edtProfileVehicleModel);
        edtVehiclePlate = findViewById(R.id.edtProfileVehiclePlate);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDeactivate = findViewById(R.id.btnDeactivate);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        edtNic.setEnabled(false); // NIC is read-only

        Toast.makeText(this, "👤 Logged in as: " + email, Toast.LENGTH_SHORT).show();

        // ============================================================
        // 🔹 Load Profile on Startup
        // ============================================================
        loadProfileFromBackend();

        // ============================================================
        // 🔹 Button Actions
        // ============================================================
        btnUpdate.setOnClickListener(v -> validateAndUpdateProfile());
        btnDeactivate.setOnClickListener(v -> deactivateProfile());
        btnChangePassword.setOnClickListener(v ->
                startActivity(new Intent(ProfileActivity.this, ChangePasswordActivity.class)));
    }

    // ============================================================
    // 🔹 Logout and Redirect to Role Selection
    // ============================================================
    private void logoutAndRedirect() {
        prefs.edit().clear().apply();
        Intent i = new Intent(this, RoleSelectActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    // ============================================================
    // 🔹 Load Profile from Backend (GET /owners/me)
    // ============================================================
    private void loadProfileFromBackend() {
        dbHelper.apiService.getProfile(token).enqueue(new Callback<User.UserProfile>() {
            @Override
            public void onResponse(Call<User.UserProfile> call, Response<User.UserProfile> res) {
                if (res.isSuccessful() && res.body() != null) {
                    User.UserProfile profile = res.body();
                    fillProfileFields(profile);
                    cacheProfileLocally(profile);
                } else if (res.code() == 401) {
                    Toast.makeText(ProfileActivity.this, "⚠ Session expired. Please log in again.", Toast.LENGTH_LONG).show();
                    logoutAndRedirect();
                } else {
                    Toast.makeText(ProfileActivity.this, "⚠ Failed to load profile (" + res.code() + ")", Toast.LENGTH_SHORT).show();
                    loadProfileFromCache();
                }
            }

            @Override
            public void onFailure(Call<User.UserProfile> call, Throwable t) {
                Toast.makeText(ProfileActivity.this, "⚠ Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                loadProfileFromCache();
            }
        });
    }

    // ============================================================
    // 🔹 Fill UI Fields (uses getVehicleSafe())
    // ============================================================
    private void fillProfileFields(User.UserProfile profile) {
        edtNic.setText(nonNull(profile.nic));
        edtName.setText(nonNull(profile.name));
        edtEmail.setText(nonNull(profile.email));
        edtPhone.setText(nonNull(profile.phone));

        // ✅ Safely extract vehicle info (works for both formats)
        Vehicle vehicle = profile.getVehicleSafe();
        if (vehicle != null) {
            edtVehicleMake.setText(nonNull(vehicle.make));
            edtVehicleModel.setText(nonNull(vehicle.model));
            edtVehiclePlate.setText(nonNull(vehicle.plate));
        } else {
            edtVehicleMake.setText("");
            edtVehicleModel.setText("");
            edtVehiclePlate.setText("");
        }
    }

    private String nonNull(String text) {
        return text != null ? text : "";
    }

    // ============================================================
    // 🔹 Cache Profile Locally for Offline Fallback
    // ============================================================
    private void cacheProfileLocally(User.UserProfile profile) {
        try (SQLiteDatabase db = dbHelper.getWritableDatabase()) {
            db.execSQL("CREATE TABLE IF NOT EXISTS user_profile (" +
                    "nic TEXT PRIMARY KEY, name TEXT, email TEXT, phone TEXT, " +
                    "make TEXT, model TEXT, plate TEXT, status TEXT)");

            Vehicle vehicle = profile.getVehicleSafe();

            db.execSQL("REPLACE INTO user_profile (nic, name, email, phone, make, model, plate, status) VALUES (?,?,?,?,?,?,?,?)",
                    new Object[]{
                            profile.nic,
                            profile.name,
                            profile.email,
                            profile.phone,
                            vehicle != null ? nonNull(vehicle.make) : "",
                            vehicle != null ? nonNull(vehicle.model) : "",
                            vehicle != null ? nonNull(vehicle.plate) : "",
                            profile.status
                    });
        } catch (Exception e) {
            Toast.makeText(this, "⚠ Cache save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // 🔹 Load Cached Profile (Offline Mode)
    // ============================================================
    private void loadProfileFromCache() {
        try (SQLiteDatabase db = dbHelper.getReadableDatabase()) {
            Cursor c = db.rawQuery("SELECT * FROM user_profile LIMIT 1", null);
            if (c.moveToFirst()) {
                edtNic.setText(c.getString(c.getColumnIndexOrThrow("nic")));
                edtName.setText(c.getString(c.getColumnIndexOrThrow("name")));
                edtEmail.setText(c.getString(c.getColumnIndexOrThrow("email")));
                edtPhone.setText(c.getString(c.getColumnIndexOrThrow("phone")));
                edtVehicleMake.setText(c.getString(c.getColumnIndexOrThrow("make")));
                edtVehicleModel.setText(c.getString(c.getColumnIndexOrThrow("model")));
                edtVehiclePlate.setText(c.getString(c.getColumnIndexOrThrow("plate")));
                Toast.makeText(this, "📦 Loaded profile from cache (offline mode).", Toast.LENGTH_SHORT).show();
            }
            c.close();
        } catch (Exception e) {
            Toast.makeText(this, "⚠ Failed to load cached profile.", Toast.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // 🔹 Validate Inputs and Update Profile (PATCH /owners/me)
    // ============================================================
    private void validateAndUpdateProfile() {
        String name = edtName.getText().toString().trim();
        String emailTxt = edtEmail.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String make = edtVehicleMake.getText().toString().trim();
        String model = edtVehicleModel.getText().toString().trim();
        String plate = edtVehiclePlate.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(emailTxt)) {
            Toast.makeText(this, "⚠ Name and Email are required.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailTxt).matches()) {
            Toast.makeText(this, "⚠ Invalid email format.", Toast.LENGTH_SHORT).show();
            return;
        }

        Vehicle vehicle = new Vehicle(make, model, plate);
        User.UpdateProfileRequest dto = new User.UpdateProfileRequest(name, emailTxt, phone, vehicle);

        dbHelper.apiService.updateProfile(token, dto).enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(ProfileActivity.this, "✅ Profile updated successfully.", Toast.LENGTH_LONG).show();
                    loadProfileFromBackend();
                } else if (response.code() == 401) {
                    logoutAndRedirect();
                } else {
                    Toast.makeText(ProfileActivity.this, "⚠ Update failed (" + response.code() + ")", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<User> call, Throwable t) {
                Toast.makeText(ProfileActivity.this, "⚠ Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ============================================================
    // 🔹 Deactivate Account (PATCH /owners/deactivate)
    // ============================================================
    private void deactivateProfile() {
        dbHelper.apiService.deactivateAccount(token).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> res) {
                if (res.isSuccessful()) {
                    Toast.makeText(ProfileActivity.this, "✅ Account deactivated successfully.", Toast.LENGTH_LONG).show();
                    logoutAndRedirect();
                } else {
                    Toast.makeText(ProfileActivity.this, "⚠ Deactivation failed (" + res.code() + ")", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(ProfileActivity.this, "⚠ Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}
