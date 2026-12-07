package com.shevanka.invoiceakik.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.shevanka.invoiceakik.R;

/**
 * Activity utama dengan navigasi bawah 3 menu (PRD bagian 6):
 * Beranda, Pelanggan, dan Pendapatan.
 */
public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_BUKA_BERANDA = "buka_beranda";
    private static final String STATE_TAB_AKTIF = "tab_aktif";

    private BottomNavigationView navigasiBawah;
    @IdRes
    private int tabAktif = R.id.menu_beranda;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Manifest memakai Theme.InvoiceAkik.Splash agar logo tampil selama aplikasi dimuat;
        // setelah siap, ganti ke tema utama sebelum layout dibuat.
        setTheme(R.style.Theme_InvoiceAkik_Utama);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        navigasiBawah = findViewById(R.id.navigasiBawah);
        navigasiBawah.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id != tabAktif || getSupportFragmentManager().findFragmentById(R.id.containerUtama) == null) {
                tampilkanTab(id);
            }
            return true;
        });

        if (savedInstanceState != null) {
            tabAktif = savedInstanceState.getInt(STATE_TAB_AKTIF, R.id.menu_beranda);
        } else {
            tampilkanTab(R.id.menu_beranda);
        }
        navigasiBawah.setSelectedItemId(tabAktif);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_BUKA_BERANDA, false)) {
            navigasiBawah.setSelectedItemId(R.id.menu_beranda);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB_AKTIF, tabAktif);
    }

    private void tampilkanTab(@IdRes int menuId) {
        tabAktif = menuId;
        Fragment fragment;
        if (menuId == R.id.menu_pelanggan) {
            fragment = new PelangganFragment();
        } else if (menuId == R.id.menu_pendapatan) {
            fragment = new PendapatanFragment();
        } else {
            fragment = new BerandaFragment();
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.containerUtama, fragment)
                .commit();
    }
}
