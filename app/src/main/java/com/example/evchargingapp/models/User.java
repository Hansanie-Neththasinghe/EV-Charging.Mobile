package com.example.evchargingapp.models;

import com.google.gson.annotations.SerializedName;

/**
 * ============================================================
 * ✅ User.java — FINAL HYBRID VERSION (2025.5)
 * ============================================================
 * PURPOSE:
 *   • Unified model for all authenticated user types:
 *       → EV Owners
 *       → Station Operators
 *       → Admins (future web portal)
 *   • Automatically handles both old/new backend structures:
 *       → Nested "vehicle" object
 *       → Flat "vehicleMake", "vehicleModel", "vehiclePlate" fields
 * ============================================================
 */
public class User {

    // ============================================================
    // 🔹 COMMON FIELDS (All roles)
    // ============================================================
    @SerializedName("id")
    private String id;                // MongoDB _id (string)

    @SerializedName("nic")
    private String nic;               // National ID

    @SerializedName("name")
    private String name;              // Full name

    @SerializedName("email")
    private String email;             // Email for login

    @SerializedName("phone")
    private String phone;             // Contact number

    @SerializedName("password")
    private String password;          // Password (plain for POST; hashed in DB)

    @SerializedName("role")
    private String role;              // "EV_OWNER", "STATION_OPERATOR", "ADMIN"

    @SerializedName("token")
    private String token;             // JWT token returned after login

    @SerializedName("status")
    private String status;            // "active", "pending", "deactivated"

    @SerializedName("vehicle")
    private Vehicle vehicle;          // Nested vehicle (if backend sends this format)

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("updatedAt")
    private String updatedAt;

    // ============================================================
    // 🔹 NESTED VEHICLE CLASS
    // ============================================================
    public static class Vehicle {
        @SerializedName("make")
        public String make;

        @SerializedName("model")
        public String model;

        @SerializedName("plate")
        public String plate;

        public Vehicle() {}

        public Vehicle(String make, String model, String plate) {
            this.make = make;
            this.model = model;
            this.plate = plate;
        }

        @Override
        public String toString() {
            return (make != null ? make : "Unknown") + " " +
                    (model != null ? model : "") +
                    " (" + (plate != null ? plate : "N/A") + ")";
        }
    }

    // ============================================================
    // 🔹 CONSTRUCTORS
    // ============================================================
    public User() {}

    public User(String nic, String name, String email, String phone,
                String password, Vehicle vehicle) {
        this.nic = nic;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.vehicle = vehicle;
    }

    public User(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public User(String nic, String email, String role, String token) {
        this.nic = nic;
        this.email = email;
        this.role = role;
        this.token = token;
    }

    // ============================================================
    // 🔹 GETTERS
    // ============================================================
    public String getId() { return id; }
    public String getNic() { return nic; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
    public String getToken() { return token; }
    public String getStatus() { return status; }
    public Vehicle getVehicle() { return vehicle; }
    public String getCreatedAt() { return createdAt; }
    public String getUpdatedAt() { return updatedAt; }

    // ============================================================
    // 🔹 SETTERS
    // ============================================================
    public void setId(String id) { this.id = id; }
    public void setNic(String nic) { this.nic = nic; }
    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setPassword(String password) { this.password = password; }
    public void setRole(String role) { this.role = role; }
    public void setToken(String token) { this.token = token; }
    public void setStatus(String status) { this.status = status; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    // ============================================================
    // 🔹 DTO CLASSES (For Retrofit API Mapping)
    // ============================================================

    // ---------- Login DTO ----------
    public static class LoginRequest {
        public String email;
        public String password;
        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class LoginResponse {
        public String token;
        public String email;
        public String role;
        public String userId;
    }

    // ---------- Signup DTO ----------
    public static class SignupRequest {
        public String nic;
        public String name;
        public String email;
        public String phone;
        public String password;
        public Vehicle vehicle;

        public SignupRequest(String nic, String name, String email,
                             String phone, String password, Vehicle vehicle) {
            this.nic = nic;
            this.name = name;
            this.email = email;
            this.phone = phone;
            this.password = password;
            this.vehicle = vehicle;
        }
    }

    // ---------- Profile Update DTO ----------
    public static class UpdateProfileRequest {
        public String name;
        public String email;
        public String phone;
        public Vehicle vehicle;

        public UpdateProfileRequest(String name, String email, String phone, Vehicle vehicle) {
            this.name = name;
            this.email = email;
            this.phone = phone;
            this.vehicle = vehicle;
        }
    }

    // ============================================================
    // 🔹 PROFILE RESPONSE DTO (Handles Nested + Flat Fields)
    // ============================================================
    public static class UserProfile {

        @SerializedName("id")
        public String id;

        @SerializedName("nic")
        public String nic;

        @SerializedName("name")
        public String name;

        @SerializedName("email")
        public String email;

        @SerializedName("phone")
        public String phone;

        @SerializedName("status")
        public String status;

        // ✅ Option 1: Newer API structure
        @SerializedName("vehicle")
        public Vehicle vehicle;

        // ✅ Option 2: Older/Flat API structure (optional)
        @SerializedName("vehicleMake")
        public String vehicleMake;

        @SerializedName("vehicleModel")
        public String vehicleModel;

        @SerializedName("vehiclePlate")
        public String vehiclePlate;

        @SerializedName("createdAt")
        public String createdAt;

        @SerializedName("updatedAt")
        public String updatedAt;

        // ------------------------------------------------------------
        // 🔹 Helper Method: Safely return a Vehicle object even if API is flat
        // ------------------------------------------------------------
        public Vehicle getVehicleSafe() {
            if (vehicle != null) return vehicle;
            if (vehicleMake != null || vehicleModel != null || vehiclePlate != null) {
                return new Vehicle(vehicleMake, vehicleModel, vehiclePlate);
            }
            return null;
        }
    }

    // ============================================================
    // 🔹 HELPER METHODS
    // ============================================================
    public String getSummary() {
        return "👤 " + (name != null ? name : "Unknown") + "\n" +
                "📧 " + (email != null ? email : "No email") + "\n" +
                "🪪 NIC: " + (nic != null ? nic : "N/A") + "\n" +
                "🎭 Role: " + (role != null ? role : "EV_OWNER") + "\n" +
                (vehicle != null ? "🚗 " + vehicle.toString() + "\n" : "") +
                "⚙ Status: " + (status != null ? status : "N/A");
    }

    @Override
    public String toString() {
        return "User{" +
                "id='" + id + '\'' +
                ", nic='" + nic + '\'' +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                ", role='" + role + '\'' +
                ", status='" + status + '\'' +
                ", token='" + (token != null ? "[REDACTED]" : "null") + '\'' +
                ", vehicle=" + (vehicle != null ? vehicle.toString() : "null") +
                '}';
    }
}
