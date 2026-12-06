package com.shevanka.invoiceakik.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.TransaksiDao;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.List;

/**
 * Layar 1 (PRD bagian 6): Beranda.
 * Menampilkan satu baris ringkasan hari ini, tombol utama + Transaksi Baru,
 * tombol teks Atur Jasa di pojok kanan atas, daftar pesanan yang belum diambil
 * (jika ada), dan 5 transaksi terakhir.
 */
public class BerandaFragment extends Fragment {

    private static final int JUMLAH_TERAKHIR = 5;

    private TransaksiDao transaksiDao;
    private TextView teksRingkasan;
    private TextView teksKosongHariIni;
    private View bagianBelumDiambil;
    private TextView teksJudulBelumDiambil;
    private LinearLayout daftarBelumDiambil;
    private LinearLayout daftarTerakhir;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_beranda, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        transaksiDao = new TransaksiDao(DatabaseHelper.getInstance(requireContext()));
        teksRingkasan = view.findViewById(R.id.teksRingkasan);
        teksKosongHariIni = view.findViewById(R.id.teksKosongHariIni);
        bagianBelumDiambil = view.findViewById(R.id.bagianBelumDiambil);
        teksJudulBelumDiambil = view.findViewById(R.id.teksJudulBelumDiambil);
        daftarBelumDiambil = view.findViewById(R.id.daftarBelumDiambil);
        daftarTerakhir = view.findViewById(R.id.daftarTerakhir);

        MaterialButton tombolAturJasa = view.findViewById(R.id.tombolAturJasa);
        tombolAturJasa.setOnClickListener(
                v -> startActivity(new Intent(requireContext(), KelolaJasaActivity.class)));

        MaterialButton tombolTransaksiBaru = view.findViewById(R.id.tombolTransaksiBaru);
        tombolTransaksiBaru.setOnClickListener(
                v -> startActivity(new Intent(requireContext(), FormTransaksiActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        tampilkanData();
    }

    private void tampilkanData() {
        String hariIni = TanggalUtil.hari(TanggalUtil.sekarang());
        long total = transaksiDao.totalPadaHari(hariIni);
        long jumlah = transaksiDao.jumlahPadaHari(hariIni);

        teksRingkasan.setText(getString(R.string.ringkasan_hari_ini,
                FormatRupiah.rupiah(total), (int) jumlah));
        teksKosongHariIni.setVisibility(jumlah == 0 ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        List<Transaksi> belumDiambil = transaksiDao.belumDiambil();
        daftarBelumDiambil.removeAllViews();
        if (belumDiambil.isEmpty()) {
            bagianBelumDiambil.setVisibility(View.GONE);
        } else {
            bagianBelumDiambil.setVisibility(View.VISIBLE);
            teksJudulBelumDiambil.setText(
                    getString(R.string.judul_pesanan_belum_diambil, belumDiambil.size()));
            for (Transaksi t : belumDiambil) {
                tambahkanBarisTransaksi(inflater, daftarBelumDiambil, t);
            }
        }

        daftarTerakhir.removeAllViews();
        List<Transaksi> terakhir = transaksiDao.terakhir(JUMLAH_TERAKHIR);

        if (terakhir.isEmpty()) {
            TextView kosong = (TextView) inflater.inflate(
                    android.R.layout.simple_list_item_1, daftarTerakhir, false);
            kosong.setText(R.string.kosong_riwayat);
            daftarTerakhir.addView(kosong);
            return;
        }

        for (Transaksi t : terakhir) {
            tambahkanBarisTransaksi(inflater, daftarTerakhir, t);
        }
    }

    private void tambahkanBarisTransaksi(LayoutInflater inflater, LinearLayout container, Transaksi t) {
        View baris = inflater.inflate(R.layout.item_transaksi, container, false);
        ((TextView) baris.findViewById(R.id.teksNama)).setText(t.getNamaPelanggan());
        ((TextView) baris.findViewById(R.id.teksKeterangan)).setText(getString(
                R.string.keterangan_baris_transaksi,
                t.getNoInvoice(),
                TanggalUtil.tampil(t.getTanggal())));
        BarisTransaksiBinder.ikatStatus(baris.findViewById(R.id.teksStatusBaris), t);
        ((TextView) baris.findViewById(R.id.teksTotal)).setText(FormatRupiah.rupiah(t.getTotal()));
        baris.setOnClickListener(v -> DetailInvoiceActivity.buka(requireContext(), t.getId()));
        container.addView(baris);
    }
}
