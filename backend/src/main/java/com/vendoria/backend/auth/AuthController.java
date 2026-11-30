package com.vendoria.backend.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.vendoria.backend.auth.AuthDtos.LoginRequest;
import com.vendoria.backend.auth.AuthDtos.RegisterRequest;
import com.vendoria.backend.auth.AuthDtos.UserResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

// Endpoint autentikasi: daftar, login, cek sesi, logout.
@RestController
@RequestMapping("/api/auth")
class AuthController {

	// Kunci sesi login. Dipakai juga oleh GoogleLoginSuccessHandler agar login Google = sesi yang sama dengan login password.
	static final String SESSION_USER_ID = "user_id";

	private final AuthService service;
	private final AuthThrottle throttle;
	private final AccountSecurityService security;

	AuthController(AuthService service, AuthThrottle throttle, AccountSecurityService security) {
		this.service = service;
		this.throttle = throttle;
		this.security = security;
	}

	// POST /api/auth/register -> membuat akun baru (201). Dibatasi per IP.
	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	UserResponse register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
		throttle.checkIp(http.getRemoteAddr());
		return service.register(req);
	}

	// POST /api/auth/login -> cek kredensial. Tipe balikan Object karena bergantung pada startLogin:
	@PostMapping("/login")
	// akun dengan keamanan tambahan (2FA) bisa mendapat respons tantangan, bukan langsung data user.
	Object login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
		throttle.checkIp(http.getRemoteAddr());
		UserResponse user = service.login(req);
		return security.startLogin(user.userId(), http);
	}

	// GET /api/auth/me -> data user yang sedang login.
	@GetMapping("/me")
	ResponseEntity<UserResponse> me(HttpServletRequest http) {
		// getSession(false): jangan membuat sesi baru hanya untuk mengecek.
		HttpSession session = http.getSession(false);
		// Tolak bila tidak ada sesi atau sesi belum memuat user_id.
		if (session == null || !(session.getAttribute(SESSION_USER_ID) instanceof Long id)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login");
		}
		try {
			return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.me(id).withLoginEvent(loginEvent(session)));
		} catch (ResponseStatusException e) { // user sudah dihapus dari DB
			session.invalidate();
			throw e;
		}
	}

	// A public notice identifier; never expose the authenticated HTTP session ID.
	// Membuat sekali (lalu memakai ulang) penanda acak per sesi login, dipakai frontend untuk mengenali "login baru".
	static String loginEvent(HttpSession session) {
		// synchronized: dua request paralel pada sesi yang sama tidak boleh membuat dua penanda berbeda.
		synchronized (session) {
			if (!(session.getAttribute("login_event") instanceof String)) {
				session.setAttribute("login_event", java.util.UUID.randomUUID().toString());
			}
			return (String) session.getAttribute("login_event");
		}
	}

	// POST /api/auth/logout -> hancurkan sesi (204). Aman dipanggil walau belum login.
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void logout(HttpServletRequest http) {
		HttpSession session = http.getSession(false);
		if (session != null) {
			session.invalidate();
		}
	}
}
