package com.shevanka.invoiceakik.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ringkasan data pendapatan bulanan untuk diekspor ke CSV atau PDF. */
public class RekapBulanan {

    private final String namaKios;
    private final String bulanDb;
    private final String namaPeriode;
    private final long totalPendapatan;
    private final long totalBelumLunas;
    private final List<Transaksi> daftarTransaksi;

    public RekapBulanan(String namaKios,
                        String bulanDb,
                        String namaPeriode,
                        long totalPendapatan,
                        List<Transaksi> daftarTransaksi) {
        if (bulanDb == null || namaPeriode == null || daftarTransaksi == null) {
            throw new IllegalArgumentException("Data rekap bulanan wajib lengkap");
        }
        this.namaKios = namaKios == null ? "" : namaKios.trim();
        this.bulanDb = bulanDb;
        this.namaPeriode = namaPeriode;
        this.totalPendapatan = totalPendapatan;
        this.daftarTransaksi = Collections.unmodifiableList(new ArrayList<>(daftarTransaksi));

        long sisa = 0;
        for (Transaksi t : this.daftarTransaksi) {
            sisa += t.getSisaPembayaran();
        }
        this.totalBelumLunas = sisa;
    }

    public String getNamaKios() {
        return namaKios;
    }

    public String getBulanDb() {
        return bulanDb;
    }

    public String getNamaPeriode() {
        return namaPeriode;
    }

    public long getTotalPendapatan() {
        return totalPendapatan;
    }

    public long getTotalBelumLunas() {
        return totalBelumLunas;
    }

    public List<Transaksi> getDaftarTransaksi() {
        return daftarTransaksi;
    }

    public String buatNamaFile(String ekstensi) {
        return "rekap-" + bulanDb + "." + ekstensi;
    }
}
