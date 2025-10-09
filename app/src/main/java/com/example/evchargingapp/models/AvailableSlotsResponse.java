package com.example.evchargingapp.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

/**
 * ============================================================
 * ✅ AvailableSlotsResponse.java — FINAL FIXED VERSION (2025.6)
 * ============================================================
 * PURPOSE:
 *   Represents the /api/owners/available-slots endpoint response.
 *   Fixes JSON structure issues (stationId, date, chargerSlots mapping).
 *
 * BACKEND SAMPLE:
 * {
 *   "stationId": "123",
 *   "date": "2025-10-10",
 *   "chargerSlots": {
 *     "CHARGER-1": [
 *        { "id":"abc", "start":"...", "end":"...", "chargerId":"...", "connectorType":"CCS", "powerKw":22 }
 *     ]
 *   }
 * }
 * ============================================================
 */
public class AvailableSlotsResponse {

    @SerializedName("stationId")
    private String stationId;

    @SerializedName("date")
    private String date;

    // ✅ Correct JSON key
    @SerializedName("chargerSlots")
    private Map<String, List<Slot>> chargerSlots;

    public String getStationId() { return stationId; }
    public String getDate() { return date; }
    public Map<String, List<Slot>> getChargerSlots() { return chargerSlots; }

    // ============================================================
    // ✅ Nested Slot DTO (single slot information)
    // ============================================================
    public static class Slot {
        @SerializedName("id")
        private String id;

        @SerializedName("start")
        private String start;

        @SerializedName("end")
        private String end;

        @SerializedName("chargerId")
        private String chargerId;

        @SerializedName("chargerCode")
        private String chargerCode;

        @SerializedName("connectorType")
        private String connectorType;

        @SerializedName("powerKw")
        private double powerKw;

        public String getId() { return id; }
        public String getStart() { return start; }
        public String getEnd() { return end; }
        public String getChargerId() { return chargerId; }
        public String getChargerCode() { return chargerCode; }
        public String getConnectorType() { return connectorType; }
        public double getPowerKw() { return powerKw; }

        @Override
        public String toString() {
            return start + " → " + end + " (" + connectorType + ")";
        }
    }
}
