package com.shevanka.invoiceakik.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.TransaksiDao;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.util.List;

/**
 * Beranda. Versi Minggu 3: ringkasan hari ini, tombol + Transaksi Baru,
 * dan 5 transaksi terakhir yang bisa diklik untuk membuka Detail Invoice.
 * Tombol Atur Jasa dan navigasi bawah ditambahkan di Minggu 5.
 */
public class MainActivity extends AppCompatActivity {

    private static final int JUMLAH_TERAKHIR = 5;

    private TransaksiDao transaksiDao;
    private TextView teksRingkasan;
    private TextView teksKosongHariIni;
    private LinearLayout daftarTerakhir;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        transaksiDao = new TransaksiDao(DatabaseHelper.getInstance(this));
        teksRingkasan = findViewById(R.id.teksRingkasan);
        teksKosongHariIni = findViewById(R.id.teksKosongHariIni);
        daftarTerakhir = findViewById(R.id.daftarTerakhir);

        MaterialButton tombolTransaksiBaru = findViewById(R.id.tombolTransaksiBaru);
        tombolTransaksiBaru.setOnClickListener(
                v -> startActivity(new Intent(this, FormTransaksiActivity.class)));
    }

    @Override
    protected void onResume() {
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

        daftarTerakhir.removeAllViews();
        List<Transaksi> terakhir = transaksiDao.terakhir(JUMLAH_TERAKHIR);
        LayoutInflater inflater = getLayoutInflater();

        if (terakhir.isEmpty()) {
            TextView kosong = (TextView) inflater.inflate(
                    android.R.layout.simple_list_item_1, daftarTerakhir, false);
            kosong.setText(R.string.kosong_riwayat);
            daftarTerakhir.addView(kosong);
            return;
        }

        for (Transaksi t : terakhir) {
            View baris = inflater.inflate(R.layout.item_transaksi, daftarTerakhir, false);
            ((TextView) baris.findViewById(R.id.teksNama)).setText(t.getNamaPelanggan());
            ((TextView) baris.findViewById(R.id.teksKeterangan)).setText(
                    t.getNoInvoice() + " · " + TanggalUtil.tampil(t.getTanggal()));
            ((TextView) baris.findViewById(R.id.teksTotal)).setText(FormatRupiah.rupiah(t.getTotal()));
            baris.setOnClickListener(v -> DetailInvoiceActivity.buka(this, t.getId()));
            daftarTerakhir.addView(baris);
        }
    }
}
