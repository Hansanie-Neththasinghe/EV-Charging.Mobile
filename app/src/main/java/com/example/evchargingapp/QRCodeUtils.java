package com.example.evchargingapp;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import com.example.evchargingapp.models.Reservation;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.journeyapps.barcodescanner.BarcodeEncoder;

/**
 * ============================================================
 * ✅ QRCodeUtils.java — Utility Class (2025)
 * ============================================================
 * PURPOSE:
 *   - Centralized QR handling (generate + decode).
 *   - Supports both Base64 QR images (from backend)
 *     and locally generated text/JWS QR codes.
 *
 * BACKEND INTEGRATION:
 *   - Owner: receives Base64 qrCode field from backend.
 *   - Operator: scans plain text JWS tokens for verification.
 * ============================================================
 */
public class QRCodeUtils {

    /**
     * Generate QR Bitmap from plain text or token (JWS).
     *
     * @param text String data (QR payload or JWS)
     * @return 400x400 QR Bitmap or null on failure
     */
    public static Bitmap generateQrBitmap(String text) {
        try {
            MultiFormatWriter writer = new MultiFormatWriter();
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, 400, 400);
            BarcodeEncoder encoder = new BarcodeEncoder();
            return encoder.createBitmap(bitMatrix);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Decode a Base64 QR image (PNG/JPEG) into Bitmap.
     *
     * @param base64 Base64-encoded QR image from backend
     * @return Decoded Bitmap or null if invalid
     */
    public static Bitmap decodeToBitmap(String base64) {
        try {
            byte[] decoded = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Detect if a given QR string is Base64 or plain text.
     */
    public static boolean isBase64Qr(String data) {
        if (data == null) return false;
        return data.matches("^[A-Za-z0-9+/=\\s]+$") && data.length() > 100;
    }

    /**
     * Generate standardized QR from a Reservation object.
     * Format: NIC|STATION|DATE|TIME|STATUS
     */
    public static Bitmap generateFromReservation(Reservation r) {
        if (r == null) return null;
        String qrData = String.format("%s|%s|%s|%s|%s",
                r.getNic(),
                r.getStationName(),
                r.getDate(),
                r.getTime(),
                r.getStatus());
        return generateQrBitmap(qrData);
    }
}
