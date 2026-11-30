package com.vendoria.backend.auth;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

// DTO katalog admin.
final class AdminCatalogDtos {
  /** status: aktif | nonaktif | arsip (nilai kolom item.status). */
  record Item(String id, String name, String vendor, String category, BigDecimal price, int stock, String status, String description) {}
  // Body ubah status alat.
  record StatusChange(@NotBlank @Pattern(regexp="aktif|nonaktif|arsip") String status) {}
}
