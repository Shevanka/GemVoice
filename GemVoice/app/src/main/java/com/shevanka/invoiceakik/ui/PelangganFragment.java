package com.shevanka.invoiceakik.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.PelangganDao;
import com.shevanka.invoiceakik.model.Pelanggan;

import java.util.List;
import java.util.Map;

/**
 * Layar 4 (PRD bagian 6): Daftar pelanggan dengan kolom cari (nama / no WA)
 * dan jumlah transaksi. Klik pelanggan membuka riwayat transaksinya.
 */
public class PelangganFragment extends Fragment {

    private PelangganDao pelangganDao;
    private TextInputEditText inputCari;
    private TextView teksKosong;
    private TextView teksJumlahPelanggan;
    private RecyclerView recyclerView;
    private PelangganAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_pelanggan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        pelangganDao = new PelangganDao(DatabaseHelper.getInstance(requireContext()));
        inputCari = view.findViewById(R.id.inputCariPelanggan);
        teksKosong = view.findViewById(R.id.teksKosongPelanggan);
        teksJumlahPelanggan = view.findViewById(R.id.teksJumlahPelanggan);
        recyclerView = view.findViewById(R.id.daftarPelanggan);

        adapter = new PelangganAdapter(
                pelanggan -> RiwayatPelangganActivity.buka(requireContext(), pelanggan.getId()));
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        inputCari.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Tidak diperlukan.
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Tidak diperlukan.
            }

            @Override
            public void afterTextChanged(Editable s) {
                muatData(s == null ? "" : s.toString());
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        CharSequence teks = inputCari.getText();
        muatData(teks == null ? "" : teks.toString());
    }

    private void muatData(String kataKunci) {
        String kunci = kataKunci == null ? "" : kataKunci.trim();
        long totalPelanggan = pelangganDao.jumlahSemua();
        teksJumlahPelanggan.setText(getString(R.string.jumlah_pelanggan_tersimpan, (int) totalPelanggan));

        if (totalPelanggan == 0) {
            teksKosong.setText(R.string.kosong_pelanggan);
            teksKosong.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            return;
        }

        List<Pelanggan> hasil = pelangganDao.cari(kunci);
        if (hasil.isEmpty()) {
            teksKosong.setText(getString(R.string.kosong_cari_pelanggan, kunci));
            teksKosong.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            return;
        }

        Map<Long, Long> jumlahTransaksi = pelangganDao.semuaJumlahTransaksi();
        adapter.perbaruiData(hasil, jumlahTransaksi);
        teksKosong.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }
}
