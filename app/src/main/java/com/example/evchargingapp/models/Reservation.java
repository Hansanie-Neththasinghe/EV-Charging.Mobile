package com.example.evchargingapp.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * ============================================================
 * ✅ Reservation.java — FINAL PRODUCTION VERSION (2025.10)
 * ============================================================
 * PURPOSE:
 *   Represents a reservation record shared between:
 *     • Android app (frontend)
 *     • ASP.NET Core backend (ReservationDto / ReservationResponseDto)
 *     • Local SQLite cache (for offline storage)
 *
 * SUPPORTED ENDPOINTS:
 *   🔹 POST /api/owners/reservations
 *   🔹 GET  /api/owners/reservations/{id}
 *
 * ============================================================
 * 🔸 POST REQUEST BODY
 * {
 *   "ownerNic": "string",
 *   "stationId": "string",
 *   "chargerId": "string",
 *   "slotIds": ["string"],
 *   "vehiclePlate": "string"
 * }
 *
 * 🔸 GET RESPONSE BODY
 * {
 *   "id": "string",
 *   "ownerNic": "string",
 *   "stationId": "string",
 *   "chargerId": "string",
 *   "start": "2025-10-08T18:43:11.943Z",
 *   "end": "2025-10-08T19:43:11.943Z",
 *   "status": "Pending | Approved | Completed",
 *   "reservationQrDto": {
 *       "jpg": "string",
 *       "exp": "2025-10-08T18:43:11.943Z",
 *       "imageBase64": "string",
 *       "imageContentType": "string"
 *   },
 *   "vehicle": {
 *       "make": "string",
 *       "model": "string",
 *       "plate": "string",
 *       "connectorType": "CCS | Type2 | CHAdeMO"
 *   },
 *   "createdAt": "2025-10-08T18:43:11.943Z"
 * }
 * ============================================================
 */

public class Reservation {

    // ============================================================
    // 🔹 BACKEND-SYNCED FIELDS
    // ============================================================

    @SerializedName("id")
    private String id; // Reservation unique ID (MongoDB _id)

    @SerializedName("ownerNic")
    private String ownerNic; // EV owner's NIC (user identifier)

    @SerializedName("stationId")
    private String stationId; // Charging station ID

    @SerializedName("chargerId")
    private String chargerId; // Specific charger used

    @SerializedName("slotIds")
    private List<String> slotIds; // Booked slot IDs

    @SerializedName("vehiclePlate")
    private String vehiclePlate; // Vehicle license plate number

    @SerializedName("status")
    private String status; // Reservation status (Pending/Approved/Completed)

    @SerializedName("start")
    private String start; // Reservation start timestamp

    @SerializedName("end")
    private String end; // Reservation end timestamp

    @SerializedName("createdAt")
    private String createdAt; // Created timestamp

    @SerializedName("updatedAt")
    private String updatedAt; // Last updated timestamp

    // ============================================================
    // 🔹 RESPONSE-ONLY FIELDS (NESTED OBJECTS)
    // ============================================================

    @SerializedName("vehicle")
    private VehicleDetails vehicle; // Nested vehicle details (make, model, connector type)

    @SerializedName("reservationQrDto")
    private ReservationQrDto reservationQrDto; // Nested QR object from backend

    // ============================================================
    // 🔹 LOCAL CACHE / OFFLINE FIELDS
    // ============================================================
    private String stationName; // Cached station name
    private String nic;         // Local NIC reference
    private String date;        // Local date (for offline)
    private String time;        // Local time (for offline)
    private String qrCode;      // Direct QR (if available from /reservations)

    // ============================================================
    // ✅ INNER CLASS — VehicleDetails
    // ============================================================
    public static class VehicleDetails {
        @SerializedName("make")
        private String make;

        @SerializedName("model")
        private String model;

        @SerializedName("plate")
        private String plate;

        @SerializedName("connectorType")
        private String connectorType;

        public String getMake() { return make; }
        public String getModel() { return model; }
        public String getPlate() { return plate; }
        public String getConnectorType() { return connectorType; }

        @Override
        public String toString() {
            return make + " " + model + " (" + connectorType + ")";
        }
    }

    // ============================================================
    // ✅ INNER CLASS — ReservationQrDto
    // ============================================================
    public static class ReservationQrDto {
        @SerializedName("jpg")
        private String jpg; // Optional: file reference or URL

        @SerializedName("exp")
        private String exp; // Expiration timestamp (ISO)

        @SerializedName("imageBase64")
        private String imageBase64; // Base64-encoded QR

        @SerializedName("imageContentType")
        private String imageContentType; // MIME type (e.g. image/png)

        public String getJpg() { return jpg; }
        public String getExp() { return exp; }
        public String getImageBase64() { return imageBase64; }
        public String getImageContentType() { return imageContentType; }
    }

    // ============================================================
    // ✅ CONSTRUCTORS
    // ============================================================

    /** Default constructor (Gson/Retrofit requirement) */
    public Reservation() {}

    /** Constructor for POST requests */
    public Reservation(String ownerNic, String stationId, String chargerId,
                       List<String> slotIds, String vehiclePlate) {
        this.ownerNic = ownerNic;
        this.stationId = stationId;
        this.chargerId = chargerId;
        this.slotIds = slotIds;
        this.vehiclePlate = vehiclePlate;
    }

    /** Constructor for local SQLite cache */
    public Reservation(String id, String nic, String stationId,
                       String date, String time, String status, String qrCode) {
        this.id = id;
        this.nic = nic;
        this.stationId = stationId;
        this.date = date;
        this.time = time;
        this.status = status;
        this.qrCode = qrCode;
    }

    // ============================================================
    // ✅ GETTERS
    // ============================================================
    public String getId() { return id; }
    public String getOwnerNic() { return ownerNic; }
    public String getStationId() { return stationId; }
    public String getChargerId() { return chargerId; }
    public List<String> getSlotIds() { return slotIds; }
    public String getVehiclePlate() { return vehiclePlate; }
    public String getStatus() { return status; }
    public String getQrCode() { return qrCode; }
    public String getStart() { return start; }
    public String getEnd() { return end; }
    public String getCreatedAt() { return createdAt; }
    public String getUpdatedAt() { return updatedAt; }

    public VehicleDetails getVehicle() { return vehicle; }
    public ReservationQrDto getReservationQrDto() { return reservationQrDto; }

    public String getStationName() { return stationName; }
    public String getNic() { return nic; }

    /** 🔙 Extract readable date */
    public String getDate() {
        if (date != null && !date.isEmpty()) return date;
        if (start != null && start.length() >= 10)
            return start.substring(0, 10);
        return "N/A";
    }

    /** 🔙 Extract readable time */
    public String getTime() {
        if (time != null && !time.isEmpty()) return time;
        if (slotIds != null && !slotIds.isEmpty()) return slotIds.get(0);
        if (start != null && start.length() >= 16)
            return start.substring(11, 16);
        return "N/A";
    }

    // ============================================================
    // ✅ SETTERS
    // ============================================================
    public void setId(String id) { this.id = id; }
    public void setOwnerNic(String ownerNic) { this.ownerNic = ownerNic; }
    public void setStationId(String stationId) { this.stationId = stationId; }
    public void setChargerId(String chargerId) { this.chargerId = chargerId; }
    public void setSlotIds(List<String> slotIds) { this.slotIds = slotIds; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }
    public void setStatus(String status) { this.status = status; }
    public void setQrCode(String qrCode) { this.qrCode = qrCode; }
    public void setStart(String start) { this.start = start; }
    public void setEnd(String end) { this.end = end; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    public void setVehicle(VehicleDetails vehicle) { this.vehicle = vehicle; }
    public void setReservationQrDto(ReservationQrDto reservationQrDto) { this.reservationQrDto = reservationQrDto; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public void setNic(String nic) { this.nic = nic; }
    public void setDate(String date) { this.date = date; }
    public void setTime(String time) { this.time = time; }

    // ============================================================
    // ✅ UTILITIES — Human-readable summary
    // ============================================================
    public String getSummary() {
        return "📍 Station: " + (stationName != null ? stationName : "Unknown") +
                "\n📅 Date: " + getDate() +
                "\n⏰ Time: " + getTime() +
                "\n🔌 Charger: " + (chargerId != null ? chargerId : "N/A") +
                "\n🚗 Vehicle: " + (vehiclePlate != null ? vehiclePlate : "Unknown") +
                (vehicle != null ? " (" + vehicle.getConnectorType() + ")" : "") +
                "\n🟢 Status: " + (status != null ? status : "N/A") +
                (reservationQrDto != null && reservationQrDto.getImageBase64() != null
                        ? "\n🧾 QR: [Embedded Base64]" : "");
    }
}
