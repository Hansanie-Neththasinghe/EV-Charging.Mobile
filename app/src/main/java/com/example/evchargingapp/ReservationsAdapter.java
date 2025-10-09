package com.example.evchargingapp;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.evchargingapp.models.Reservation;

import java.util.List;

/**
 * ============================================================
 * ✅ ReservationsAdapter.java — FINAL WORKING VERSION (2025)
 * ============================================================
 * PURPOSE:
 *  - Binds reservation data to RecyclerView cards (item_reservation.xml).
 *  - Supports color-coded cards by reservation status.
 *  - Opens ReservationSummaryActivity on tap.
 *  - Fully compatible with eco-themed EV UI.
 * ============================================================
 */
public class ReservationsAdapter extends RecyclerView.Adapter<ReservationsAdapter.ReservationViewHolder> {

    private final Context context;
    private List<Reservation> reservations;

    public ReservationsAdapter(Context context, List<Reservation> reservations) {
        this.context = context;
        this.reservations = reservations;
    }

    /** 🔄 Refresh adapter data when list changes */
    public void updateData(List<Reservation> newData) {
        this.reservations = newData;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReservationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_reservation, parent, false);
        return new ReservationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReservationViewHolder holder, int position) {
        Reservation r = reservations.get(position);
        if (r == null) return;

        // ---------- Text Binding ----------
        holder.txtStation.setText("📍 Station: " + (r.getStationName() != null ? r.getStationName() : "Unknown"));
        holder.txtDate.setText("📅 Date: " + r.getDate());
        holder.txtTime.setText("⏰ Time: " + r.getTime());
        holder.txtStatus.setText("🟢 Status: " + r.getStatus());
        holder.txtQr.setText("🔗 QR: " + (r.getQrCode() != null && !r.getQrCode().isEmpty() ? r.getQrCode() : "Not available"));

        // ---------- Color-Coded Background ----------
        String status = (r.getStatus() != null) ? r.getStatus().toLowerCase() : "";
        switch (status) {
            case "pending":
                holder.cardLayout.setBackgroundColor(Color.parseColor("#FFF3E0")); // light orange
                break;
            case "approved":
                holder.cardLayout.setBackgroundColor(Color.parseColor("#E8F5E9")); // light green
                break;
            case "completed":
                holder.cardLayout.setBackgroundColor(Color.parseColor("#E3F2FD")); // light blue
                break;
            case "cancelled":
            case "canceled":
                holder.cardLayout.setBackgroundColor(Color.parseColor("#FFEBEE")); // light red
                break;
            default:
                holder.cardLayout.setBackgroundColor(Color.parseColor("#ECEFF1")); // neutral gray
        }

        // ---------- Card Tap Action ----------
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ReservationSummaryActivity.class);
            intent.putExtra("nic", r.getNic());
            intent.putExtra("stationId", r.getStationId());
            intent.putExtra("stationName", r.getStationName());
            intent.putExtra("date", r.getDate());
            intent.putExtra("time", r.getTime());
            intent.putExtra("status", r.getStatus());
            intent.putExtra("qrCode", r.getQrCode());
            intent.putExtra("reservationId", r.getId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return (reservations != null) ? reservations.size() : 0;
    }

    // ============================================================
    // 🔹 ViewHolder — Holds View References
    // ============================================================
    static class ReservationViewHolder extends RecyclerView.ViewHolder {
        LinearLayout cardLayout;
        TextView txtStation, txtDate, txtTime, txtStatus, txtQr;

        public ReservationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardLayout = itemView.findViewById(R.id.reservationCard);
            txtStation = itemView.findViewById(R.id.txtStation);
            txtDate = itemView.findViewById(R.id.txtDate);
            txtTime = itemView.findViewById(R.id.txtTime);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            txtQr = itemView.findViewById(R.id.txtQr);
        }
    }
}
