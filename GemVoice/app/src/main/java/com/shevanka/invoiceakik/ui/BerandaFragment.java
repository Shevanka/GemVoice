package com.shevanka.invoiceakik.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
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
 * Mengikuti desain Figma "02 Beranda": header krem dengan logo, tombol teks Atur Jasa,
 * dan ilustrasi kios; kartu ringkasan pendapatan hari ini; tombol utama + Transaksi Baru;
 * daftar pesanan yang belum diambil (jika ada); dan 5 transaksi terakhir.
 */
public class BerandaFragment extends Fragment {

    private static final int JUMLAH_TERAKHIR = 5;

    private TransaksiDao transaksiDao;
    private TextView teksTotalHariIni;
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
        teksTotalHariIni = view.findViewById(R.id.teksTotalHariIni);
        teksRingkasan = view.findViewById(R.id.teksRingkasan);
        warnaiMerek(view.findViewById(R.id.teksMerek));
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

        teksTotalHariIni.setText(FormatRupiah.rupiah(total));
        teksRingkasan.setText(getString(R.string.ringkasan_hari_ini,
                (int) jumlah, TanggalUtil.tampilHari(hariIni)));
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

    /** "GemVoice": "Gem" coklat tua dan "Voice" hijau giok, seperti logo di desain. */
    private void warnaiMerek(TextView teksMerek) {
        String merek = getString(R.string.app_name);
        SpannableString berwarna = new SpannableString(merek);
        int batas = Math.min(3, merek.length());
        berwarna.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.giok)),
                batas, merek.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        teksMerek.setText(berwarna);
    }

    private void tambahkanBarisTransaksi(LayoutInflater inflater, LinearLayout container, Transaksi t) {
        View baris = inflater.inflate(R.layout.item_transaksi, container, false);
        BarisTransaksiBinder.ikat(baris, t, t.getNamaPelanggan());
        baris.setOnClickListener(v -> DetailInvoiceActivity.buka(requireContext(), t.getId()));
        container.addView(baris);
    }
}
