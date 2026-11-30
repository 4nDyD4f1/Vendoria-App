package com.vendoria.backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.vendoria.backend.auth.CustomerCartDtos.*;

// Endpoint keranjang customer.
@RestController
@RequestMapping("/api/customer/cart")
class CustomerCartController {
    private final CustomerCartService service;
    // Pembatas request per IP khusus keranjang (terpisah dari milik auth).
    private final AuthThrottle throttle = new AuthThrottle();
    CustomerCartController(CustomerCartService service) { this.service = service; }

    // GET isi keranjang; tidak di-cache karena harga/ketersediaan bisa berubah.
    @GetMapping ResponseEntity<Listing> list(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(id(request)));
    }
    // PUT menambah/mengubah jumlah satu alat.
    @PutMapping("/items/{itemId}") ResponseEntity<Void> put(@PathVariable long itemId, @Valid @RequestBody Quantity input, HttpServletRequest request) {
        mutation(request); service.put(id(request), itemId, input); return ResponseEntity.noContent().build();
    }
    // DELETE menghapus satu alat dari keranjang.
    @DeleteMapping("/items/{itemId}") ResponseEntity<Void> remove(@PathVariable long itemId, HttpServletRequest request) {
        mutation(request); service.remove(id(request), itemId); return ResponseEntity.noContent().build();
    }
    // POST checkout: mengubah isi keranjang menjadi pesanan.
    @PostMapping("/checkout") ResponseEntity<PlacedOrders> checkout(@Valid @RequestBody Checkout input, HttpServletRequest request) {
        mutation(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.checkout(id(request), input));
    }
    // user_id selalu dari sesi, tidak dari input klien.
    private static Long id(HttpServletRequest request) { return AccountSecurityService.userId(request.getSession(false)); }
    // Semua aksi yang mengubah data wajib membawa header khusus (penangkal CSRF) dan kena rate limit.
    private void mutation(HttpServletRequest request) {
        if (!"1".equals(request.getHeader("X-Cart-Request"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Permintaan keranjang tidak valid");
        throttle.checkIp(request.getRemoteAddr());
    }
}
