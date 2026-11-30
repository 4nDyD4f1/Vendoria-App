package com.vendoria.backend.auth;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;

// DTO katalog publik.
final class PublicCatalogDtos {
    // Kategori beserta jumlah alat tersedia.
    record Category(String id, String name, long count) {}
    // Satu kartu/detail alat; verified = vendornya lolos KYC.
    record Item(String id, String name, String description, String categoryId, String category,
                String vendor, String city, boolean verified, BigDecimal rating, long reviewCount,
                BigDecimal price, BigDecimal deposit, int stock, String condition, String image) {}
    // Hasil daftar: total = cocok filter, available = seluruh alat tersedia.
    record Listing(List<Item> items, List<Category> categories, List<String> cities,
                   long total, long available, int page, int size) {}
    /** author sudah disamarkan; items = alat aktif pada pesanan yang diulas. */
    record Review(String author, int rating, String comment, Instant at, String items) {}
    // Koordinat dari browser, dan kota vendor terdekat.
    record Coordinates(Double latitude, Double longitude) {}
    record NearbyCity(String city, double distanceKm) {}
}
