package com.vendoria.backend.auth;

import java.util.List;

// DTO pencarian vendor.
final class VendorSearchDtos {
    private VendorSearchDtos() {}
    record Vendor(String id, String name) {}
    // Satu hasil: jenis, judul, status, dan path halaman tujuan.
    record Item(String id, String kind, String label, String title, String subtitle, String status, String path) {}
    record Listing(Vendor vendor, List<Item> items, long total, int page, int size) {}
}
