package com.shevanka.invoiceakik.model;

/**
 * Kelas induk semua data yang disimpan di database.
 * Abstraction: kelas ini hanya menetapkan bahwa setiap entitas punya id
 * dan bisa memeriksa dirinya sendiri lewat isValid(); cara memeriksanya
 * ditulis di masing-masing kelas turunan (polymorphism).
 */
public abstract class Entitas {

    private long id;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        if (id < 0) {
            throw new IllegalArgumentException("Id tidak boleh negatif");
        }
        this.id = id;
    }

    /** true jika entitas belum pernah disimpan ke database. */
    public boolean isBaru() {
        return id == 0;
    }

    public abstract boolean isValid();
}
