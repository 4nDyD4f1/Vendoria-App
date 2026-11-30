package com.vendoria.backend.auth;

import java.util.List;
import jakarta.validation.constraints.*;

// DTO notifikasi customer.
final class CustomerNotificationDtos {
    // Satu notifikasi.
    record Notification(String id, String kind, String title, String body, String createdAt, boolean read) {}
    // Daftar notifikasi + jumlah belum dibaca dan total.
    record Listing(List<Notification> items, long unread, long total) {}
    // Daftar id notifikasi; pola c:<jenis>:<nomor>:<tahap> sesuai kunci di CustomerNotificationService.
    record Ids(@NotEmpty @Size(max=100) List<@NotBlank @Size(max=40)
        @Pattern(regexp="c:[okprc]:[0-9]{1,19}:[a-z]{1,10}") String> ids) {}
}
