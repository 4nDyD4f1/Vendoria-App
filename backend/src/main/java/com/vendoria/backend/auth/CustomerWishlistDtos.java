package com.vendoria.backend.auth;

import java.util.List;

// DTO wishlist.
final class CustomerWishlistDtos {
    // item null = alat sudah tidak tersedia di katalog.
    record Entry(String id, String name, PublicCatalogDtos.Item item, boolean available, String savedAt) {}
    // Daftar wishlist dan batas maksimumnya.
    record Listing(String userId, List<Entry> items, int limit) {}
}
