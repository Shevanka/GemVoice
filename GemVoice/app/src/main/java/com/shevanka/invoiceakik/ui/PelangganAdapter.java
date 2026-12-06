package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.model.Pelanggan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Adapter daftar pelanggan untuk RecyclerView di Layar Pelanggan. */
public class PelangganAdapter extends RecyclerView.Adapter<PelangganAdapter.ViewHolder> {

    public interface OnPelangganClickListener {
        void onPelangganClick(Pelanggan pelanggan);
    }

    private final List<Pelanggan> daftar = new ArrayList<>();
    private Map<Long, Long> jumlahTransaksiPerPelanggan = Collections.emptyMap();
    private final OnPelangganClickListener listener;

    public PelangganAdapter(OnPelangganClickListener listener) {
        this.listener = listener;
    }

    public void perbaruiData(List<Pelanggan> baru, Map<Long, Long> jumlahTransaksi) {
        daftar.clear();
        daftar.addAll(baru);
        jumlahTransaksiPerPelanggan = jumlahTransaksi;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pelanggan, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Pelanggan pelanggan = daftar.get(position);
        Context context = holder.itemView.getContext();
        holder.teksNama.setText(pelanggan.getNama());
        holder.teksNoWa.setText(pelanggan.punyaNoWa()
                ? pelanggan.getNoWa()
                : context.getString(R.string.belum_ada_wa));

        Long jumlah = jumlahTransaksiPerPelanggan.get(pelanggan.getId());
        int totalTransaksi = jumlah == null ? 0 : jumlah.intValue();
        holder.teksJumlahTransaksi.setText(
                context.getString(R.string.jumlah_transaksi, totalTransaksi));

        holder.itemView.setOnClickListener(v -> listener.onPelangganClick(pelanggan));
    }

    @Override
    public int getItemCount() {
        return daftar.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView teksNama;
        final TextView teksNoWa;
        final TextView teksJumlahTransaksi;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            teksNama = itemView.findViewById(R.id.teksNamaPelanggan);
            teksNoWa = itemView.findViewById(R.id.teksNoWaPelanggan);
            teksJumlahTransaksi = itemView.findViewById(R.id.teksJumlahTransaksi);
        }
    }
}
