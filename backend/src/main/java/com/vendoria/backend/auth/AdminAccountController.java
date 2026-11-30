package com.vendoria.backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import com.vendoria.backend.auth.AdminAccountDtos.*;

// Endpoint direktori akun customer/vendor untuk admin (hanya baca).
@RestController
@RequestMapping("/api/admin/accounts")
class AdminAccountController {
  private final AdminAccountService service;
  AdminAccountController(AdminAccountService service) { this.service=service; }
  // GET daftar semua akun; GET satu akun (kind = customer|vendor).
  @GetMapping ResponseEntity<Directory> list(HttpServletRequest request) { return response(service.list(id(request))); }
  @GetMapping("/{kind}/{userId}") ResponseEntity<Account> get(@PathVariable String kind,@PathVariable Long userId,HttpServletRequest request) { return response(service.get(id(request),kind,userId)); }
  // Pembantu: user_id dari sesi, dan respons tanpa cache.
  private static Long id(HttpServletRequest request) { return AccountSecurityService.userId(request.getSession(false)); }
  private static <T> ResponseEntity<T> response(T value) { return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(value); }
}
