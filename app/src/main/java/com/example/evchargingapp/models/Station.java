package com.example.evchargingapp.models;

import com.google.android.gms.maps.model.LatLng;
import com.google.gson.annotations.SerializedName;

/**
 * ============================================================
 * ✅ Station.java — Final Corrected Version (2025)
 * ============================================================
 * PURPOSE:
 *   Represents a charging station entity synced with backend C# StationDto.
 *
 * BACKEND ALIGNMENT (C# StationDto):
 *   {
 *     "id": "65b1c8e4d...",
 *     "name": "Colombo EV Hub",
 *     "address": "123 Main Street, Colombo",
 *     "type": "DC",
 *     "operatorNic": "199912345678",
 *     "latitude": 6.9271,
 *     "longitude": 79.8612,
 *     "status": "Active"
 *   }
 *
 * USED IN:
 *   - DashboardActivity → shows nearby station markers on Google Maps.
 *   - ReservationActivity → used in station dropdown list.
 *   - ViewHistoryActivity → for station name lookups.
 * ============================================================
 */
public class Station {

    // ---------- Backend-synced fields ----------
    @SerializedName("id")
    private String id;               // MongoDB ObjectId (string in Android)

    @SerializedName("name")
    private String name;             // Station display name

    @SerializedName("address")
    private String address;          // Full address for display

    @SerializedName("type")
    private String type;             // AC / DC

    @SerializedName("operatorNic")
    private String operatorNic;      // Operator NIC (backend owner of the station)

    @SerializedName("latitude")
    private double latitude;         // Latitude coordinate for map marker

    @SerializedName("longitude")
    private double longitude;        // Longitude coordinate for map marker

    @SerializedName("status")
    private String status;           // Station status ("Active", "Inactive", etc.)

    // ---------- Local helper field ----------
    private String distance;         // Optional (used for "nearby" display or sorting)

    // ============================================================
    // ✅ CONSTRUCTORS
    // ============================================================

    /** Empty constructor for Retrofit / Gson parsing */
    public Station() {}

    /** Full constructor for manual initialization */
    public Station(String id, String name, String address, String type,
                   String operatorNic, double latitude, double longitude, String status) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.type = type;
        this.operatorNic = operatorNic;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = status;
    }

    // ============================================================
    // ✅ GETTERS
    // ============================================================

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getType() { return type; }
    public String getOperatorNic() { return operatorNic; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getStatus() { return status; }
    public String getDistance() { return distance; }

    // ============================================================
    // ✅ SETTERS
    // ============================================================

    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setAddress(String address) { this.address = address; }
    public void setType(String type) { this.type = type; }
    public void setOperatorNic(String operatorNic) { this.operatorNic = operatorNic; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public void setStatus(String status) { this.status = status; }
    public void setDistance(String distance) { this.distance = distance; }

    // ============================================================
    // ✅ HELPER METHODS
    // ============================================================

    /**
     * Converts this station’s coordinates into a LatLng object
     * for use with Google Maps markers.
     */
    public LatLng toLatLng() {
        return new LatLng(latitude, longitude);
    }

    /**
     * Returns a formatted string with key station info.
     */
    public String getSummary() {
        return "📍 " + name + "\n" +
                "🏠 " + address + "\n" +
                "⚡ Type: " + type + "\n" +
                "👷 Operator NIC: " + operatorNic + "\n" +
                "📡 Status: " + status;
    }

    /**
     * Used for debugging and logging.
     */
    @Override
    public String toString() {
        return "Station{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", address='" + address + '\'' +
                ", type='" + type + '\'' +
                ", operatorNic='" + operatorNic + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", status='" + status + '\'' +
                '}';
    }
}
