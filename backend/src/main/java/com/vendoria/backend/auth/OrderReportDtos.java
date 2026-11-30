package com.vendoria.backend.auth;

import java.util.List;
import jakarta.validation.constraints.*;

// DTO laporan pesanan.
final class OrderReportDtos {
    private OrderReportDtos() {}

    // Alat dalam pesanan yang bisa dilaporkan.
    record Item(long itemId, String name, int quantity) {}
    /** reason = alasan jenis ini belum/tidak bisa dipilih; null bila available. */
    record Option(String type, String label, boolean available, String reason) {}
    // Laporan yang sudah ada, dan data form pelaporan.
    record Report(long id, String type, String status, String description, String adminNote) {}
    record Form(long orderId, String code, String vendorName, List<Item> items, List<Option> options, Report report) {}

    // Body laporan; itemId dan units hanya untuk jenis tertentu.
    record Input(@NotBlank @Size(max = 20) String type, @NotBlank @Size(max = 1000) String description,
                 @Positive Long itemId, @Positive Integer units) {
        Input { description = description == null ? null : description.trim(); }
    }
    // Body tanggapan vendor.
    record Response(@NotBlank @Size(max = 1000) String text) {
        Response { text = text == null ? null : text.trim(); }
    }
}
