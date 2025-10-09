package com.example.evchargingapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.widget.Toast;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;


/**
 * ============================================================
 * ✅ DBHelper.java — FINAL FIXED VERSION (2025.2)
 * ============================================================
 * PURPOSE:
 *   • Handles both local SQLite and Retrofit API logic.
 *   • Manages authentication, reservation caching, and stations.
 *   • Used across all modules — Dashboard, Reservation, QRCode.
 *   • Updated: Database constants now PUBLIC for cross-class usage.
 * ============================================================
 */
public class DBHelper extends SQLiteOpenHelper {

    // ============================================================
    // 🔹 DATABASE CONFIGURATION
    // ============================================================
    public static final String DB_NAME = "EVChargingApp.db";
    public static final int DB_VERSION = 45; // incremented version for schema fix
    private static final String BASE_URL = "http://10.0.2.2:5062/api/";

    // ============================================================
    // 🔹 TABLES & COLUMN NAMES (Made Public for Global Access)
    // ============================================================

    /** Table storing all owner reservations (local cache) */
    public static final String TABLE_RESERVATIONS = "reservations";

    /** Table storing charging stations (offline mode support) */
    public static final String TABLE_STATIONS = "stations";

    // ---------- RESERVATION TABLE COLUMNS ----------
    public static final String RESERVATION_ID = "reservation_id";
    public static final String RESERVATION_NIC = "nic";
    public static final String RESERVATION_STATION_ID = "station_id";
    public static final String RESERVATION_STATION_NAME = "station_name";
    public static final String RESERVATION_DATE = "date";
    public static final String RESERVATION_TIME = "time";
    public static final String RESERVATION_STATUS = "status";
    public static final String RESERVATION_QR = "qr_code";

    // ---------- STATION TABLE COLUMNS ----------
    public static final String STATION_ID = "id";
    public static final String STATION_NAME = "station_name";
    public static final String STATION_ADDRESS = "station_address";
    public static final String STATION_TYPE = "station_type";
    public static final String STATION_LAT = "latitude";
    public static final String STATION_LNG = "longitude";

    // ---------- HELPERS ----------
    private final Context context;
    private final SharedPreferences prefs;
    public final ApiService apiService;

    // ============================================================
    // 🔹 CONSTRUCTOR — Initialize Retrofit + SharedPrefs
    // ============================================================
    public DBHelper(Context ctx) {
        super(ctx, DB_NAME, null, DB_VERSION);
        this.context = ctx;
        this.prefs = ctx.getSharedPreferences("EVAppPrefs", Context.MODE_PRIVATE);

        // ✅ Setup Retrofit with automatic JWT injection
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request req = chain.request();
                    String token = getToken();
                    if (token != null && !token.isEmpty()) {
                        req = req.newBuilder()
                                .header("Authorization", "Bearer " + token)
                                .build();
                    }
                    return chain.proceed(req);
                })
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        apiService = retrofit.create(ApiService.class);
    }

    // ============================================================
    // 🔹 DATABASE CREATION
    // ============================================================
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_RESERVATIONS + " (" +
                RESERVATION_ID + " TEXT PRIMARY KEY, " +
                RESERVATION_NIC + " TEXT, " +
                RESERVATION_STATION_ID + " TEXT, " +
                RESERVATION_STATION_NAME + " TEXT, " +
                RESERVATION_DATE + " TEXT, " +
                RESERVATION_TIME + " TEXT, " +
                RESERVATION_STATUS + " TEXT, " +
                RESERVATION_QR + " TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_STATIONS + " (" +
                STATION_ID + " TEXT PRIMARY KEY, " +
                STATION_NAME + " TEXT, " +
                STATION_ADDRESS + " TEXT, " +
                STATION_TYPE + " TEXT, " +
                STATION_LAT + " REAL, " +
                STATION_LNG + " REAL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_RESERVATIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STATIONS);
        onCreate(db);
    }

    // ============================================================
    // 🔹 AUTHENTICATION & SESSION MANAGEMENT
    // ============================================================
    public void saveAuthSession(AuthResponse response) {
        prefs.edit()
                .putString("jwtToken", response.token)
                .putString("userRole", response.role)
                .putString("userEmail", response.email)
                .putString("userId", response.userId)
                .putString("loggedInNic",
                        response.userId != null ? response.userId : response.email)
                .apply();
    }

    public String getToken() {
        return prefs.getString("jwtToken", "");
    }

    public String getUserRole() {
        return prefs.getString("userRole", "");
    }

    public String getLoggedInNic() {
        return prefs.getString("loggedInNic", "");
    }

    public void logout() {
        prefs.edit().clear().apply();
        toast("Logged out successfully.");
    }

    // ============================================================
    // 🔹 LOCAL RESERVATION CACHING
    // ============================================================
    public void addReservation(String nic, String stationId, String stationName,
                               String date, String time, String qrCode, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        String key = nic + "_" + stationId + "_" + date + "_" + time;

        v.put(RESERVATION_ID, key);
        v.put(RESERVATION_NIC, nic);
        v.put(RESERVATION_STATION_ID, stationId);
        v.put(RESERVATION_STATION_NAME, stationName);
        v.put(RESERVATION_DATE, date);
        v.put(RESERVATION_TIME, time);
        v.put(RESERVATION_QR, qrCode);
        v.put(RESERVATION_STATUS, status);

        db.insertWithOnConflict(TABLE_RESERVATIONS, null, v, SQLiteDatabase.CONFLICT_REPLACE);
        db.close();
    }

    public Cursor getUpcomingReservations(String nic) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_RESERVATIONS +
                        " WHERE nic=? AND (status='Pending' OR status='Approved') " +
                        "ORDER BY date DESC, time DESC",
                new String[]{nic});
    }

    public Cursor getCompletedReservations(String nic) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_RESERVATIONS +
                        " WHERE nic=? AND status='Completed' " +
                        "ORDER BY date DESC, time DESC",
                new String[]{nic});
    }

    public void cancelReservationLocal(String reservationId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_RESERVATIONS, RESERVATION_ID + "=?", new String[]{reservationId});
        db.close();
    }

    public void markReservationCompleted(String qrOrId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RESERVATION_STATUS, "Completed");
        int updated = db.update(TABLE_RESERVATIONS, values,
                RESERVATION_QR + "=? OR " + RESERVATION_ID + "=?",
                new String[]{qrOrId, qrOrId});
        db.close();
        if (updated > 0) toast("✅ Reservation marked as completed locally.");
        else toast("⚠ Reservation not found in local cache.");
    }

    public int getReservationCount(String status) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_RESERVATIONS +
                        " WHERE " + RESERVATION_STATUS + "=?",
                new String[]{status});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        db.close();
        return count;
    }

    // ============================================================
    // 🔹 STATION CACHING
    // ============================================================
    public void cacheStation(String id, String name, String address, String type,
                             double lat, double lng) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(STATION_ID, id);
        v.put(STATION_NAME, name);
        v.put(STATION_ADDRESS, address);
        v.put(STATION_TYPE, type);
        v.put(STATION_LAT, lat);
        v.put(STATION_LNG, lng);
        db.insertWithOnConflict(TABLE_STATIONS, null, v, SQLiteDatabase.CONFLICT_REPLACE);
        db.close();
    }

    public Cursor getCachedStations() {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_STATIONS, null);
    }


    // ============================================================
// 🔹 PASSWORD CHANGE DTO
// ============================================================
    public static class ChangePasswordRequest {
        public String newPassword;
        public ChangePasswordRequest(String newPassword) {
            this.newPassword = newPassword;
        }
    }

    // ============================================================
    // 🔹 DATA TRANSFER OBJECTS (DTO)
    // ============================================================
    public static class LoginRequest {
        public String email;
        public String password;
        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class AuthResponse {
        public String token;
        public String email;
        public String role;
        public String userId;
    }

    public static class QrVerifyDto {
        public String qrToken;
        public QrVerifyDto(String qrToken) {
            this.qrToken = qrToken;
        }
    }

    // ============================================================
    // 🔹 UTILITIES
    // ============================================================
    private void toast(String msg) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
    }
}
