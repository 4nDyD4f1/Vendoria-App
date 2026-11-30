package com.vendoria.backend.auth;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.vendoria.backend.auth.AdminClaimDtos.*;

// Endpoint klaim untuk admin.
@RestController
@RequestMapping("/api/admin/claims")
class AdminClaimController {
  private final AdminClaimService service;
  private final AuthThrottle throttle=new AuthThrottle();
  AdminClaimController(AdminClaimService service) { this.service=service; }
  // GET daftar klaim.
  @GetMapping ResponseEntity<List<Claim>> list(HttpServletRequest request) { return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(id(request))); }
  // POST keputusan setuju/tolak; wajib header penangkal CSRF dan kena rate limit.
  @PostMapping("/{id}/decision") ResponseEntity<Claim> decide(@PathVariable Long id,@Valid @RequestBody Decision decision,HttpServletRequest request) {
    if(!"1".equals(request.getHeader("X-Admin-Claims"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Permintaan klaim tidak valid");
    throttle.checkIp(request.getRemoteAddr());
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.decide(id(request),id,decision));
  }
  // user_id dari sesi.
  private static Long id(HttpServletRequest request) { return AccountSecurityService.userId(request.getSession(false)); }
}
