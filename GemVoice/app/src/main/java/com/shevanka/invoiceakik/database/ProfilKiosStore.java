package com.shevanka.invoiceakik.database;

import android.content.Context;
import android.content.SharedPreferences;

import com.shevanka.invoiceakik.R;
import com.shevanka.invoiceakik.model.ProfilKios;

/** Menyimpan nama dan alamat kios di SharedPreferences agar bisa diubah langsung di HP. */
public class ProfilKiosStore {

    private static final String NAMA_PREF = "profil_kios";
    private static final String KUNCI_NAMA = "nama_kios";
    private static final String KUNCI_ALAMAT = "alamat_kios";

    private final Context appContext;
    private final SharedPreferences prefs;

    public ProfilKiosStore(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(NAMA_PREF, Context.MODE_PRIVATE);
    }

    public ProfilKios muat() {
        String namaDefault = appContext.getString(R.string.nama_kios);
        String alamatDefault = appContext.getString(R.string.alamat_kios);

        String nama = prefs.getString(KUNCI_NAMA, namaDefault);
        if (nama == null || nama.trim().isEmpty()) {
            nama = namaDefault;
        }
        String alamat = prefs.getString(KUNCI_ALAMAT, alamatDefault);
        return new ProfilKios(nama, alamat);
    }

    public void simpan(ProfilKios profil) {
        if (profil == null) {
            throw new IllegalArgumentException("Profil kios tidak boleh kosong");
        }
        prefs.edit()
                .putString(KUNCI_NAMA, profil.getNamaKios())
                .putString(KUNCI_ALAMAT, profil.getAlamatKios())
                .apply();
    }
}
