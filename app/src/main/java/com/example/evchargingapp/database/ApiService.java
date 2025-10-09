package com.example.evchargingapp.database;

import com.example.evchargingapp.models.AvailableSlotsResponse;
import com.example.evchargingapp.models.Reservation;
import com.example.evchargingapp.models.Station;
import com.example.evchargingapp.models.User;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * ============================================================
 * ✅ ApiService.java — FINAL STABLE VERSION (2025.8)
 * ============================================================
 * PURPOSE:
 *   • Centralized API endpoint definitions.
 *   • Used by DBHelper (Retrofit client instance).
 *   • Matches your C# ASP.NET Core backend routes exactly.
 * ============================================================
 */
// ============================================================
// 🔹 RETROFIT API SERVICE DEFINITIONS
// ============================================================
public interface ApiService {
    @POST("Auth/login")
    Call<DBHelper.AuthResponse> loginUser(@Body DBHelper.LoginRequest request);

    @POST("owners/signup")
    Call<Void> registerOwner(@Body User.SignupRequest request);

    @GET("owners/me")
    Call<User.UserProfile> getProfile(@Header("Authorization") String token);

    @PATCH("owners/me")
    Call<User> updateProfile(@Header("Authorization") String token,
                             @Body User.UpdateProfileRequest dto);

    @POST("owners/me/deactivate")
    Call<Void> deactivateAccount(@Header("Authorization") String token);

    @GET("owners/reservations")
    Call<List<Reservation>> getAllReservations(@Header("Authorization") String token);

    @GET("owners/reservations/{id}")
    Call<Reservation> getReservationById(@Header("Authorization") String token,
                                         @Path("id") String id);

    @POST("owners/reservations")
    Call<Reservation> createReservation(@Header("Authorization") String token,
                                        @Body Reservation reservation);

    @PATCH("owners/reservations/{id}")
    Call<Reservation> updateReservation(@Header("Authorization") String token,
                                        @Path("id") String id,
                                        @Body Reservation reservation);

    @DELETE("owners/reservations/{id}")
    Call<Void> cancelReservation(@Header("Authorization") String token,
                                 @Path("id") String id);

    @GET("owners/reservations/{id}/qr-code")
    Call<Reservation> getReservationQr(@Header("Authorization") String token,
                                       @Path("id") String id);

    @GET("stations/nearby")
    Call<List<Station>> getNearbyStations(@Header("Authorization") String token,
                                          @Query("lat") double lat,
                                          @Query("lng") double lng);

    @POST("operators/verify-qr")
    Call<Void> verifyOperatorQr(@Header("Authorization") String token,
                                @Body DBHelper.QrVerifyDto dto);

//        @GET("owners/available-slots")
//        Call<List<String>> getAvailableSlots(
//                @Header("Authorization") String token,
//                @Query("stationId") String stationId,
//                @Query("date") String date,
//                @Query("connectorType") String connectorType
//        );

    @GET("owners/available-slots")
    Call<AvailableSlotsResponse> getAvailableSlots(
            @Header("Authorization") String token,
            @Query("stationId") String stationId,
            @Query("date") String date,
            @Query("connectorType") String connectorType
    );


    @DELETE("owners/reservations/{id}")
    Call<Void> deleteReservation(
            @Header("Authorization") String token,
            @Path("id") String id
    );

    @PATCH("owners/me/password")
    Call<Void> changePassword(@Header("Authorization") String token,
                              @Body DBHelper.ChangePasswordRequest dto);

}
