package com.example.evchargingapp.models;

/**
 * ============================================================
 * ✅ AuthResponse.java — Helper Model (2025)
 * ============================================================
 * PURPOSE:
 *   • Represents JSON response from /api/Auth/login
 *   • Used by Retrofit to automatically parse response.
 * ============================================================
 */
public class AuthResponse {
    public String token;
    public String email;
    public String role;
    public String userId;
}
