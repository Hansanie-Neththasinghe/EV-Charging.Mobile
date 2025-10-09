package com.example.evchargingapp;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.Reservation;
import com.example.evchargingapp.models.Station;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ DashboardActivity.java — FINAL STABLE VERSION (2025)
 * ============================================================
 * PURPOSE:
 *   • EV Owner home screen after login.
 *   • Displays counts (Pending / Approved).
 *   • Provides navigation to Profile, Reservation, Bookings, History.
 *   • Loads nearby charging stations on Google Map.
 *   • Uses valid JWT session from SharedPreferences.
 * ============================================================
 */
public class DashboardActivity extends AppCompatActivity implements OnMapReadyCallback {

    // ---------- Constants ----------
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 101;

    // ---------- Components ----------
    private DBHelper dbHelper;
    private SharedPreferences prefs;
    private FusedLocationProviderClient fusedLocationClient;
    private GoogleMap mMap;

    // ---------- UI ----------
    private TextView txtPending, txtApproved;
    private Button btnProfile, btnMakeReservation, btnBookings, btnHistory, btnLogout;

    // ============================================================
    // 🔹 onCreate — Initialize screen & verify login
    // ============================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Initialize DB + preferences + location
        dbHelper = new DBHelper(this);
        prefs = getSharedPreferences("EVAppPrefs", Context.MODE_PRIVATE);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Bind UI
        txtPending = findViewById(R.id.txtPending);
        txtApproved = findViewById(R.id.txtApproved);
        btnProfile = findViewById(R.id.btnProfile);
        btnMakeReservation = findViewById(R.id.btnReservation);
        btnBookings = findViewById(R.id.btnBookings);
        btnHistory = findViewById(R.id.btnHistory);
        btnLogout = findViewById(R.id.btnLogout);

        // 🔹 Verify login session before continuing
        if (!isValidSession()) return;

        // Welcome message
        String email = prefs.getString("userEmail", "User");
        Toast.makeText(this, "👋 Welcome, " + email, Toast.LENGTH_SHORT).show();

        // Initialize map + buttons
        setupMapFragment();
        setupMapTouchInterceptor();
        setupButtonActions();

        // Load reservation counts
        fetchReservationCounts();
    }

    // ============================================================
    // 🔹 Validate JWT Session (Fixes “Please log in” bug)
    // ============================================================
    private boolean isValidSession() {
        String token = prefs.getString("jwtToken", "");
        String role = prefs.getString("userRole", "");

        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "⚠ Session expired. Please log in again.", Toast.LENGTH_LONG).show();
            redirectToLogin();
            return false;
        }

        if (role == null || !role.equalsIgnoreCase("EV_OWNER")) {
            Toast.makeText(this, "❌ Access restricted. EV Owners only.", Toast.LENGTH_LONG).show();
            redirectToLogin();
            return false;
        }

        return true;
    }

    private void redirectToLogin() {
        prefs.edit().clear().apply();
        Intent i = new Intent(this, RoleSelectActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    // ============================================================
    // 🔹 Button Navigation Setup
    // ============================================================
    private void setupButtonActions() {

        // Profile
        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        // Make a Reservation (✅ fixed — now works)
        btnMakeReservation.setOnClickListener(v -> {
            String token = prefs.getString("jwtToken", "");
            if (token == null || token.isEmpty()) {
                Toast.makeText(this, "⚠ Please log in again.", Toast.LENGTH_SHORT).show();
                redirectToLogin();
            } else {
                Intent intent = new Intent(this, ReservationActivity.class);
                startActivity(intent);
            }
        });

        // View Bookings
        btnBookings.setOnClickListener(v -> {
            if (isValidSession())
                startActivity(new Intent(this, ViewBookingsActivity.class));
        });

        // View Past History
        btnHistory.setOnClickListener(v -> {
            if (isValidSession())
                startActivity(new Intent(this, ViewHistoryActivity.class));
        });

        // Logout
        btnLogout.setOnClickListener(v -> {
            prefs.edit().clear().apply();
            Toast.makeText(this, "✅ Logged out successfully.", Toast.LENGTH_SHORT).show();
            redirectToLogin();
        });
    }

    // ============================================================
    // 🔹 Initialize Google Map (Nearby Stations)
    // ============================================================
    private void setupMapFragment() {
        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);
    }

    private void setupMapTouchInterceptor() {
        FrameLayout mapContainer = findViewById(R.id.map_container);
        if (mapContainer != null) {
            mapContainer.setOnTouchListener((v, event) -> {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                    case MotionEvent.ACTION_MOVE:
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        break;
                    case MotionEvent.ACTION_UP:
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                        break;
                }
                return false;
            });
        }
    }

    // ============================================================
    // 🔹 Fetch and Display Reservation Counts
    // ============================================================
    private void fetchReservationCounts() {
        String tokenHeader = "Bearer " + dbHelper.getToken();

        dbHelper.apiService.getAllReservations(tokenHeader)
                .enqueue(new Callback<List<Reservation>>() {
                    @Override
                    public void onResponse(Call<List<Reservation>> call, Response<List<Reservation>> res) {
                        if (res.isSuccessful() && res.body() != null) {
                            int pending = 0, approved = 0;
                            for (Reservation r : res.body()) {
                                if ("Pending".equalsIgnoreCase(r.getStatus())) pending++;
                                if ("Approved".equalsIgnoreCase(r.getStatus())) approved++;
                            }
                            txtPending.setText("Pending Reservations: " + pending);
                            txtApproved.setText("Approved Reservations: " + approved);
                        } else {
                            txtPending.setText("Pending Reservations: " + dbHelper.getReservationCount("Pending"));
                            txtApproved.setText("Approved Reservations: " + dbHelper.getReservationCount("Approved"));
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Reservation>> call, Throwable t) {
                        txtPending.setText("Pending Reservations: " + dbHelper.getReservationCount("Pending"));
                        txtApproved.setText("Approved Reservations: " + dbHelper.getReservationCount("Approved"));
                    }
                });
    }

    // ============================================================
    // 🔹 Google Map Ready + Location Handling
    // ============================================================
    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        enableMyLocationSafely();
    }

    private void enableMyLocationSafely() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            try {
                mMap.setMyLocationEnabled(true);
                fusedLocationClient.getLastLocation()
                        .addOnSuccessListener(location -> {
                            if (location != null)
                                loadNearbyStations(location.getLatitude(), location.getLongitude());
                            else
                                loadNearbyStations(6.9271, 79.8612); // Default Colombo
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "⚠ Could not fetch location.", Toast.LENGTH_SHORT).show());
            } catch (SecurityException ignored) {}
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            enableMyLocationSafely();
        }
    }

    // ============================================================
    // 🔹 Load Nearby Stations (Online → Offline)
    // ============================================================
    private void loadNearbyStations(double lat, double lng) {
        String tokenHeader = "Bearer " + dbHelper.getToken();
        dbHelper.apiService.getNearbyStations(tokenHeader, lat, lng)
                .enqueue(new Callback<List<Station>>() {
                    @Override
                    public void onResponse(Call<List<Station>> call, Response<List<Station>> res) {
                        if (res.isSuccessful() && res.body() != null)
                            renderStations(res.body(), lat, lng);
                        else
                            loadStationsFromCache();
                    }

                    @Override
                    public void onFailure(Call<List<Station>> call, Throwable t) {
                        loadStationsFromCache();
                    }
                });
    }

    private void renderStations(List<Station> stations, double lat, double lng) {
        if (mMap == null) return;
        mMap.clear();

        for (Station s : stations) {
            LatLng pos = new LatLng(s.getLatitude(), s.getLongitude());
            float color = s.getType().equalsIgnoreCase("DC")
                    ? BitmapDescriptorFactory.HUE_GREEN
                    : BitmapDescriptorFactory.HUE_BLUE;

            mMap.addMarker(new MarkerOptions()
                    .position(pos)
                    .title(s.getName())
                    .snippet(s.getAddress())
                    .icon(BitmapDescriptorFactory.defaultMarker(color)));

            dbHelper.cacheStation(s.getId(), s.getName(), s.getAddress(), s.getType(),
                    s.getLatitude(), s.getLongitude());
        }

        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lat, lng), 12f));
    }

    private void loadStationsFromCache() {
        if (mMap == null) return;
        Cursor c = dbHelper.getCachedStations();
        if (c.moveToFirst()) {
            do {
                LatLng pos = new LatLng(
                        c.getDouble(c.getColumnIndexOrThrow("latitude")),
                        c.getDouble(c.getColumnIndexOrThrow("longitude"))
                );
                mMap.addMarker(new MarkerOptions()
                        .position(pos)
                        .title(c.getString(c.getColumnIndexOrThrow("station_name")))
                        .snippet(c.getString(c.getColumnIndexOrThrow("station_address")))
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
            } while (c.moveToNext());
        }
        c.close();
    }
}
