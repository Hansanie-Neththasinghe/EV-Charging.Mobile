package com.example.evchargingapp;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.evchargingapp.database.DBHelper;
import com.example.evchargingapp.models.AvailableSlotsResponse;
import com.example.evchargingapp.models.Reservation;
import com.example.evchargingapp.models.Station;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ============================================================
 * ✅ ReservationActivity.java — FINAL FIXED & STABLE VERSION (2025.10)
 * ============================================================
 * PURPOSE:
 *   - Fetch available charging slots dynamically.
 *   - Handle empty/no-slot cases gracefully.
 *   - Populate slot spinner dynamically once available slots exist.
 *   - Create new reservation and navigate to summary screen.
 * ============================================================
 */
public class ReservationActivity extends AppCompatActivity {

    // ------------------------------------------------------------
    // 🔹 UI Components
    // ------------------------------------------------------------
    private EditText edtDate;
    private Spinner spnStation, spnConnector, spnTimeSlot;
    private Button btnLoadSlots, btnConfirm;

    // ------------------------------------------------------------
    // 🔹 Helpers & Data Lists
    // ------------------------------------------------------------
    private DBHelper dbHelper;
    private String loggedInNic;
    private List<Station> backendStations = new ArrayList<>();

    private final ArrayList<String> slotDisplayList = new ArrayList<>();
    private final ArrayList<String> selectedSlotIds = new ArrayList<>();

    private final Calendar calendar = Calendar.getInstance();

    // ------------------------------------------------------------
    // 🔹 onCreate()
    // ------------------------------------------------------------
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reservation);

        dbHelper = new DBHelper(this);
        loggedInNic = dbHelper.getLoggedInNic();

        // 🔐 Check user session
        if (TextUtils.isEmpty(dbHelper.getToken()) || loggedInNic == null) {
            Toast.makeText(this, "⚠ Session expired. Please log in again.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, RoleSelectActivity.class));
            finish();
            return;
        }

        // 🔸 Bind UI Views
        edtDate = findViewById(R.id.edtDate);
        spnStation = findViewById(R.id.spnStation);
        spnConnector = findViewById(R.id.spnConnectorType);
        spnTimeSlot = findViewById(R.id.spnTimeSlot);
        btnLoadSlots = findViewById(R.id.btnLoadSlots);
        btnConfirm = findViewById(R.id.btnConfirm);

        // Disable confirm initially
        btnConfirm.setEnabled(false);
        spnTimeSlot.setVisibility(View.GONE);

        // 🔸 Setup UI
        setupDatePicker();
        setupConnectorSpinner();
        fetchStationsFromBackend();

        // 🔸 Button listeners
        btnLoadSlots.setOnClickListener(v -> fetchAvailableSlots());
        btnConfirm.setOnClickListener(v -> createReservation());
    }

    // ============================================================
    // 🔹 Date Picker Setup
    // ============================================================
    private void setupDatePicker() {
        edtDate.setFocusable(false);
        edtDate.setClickable(true);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        edtDate.setText(sdf.format(calendar.getTime()));

        edtDate.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(
                    ReservationActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        calendar.set(Calendar.YEAR, year);
                        calendar.set(Calendar.MONTH, month);
                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        edtDate.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });
    }

    // ============================================================
    // 🔹 Setup Connector Type Spinner
    // ============================================================
    private void setupConnectorSpinner() {
        List<String> connectorTypes = Arrays.asList("CCS", "Type2", "CHAdeMO");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, connectorTypes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnConnector.setAdapter(adapter);
        spnConnector.setSelection(0);
    }

    // ============================================================
    // 🔹 Fetch Stations (API → Offline Fallback)
    // ============================================================
    private void fetchStationsFromBackend() {
        String token = "Bearer " + dbHelper.getToken();
        double lat = 6.9271, lng = 79.8612; // Default Colombo

        dbHelper.apiService.getNearbyStations(token, lat, lng)
                .enqueue(new Callback<List<Station>>() {
                    @Override
                    public void onResponse(Call<List<Station>> call, Response<List<Station>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            backendStations = response.body();
                            populateStationSpinner(backendStations);
                        } else loadStationsFromCache();
                    }

                    @Override
                    public void onFailure(Call<List<Station>> call, Throwable t) {
                        loadStationsFromCache();
                    }
                });
    }

    private void populateStationSpinner(List<Station> stations) {
        List<String> names = new ArrayList<>();
        for (Station s : stations) names.add(s.getName());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnStation.setAdapter(adapter);
    }

    private void loadStationsFromCache() {
        Cursor c = dbHelper.getCachedStations();
        List<String> cached = new ArrayList<>();
        if (c != null && c.moveToFirst()) {
            do cached.add(c.getString(c.getColumnIndexOrThrow("station_name")));
            while (c.moveToNext());
            c.close();
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, cached);
        spnStation.setAdapter(adapter);
    }

    // ============================================================
    // 🔹 Fetch Available Slots (GET /api/owners/available-slots)
    // ============================================================
    private void fetchAvailableSlots() {
        String date = edtDate.getText().toString().trim();
        int posStation = spnStation.getSelectedItemPosition();
        String connectorType = spnConnector.getSelectedItem().toString();

        if (posStation < 0 || posStation >= backendStations.size()) {
            Toast.makeText(this, "⚠ Please select a valid station.", Toast.LENGTH_SHORT).show();
            return;
        }

        Station selectedStation = backendStations.get(posStation);
        String token = "Bearer " + dbHelper.getToken();

        btnLoadSlots.setEnabled(false);
        btnLoadSlots.setText("⏳ Loading...");

        dbHelper.apiService.getAvailableSlots(token, selectedStation.getId(), date, connectorType)
                .enqueue(new Callback<AvailableSlotsResponse>() {
                    @Override
                    public void onResponse(Call<AvailableSlotsResponse> call, Response<AvailableSlotsResponse> response) {
                        btnLoadSlots.setEnabled(true);
                        btnLoadSlots.setText("🔍 Load Available Slots");

                        if (response.isSuccessful() && response.body() != null) {
                            populateSlotSpinner(response.body());
                        } else {
                            Toast.makeText(ReservationActivity.this,
                                    "⚠ No slots found for this date.", Toast.LENGTH_SHORT).show();
                            spnTimeSlot.setVisibility(View.GONE);
                            btnConfirm.setEnabled(false);
                        }
                    }

                    @Override
                    public void onFailure(Call<AvailableSlotsResponse> call, Throwable t) {
                        btnLoadSlots.setEnabled(true);
                        btnLoadSlots.setText("🔍 Load Available Slots");
                        Toast.makeText(ReservationActivity.this,
                                "❌ Failed to load slots: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ============================================================
    // 🔹 Populate Slot Spinner — Fixed Version
    // ============================================================
    private void populateSlotSpinner(AvailableSlotsResponse res) {
        slotDisplayList.clear();
        selectedSlotIds.clear();

        Map<String, List<AvailableSlotsResponse.Slot>> map = res.getChargerSlots();

        if (map == null || map.isEmpty()) {
            Toast.makeText(this, "⚠ No slots available for this date.", Toast.LENGTH_SHORT).show();
            spnTimeSlot.setVisibility(View.GONE);
            btnConfirm.setEnabled(false);
            return;
        }

        // ✅ Proper iteration through nested chargers & slots
        for (Map.Entry<String, List<AvailableSlotsResponse.Slot>> entry : map.entrySet()) {
            String chargerName = entry.getKey();
            List<AvailableSlotsResponse.Slot> slots = entry.getValue();

            if (slots == null || slots.isEmpty()) continue;

            for (AvailableSlotsResponse.Slot s : slots) {
                String slotText = chargerName + " | " + s.getStart().substring(11, 16)
                        + " → " + s.getEnd().substring(11, 16)
                        + " (" + s.getConnectorType() + ")";
                slotDisplayList.add(slotText);
                selectedSlotIds.add(s.getId());
            }
        }

        if (slotDisplayList.isEmpty()) {
            Toast.makeText(this, "⚠ No valid slots to display.", Toast.LENGTH_SHORT).show();
            spnTimeSlot.setVisibility(View.GONE);
            btnConfirm.setEnabled(false);
            return;
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, slotDisplayList);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnTimeSlot.setAdapter(adapter);
        adapter.notifyDataSetChanged();

        spnTimeSlot.setVisibility(View.VISIBLE);
        btnConfirm.setEnabled(true);
    }

    // ============================================================
    // 🔹 Create Reservation (POST /api/owners/reservations)
    // ============================================================
    private void createReservation() {
        int posStation = spnStation.getSelectedItemPosition();
        int posSlot = spnTimeSlot.getSelectedItemPosition();

        if (posStation < 0 || posSlot < 0) {
            Toast.makeText(this, "⚠ Please select both station and slot.", Toast.LENGTH_SHORT).show();
            return;
        }

        Station selectedStation = backendStations.get(posStation);
        String selectedSlotId = selectedSlotIds.get(posSlot);

        Reservation req = new Reservation(
                loggedInNic,
                selectedStation.getId(),
                "CHARGER-1", // ToDo: dynamic if needed
                List.of(selectedSlotId),
                "TEMP-0001" // ToDo: bind user's vehicle plate
        );

        String token = "Bearer " + dbHelper.getToken();

        btnConfirm.setEnabled(false);
        btnConfirm.setText("⏳ Creating...");

        dbHelper.apiService.createReservation(token, req)
                .enqueue(new Callback<Reservation>() {
                    @Override
                    public void onResponse(Call<Reservation> call, Response<Reservation> response) {
                        btnConfirm.setEnabled(true);
                        btnConfirm.setText("✅ Confirm Reservation");

                        if (response.isSuccessful() && response.body() != null) {
                            Toast.makeText(ReservationActivity.this,
                                    "✅ Reservation successful!", Toast.LENGTH_LONG).show();

                            Intent intent = new Intent(ReservationActivity.this,
                                    ReservationSummaryActivity.class);
                            intent.putExtra("reservationId", response.body().getId());
                            startActivity(intent);
                        } else {
                            Toast.makeText(ReservationActivity.this,
                                    "⚠ Reservation failed (" + response.code() + ")", Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Reservation> call, Throwable t) {
                        btnConfirm.setEnabled(true);
                        btnConfirm.setText("✅ Confirm Reservation");
                        Toast.makeText(ReservationActivity.this,
                                "❌ Network Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}
