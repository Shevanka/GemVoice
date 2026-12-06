package com.shevanka.invoiceakik.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.database.DatabaseHelper;
import com.shevanka.invoiceakik.database.ProfilKiosStore;
import com.shevanka.invoiceakik.database.TransaksiDao;
import com.shevanka.invoiceakik.model.RekapBulanan;
import com.shevanka.invoiceakik.model.Transaksi;
import com.shevanka.invoiceakik.service.CsvRekapExporter;
import com.shevanka.invoiceakik.service.PdfRekapExporter;
import com.shevanka.invoiceakik.service.PenyeksporRekap;
import com.shevanka.invoiceakik.util.FormatRupiah;
import com.shevanka.invoiceakik.util.TanggalUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Layar 5 (PRD bagian 6): Rekap pendapatan harian dan bulanan.
 * Pada mode Bulanan juga menampilkan grafik pendapatan 6 bulan terakhir
 * serta ekspor rekap bulanan ke CSV atau PDF (polymorphism PenyeksporRekap).
 */
public class PendapatanFragment extends Fragment {

    private static final String STATE_MODE_BULANAN = "mode_bulanan";
    private static final String STATE_HARI_TERPILIH = "hari_terpilih";
    private static final String STATE_BULAN_TERPILIH = "bulan_terpilih";
    private static final int JUMLAH_BULAN_GRAFIK = 6;

    private TransaksiDao transaksiDao;

    private MaterialButtonToggleGroup grupModePeriode;
    private MaterialButton tombolPilihPeriode;
    private MaterialButton tombolKembaliSekarang;
    private TextView teksNamaPeriode;
    private TextView teksTotalPendapatan;
    private TextView teksJumlahTransaksiPeriode;
    private View bagianBulananEkstra;
    private GrafikPendapatanView grafikPendapatan;
    private TextView teksKosongPendapatan;
    private LinearLayout daftarTransaksiPeriode;

    private boolean modeBulanan;
    private String hariTerpilih;
    private String bulanTerpilih;

    private final ActivityResultLauncher<String> launcherEksporCsv =
            registerForActivityResult(
                    new ActivityResultContracts.CreateDocument("text/csv"),
                    uri -> jalankanEkspor(uri, new CsvRekapExporter()));

    private final ActivityResultLauncher<String> launcherEksporPdf =
            registerForActivityResult(
                    new ActivityResultContracts.CreateDocument("application/pdf"),
                    uri -> jalankanEkspor(uri, new PdfRekapExporter()));

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_pendapatan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        transaksiDao = new TransaksiDao(DatabaseHelper.getInstance(requireContext()));

        String sekarang = TanggalUtil.sekarang();
        if (savedInstanceState != null) {
            modeBulanan = savedInstanceState.getBoolean(STATE_MODE_BULANAN, false);
            hariTerpilih = savedInstanceState.getString(STATE_HARI_TERPILIH, TanggalUtil.hari(sekarang));
            bulanTerpilih = savedInstanceState.getString(STATE_BULAN_TERPILIH, TanggalUtil.bulan(sekarang));
        } else {
            modeBulanan = false;
            hariTerpilih = TanggalUtil.hari(sekarang);
            bulanTerpilih = TanggalUtil.bulan(sekarang);
        }

        grupModePeriode = view.findViewById(R.id.grupModePeriode);
        MaterialButton tombolSebelumnya = view.findViewById(R.id.tombolPeriodeSebelumnya);
        tombolPilihPeriode = view.findViewById(R.id.tombolPilihPeriode);
        MaterialButton tombolBerikutnya = view.findViewById(R.id.tombolPeriodeBerikutnya);
        tombolKembaliSekarang = view.findViewById(R.id.tombolKembaliPeriodeSekarang);
        teksNamaPeriode = view.findViewById(R.id.teksNamaPeriode);
        teksTotalPendapatan = view.findViewById(R.id.teksTotalPendapatan);
        teksJumlahTransaksiPeriode = view.findViewById(R.id.teksJumlahTransaksiPeriode);
        bagianBulananEkstra = view.findViewById(R.id.bagianBulananEkstra);
        grafikPendapatan = view.findViewById(R.id.grafikPendapatan);
        MaterialButton tombolEksporCsv = view.findViewById(R.id.tombolEksporCsv);
        MaterialButton tombolEksporPdf = view.findViewById(R.id.tombolEksporPdf);
        teksKosongPendapatan = view.findViewById(R.id.teksKosongPendapatan);
        daftarTransaksiPeriode = view.findViewById(R.id.daftarTransaksiPeriode);

        grupModePeriode.check(modeBulanan ? R.id.tombolModeBulan : R.id.tombolModeHari);
        grupModePeriode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            modeBulanan = (checkedId == R.id.tombolModeBulan);
            tampilkanData();
        });

        tombolSebelumnya.setOnClickListener(v -> geserPeriode(-1));
        tombolBerikutnya.setOnClickListener(v -> geserPeriode(1));
        tombolPilihPeriode.setOnClickListener(v -> {
            if (modeBulanan) {
                tampilkanDialogPilihBulan();
            } else {
                tampilkanDialogPilihTanggal();
            }
        });

        tombolKembaliSekarang.setOnClickListener(v -> {
            String kini = TanggalUtil.sekarang();
            if (modeBulanan) {
                bulanTerpilih = TanggalUtil.bulan(kini);
            } else {
                hariTerpilih = TanggalUtil.hari(kini);
            }
            tampilkanData();
        });

        tombolEksporCsv.setOnClickListener(v ->
                launcherEksporCsv.launch(buatRekapBulanan().buatNamaFile("csv")));
        tombolEksporPdf.setOnClickListener(v ->
                launcherEksporPdf.launch(buatRekapBulanan().buatNamaFile("pdf")));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_MODE_BULANAN, modeBulanan);
        outState.putString(STATE_HARI_TERPILIH, hariTerpilih);
        outState.putString(STATE_BULAN_TERPILIH, bulanTerpilih);
    }

    @Override
    public void onResume() {
        super.onResume();
        tampilkanData();
    }

    private void geserPeriode(int selisih) {
        if (modeBulanan) {
            bulanTerpilih = TanggalUtil.geserBulan(bulanTerpilih, selisih);
        } else {
            hariTerpilih = TanggalUtil.geserHari(hariTerpilih, selisih);
        }
        tampilkanData();
    }

    private void tampilkanData() {
        String kini = TanggalUtil.sekarang();
        String namaPeriode;
        long total;
        List<Transaksi> daftar;

        if (modeBulanan) {
            namaPeriode = TanggalUtil.tampilBulan(bulanTerpilih);
            total = transaksiDao.totalPadaBulan(bulanTerpilih);
            daftar = transaksiDao.padaBulan(bulanTerpilih);

            boolean bukanBulanIni = !bulanTerpilih.equals(TanggalUtil.bulan(kini));
            tombolKembaliSekarang.setText(R.string.tombol_kembali_bulan_ini);
            tombolKembaliSekarang.setVisibility(bukanBulanIni ? View.VISIBLE : View.GONE);

            bagianBulananEkstra.setVisibility(View.VISIBLE);
            perbaruiGrafikEnamBulan();
        } else {
            namaPeriode = TanggalUtil.tampilHari(hariTerpilih);
            total = transaksiDao.totalPadaHari(hariTerpilih);
            daftar = transaksiDao.padaHari(hariTerpilih);

            boolean bukanHariIni = !hariTerpilih.equals(TanggalUtil.hari(kini));
            tombolKembaliSekarang.setText(R.string.tombol_kembali_hari_ini);
            tombolKembaliSekarang.setVisibility(bukanHariIni ? View.VISIBLE : View.GONE);

            bagianBulananEkstra.setVisibility(View.GONE);
        }

        tombolPilihPeriode.setText(namaPeriode);
        teksNamaPeriode.setText(namaPeriode);
        teksTotalPendapatan.setText(FormatRupiah.rupiah(total));

        long totalBelumLunas = 0;
        for (Transaksi t : daftar) {
            totalBelumLunas += t.getSisaPembayaran();
        }
        if (totalBelumLunas > 0) {
            teksJumlahTransaksiPeriode.setText(getString(
                    R.string.ringkasan_periode_dengan_sisa,
                    daftar.size(),
                    FormatRupiah.rupiah(totalBelumLunas)));
        } else {
            teksJumlahTransaksiPeriode.setText(getString(R.string.jumlah_transaksi, daftar.size()));
        }

        daftarTransaksiPeriode.removeAllViews();
        if (daftar.isEmpty()) {
            teksKosongPendapatan.setText(getString(R.string.kosong_pendapatan, namaPeriode));
            teksKosongPendapatan.setVisibility(View.VISIBLE);
            return;
        }

        teksKosongPendapatan.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Transaksi t : daftar) {
            View baris = inflater.inflate(R.layout.item_transaksi, daftarTransaksiPeriode, false);
            ((TextView) baris.findViewById(R.id.teksNama)).setText(t.getNamaPelanggan());
            ((TextView) baris.findViewById(R.id.teksKeterangan)).setText(getString(
                    R.string.keterangan_baris_transaksi,
                    t.getNoInvoice(),
                    TanggalUtil.tampil(t.getTanggal())));
            BarisTransaksiBinder.ikatStatus(baris.findViewById(R.id.teksStatusBaris), t);
            ((TextView) baris.findViewById(R.id.teksTotal)).setText(
                    FormatRupiah.rupiah(t.getTotal()));
            baris.setOnClickListener(v -> DetailInvoiceActivity.buka(requireContext(), t.getId()));
            daftarTransaksiPeriode.addView(baris);
        }
    }

    private void perbaruiGrafikEnamBulan() {
        List<String> enamBulan = TanggalUtil.daftarBulanMundur(bulanTerpilih, JUMLAH_BULAN_GRAFIK);
        Map<String, Long> totalMap = transaksiDao.totalPerBulan(
                enamBulan.get(0), enamBulan.get(enamBulan.size() - 1));

        List<GrafikPendapatanView.Batang> batangList = new ArrayList<>();
        for (String bulan : enamBulan) {
            Long total = totalMap.get(bulan);
            batangList.add(new GrafikPendapatanView.Batang(
                    TanggalUtil.tampilBulanSingkat(bulan),
                    total == null ? 0L : total,
                    bulan.equals(bulanTerpilih)));
        }
        grafikPendapatan.setData(batangList);
    }

    private RekapBulanan buatRekapBulanan() {
        String namaPeriode = TanggalUtil.tampilBulan(bulanTerpilih);
        long total = transaksiDao.totalPadaBulan(bulanTerpilih);
        List<Transaksi> daftar = transaksiDao.padaBulan(bulanTerpilih);
        String namaKios = new ProfilKiosStore(requireContext()).muat().getNamaKios();
        return new RekapBulanan(
                namaKios,
                bulanTerpilih,
                namaPeriode,
                total,
                daftar);
    }

    /** Polymorphism: memakai kontrak PenyeksporRekap tanpa peduli CSV atau PDF. */
    private void jalankanEkspor(@Nullable Uri uri, PenyeksporRekap penyekspor) {
        if (uri == null || !isAdded()) {
            return;
        }
        try (OutputStream out = requireContext().getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("Tidak dapat membuka file tujuan");
            }
            penyekspor.ekspor(out, buatRekapBulanan());
            Snackbar.make(requireView(), R.string.snackbar_ekspor_berhasil, Snackbar.LENGTH_SHORT)
                    .show();
        } catch (IOException e) {
            Snackbar.make(requireView(), R.string.snackbar_ekspor_gagal, Snackbar.LENGTH_LONG)
                    .show();
        }
    }

    private void tampilkanDialogPilihTanggal() {
        int tahun = TanggalUtil.tahunDari(hariTerpilih);
        int bulanZeroBased = TanggalUtil.bulanKeDari(hariTerpilih) - 1;
        int hari = TanggalUtil.hariKeDari(hariTerpilih);

        new DatePickerDialog(requireContext(), (picker, y, m, d) -> {
            hariTerpilih = TanggalUtil.formatHari(y, m + 1, d);
            tampilkanData();
        }, tahun, bulanZeroBased, hari).show();
    }

    private void tampilkanDialogPilihBulan() {
        Context context = requireContext();
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_pilih_bulan, null);
        TextView teksTahun = dialogView.findViewById(R.id.teksTahunDialog);
        MaterialButton tombolTahunSebelumnya = dialogView.findViewById(R.id.tombolTahunSebelumnya);
        MaterialButton tombolTahunBerikutnya = dialogView.findViewById(R.id.tombolTahunBerikutnya);
        LinearLayout containerBulan = dialogView.findViewById(R.id.daftarTombolBulan);

        final int[] tahunAktif = {TanggalUtil.tahunDari(bulanTerpilih)};
        int tahunTerpilihSaatIni = TanggalUtil.tahunDari(bulanTerpilih);
        int bulanTerpilihSaatIni = TanggalUtil.bulanKeDari(bulanTerpilih);
        String[] namaBulan = TanggalUtil.daftarNamaBulan();

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.judul_pilih_bulan)
                .setView(dialogView)
                .setNegativeButton(R.string.tombol_batal, null)
                .create();

        Runnable renderBulan = () -> {
            teksTahun.setText(String.valueOf(tahunAktif[0]));
            containerBulan.removeAllViews();

            int jarak = dpKePx(context, 4);
            for (int baris = 0; baris < 6; baris++) {
                LinearLayout row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                for (int kolom = 0; kolom < 2; kolom++) {
                    int indeks = baris * 2 + kolom;
                    int nomorBulan = indeks + 1;
                    boolean sedangDipilih = (tahunAktif[0] == tahunTerpilihSaatIni
                            && nomorBulan == bulanTerpilihSaatIni);

                    MaterialButton tombol = new MaterialButton(
                            context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
                    tombol.setText(namaBulan[indeks]);
                    tombol.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                    tombol.setMinHeight(dpKePx(context, 48));
                    tombol.setMaxLines(2);
                    int padH = dpKePx(context, 8);
                    tombol.setPadding(padH, tombol.getPaddingTop(), padH, tombol.getPaddingBottom());
                    if (sedangDipilih) {
                        tombol.setBackgroundTintList(
                                ContextCompat.getColorStateList(context, R.color.giok_muda));
                        tombol.setTextColor(ContextCompat.getColor(context, R.color.giok_gelap));
                    }

                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    lp.setMargins(jarak, jarak, jarak, jarak);
                    tombol.setLayoutParams(lp);

                    tombol.setOnClickListener(v -> {
                        bulanTerpilih = TanggalUtil.formatBulan(tahunAktif[0], nomorBulan);
                        dialog.dismiss();
                        tampilkanData();
                    });
                    row.addView(tombol);
                }
                containerBulan.addView(row);
            }
        };

        tombolTahunSebelumnya.setOnClickListener(v -> {
            tahunAktif[0]--;
            renderBulan.run();
        });
        tombolTahunBerikutnya.setOnClickListener(v -> {
            tahunAktif[0]++;
            renderBulan.run();
        });

        renderBulan.run();
        dialog.show();
    }

    private static int dpKePx(Context context, int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics()));
    }
}
