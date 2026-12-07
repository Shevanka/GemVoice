package com.shevanka.invoiceakik.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.model.Pelanggan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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

    public void perbaruiData(List<Pelanggan> baru, Map<Long, Long> jumlahTransaksiBaru) {
        List<Pelanggan> daftarLama = new ArrayList<>(daftar);
        Map<Long, Long> jumlahLama = new HashMap<>(jumlahTransaksiPerPelanggan);
        Map<Long, Long> jumlahBaru = new HashMap<>(jumlahTransaksiBaru);

        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return daftarLama.size();
            }

            @Override
            public int getNewListSize() {
                return baru.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return daftarLama.get(oldPos).getId() == baru.get(newPos).getId();
            }

            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                Pelanggan lama = daftarLama.get(oldPos);
                Pelanggan itemBaru = baru.get(newPos);
                return Objects.equals(lama.getNama(), itemBaru.getNama())
                        && Objects.equals(lama.getNoWa(), itemBaru.getNoWa())
                        && Objects.equals(jumlahLama.get(lama.getId()), jumlahBaru.get(itemBaru.getId()));
            }
        });

        daftar.clear();
        daftar.addAll(baru);
        jumlahTransaksiPerPelanggan = jumlahBaru;
        diff.dispatchUpdatesTo(this);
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
        holder.teksInisial.setText(inisial(pelanggan.getNama()));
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

    /** "Budi Santoso" menjadi "BS", "Hendra" menjadi "HE": untuk avatar bulat di daftar pelanggan. */
    static String inisial(String nama) {
        if (nama == null || nama.trim().isEmpty()) {
            return "?";
        }
        String[] kata = nama.trim().split("\\s+");
        String hasil = kata.length >= 2
                ? kata[0].substring(0, 1) + kata[1].substring(0, 1)
                : kata[0].substring(0, Math.min(2, kata[0].length()));
        return hasil.toUpperCase(java.util.Locale.ROOT);
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView teksInisial;
        final TextView teksNama;
        final TextView teksNoWa;
        final TextView teksJumlahTransaksi;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            teksInisial = itemView.findViewById(R.id.teksInisial);
            teksNama = itemView.findViewById(R.id.teksNamaPelanggan);
            teksNoWa = itemView.findViewById(R.id.teksNoWaPelanggan);
            teksJumlahTransaksi = itemView.findViewById(R.id.teksJumlahTransaksi);
        }
    }
}
