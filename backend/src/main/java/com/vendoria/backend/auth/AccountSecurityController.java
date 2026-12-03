package com.vendoria.backend.auth;

import org.springframework.web.bind.annotation.*;

import com.vendoria.backend.auth.AccountSecurityDtos.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

// Endpoint keamanan akun (sudah login) dan verifikasi login dua langkah.
@RestController
class AccountSecurityController {
	private final AccountSecurityService service;
	private final EmailOtpService otps;
	private final AuthThrottle throttle;

	AccountSecurityController(AccountSecurityService service, EmailOtpService otps, AuthThrottle throttle) {
		this.service = service;
		this.otps = otps;
		this.throttle = throttle;
	}

	// GET status keamanan akun.
	@GetMapping("/api/account/security")
	SecurityResponse get(HttpServletRequest request) { return service.get(request.getSession(false)); }

	// PUT ganti/buat kata sandi.
	@PutMapping("/api/account/security/password")
	Object password(@Valid @RequestBody PasswordRequest body, HttpServletRequest request) {
		return service.password(request.getSession(false), body);
	}

	// POST minta OTP untuk menyalakan/mematikan 2FA.
	@PostMapping("/api/account/security/two-factor")
	OtpResponse configure(@Valid @RequestBody TwoFactorRequest body, HttpServletRequest request) {
		return service.configure(request.getSession(false), body.enabled());
	}

	// GET tantangan OTP yang sedang menunggu.
	@GetMapping("/api/auth/two-factor")
	OtpResponse pending(HttpServletRequest request) { return otps.status(request.getSession(false)); }

	// POST kirim ulang OTP.
	@PostMapping("/api/auth/two-factor/resend")
	OtpResponse resend(HttpServletRequest request) {
		limitAnonymous(request);
		return otps.resend(request.getSession(false));
	}

	// POST verifikasi kode OTP.
	@PostMapping("/api/auth/two-factor/verify")
	VerifiedResponse verify(@Valid @RequestBody OtpRequest body, HttpServletRequest request) {
		limitAnonymous(request);
		return service.verify(request, body.otp());
	}

	// Batas per IP hanya bagi yang belum masuk (OTP login).
	private void limitAnonymous(HttpServletRequest request) {
		if (AccountSecurityService.userId(request.getSession(false)) == null) throttle.checkIp(request.getRemoteAddr());
	}
}
