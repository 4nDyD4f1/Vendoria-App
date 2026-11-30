package com.vendoria.backend.auth;

import jakarta.validation.constraints.*;

// DTO alamat acara.
final class AccountAddressDtos {
  // Body tambah/ubah alamat; compact constructor merapikan spasi dan mengubah catatan kosong menjadi null.
  record Input(@NotBlank @Size(max=150) String name, @NotBlank @Size(max=500) String address, @Size(max=500) String note, Boolean primary) {
    Input { name=name==null?null:name.trim(); address=address==null?null:address.trim(); note=note==null||note.isBlank()?null:note.trim(); }
  }
  // Alamat yang dikirim ke frontend; primary = alamat utama.
  record Address(String id, String name, String address, String note, boolean primary) {}
}
