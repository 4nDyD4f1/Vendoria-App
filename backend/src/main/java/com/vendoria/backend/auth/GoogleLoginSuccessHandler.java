package com.vendoria.backend.auth;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import com.vendoria.backend.auth.GoogleUserService.GoogleLoginException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Dipanggil Spring Security setelah Google memverifikasi user. Di sini login Google "dijembatani" ke mekanisme
 * sesi yang sudah ada: kita menyimpan user_id di HttpSession (sama seperti POST /api/auth/login), sehingga
 * GET /api/auth/me dan POST /api/auth/logout bekerja tanpa perubahan.
 */
@Component
class GoogleLoginSuccessHandler implements AuthenticationSuccessHandler {

	private static final Logger log = LoggerFactory.getLogger(GoogleLoginSuccessHandler.class);

	private final GoogleUserService users;
	private final String frontendUrl;
	private final AccountSecurityService security;

	GoogleLoginSuccessHandler(GoogleUserService users, @Value("${app.frontend-url}") String frontendUrl,
			AccountSecurityService security) {
		this.users = users;
		this.frontendUrl = frontendUrl;
		this.security = security;
	}

	@Override
	// Dijalankan sekali setiap login Google berhasil.
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException {
		OidcUser google = (OidcUser) authentication.getPrincipal(); // scope "openid" => OidcUser
		HttpSession session = request.getSession(true);
		// Sesi hanya boleh berisi user_id (seperti login password); buang konteks Spring Security (berisi ID token Google).
		session.removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
		try {
			// Cari akun yang cocok atau buat baru.
			Pengguna user = users.findOrCreate(google.getSubject(), google.getEmail(),
					Boolean.TRUE.equals(google.getEmailVerified()), google.getFullName());
			users.perbaruiFoto(user, google.getPicture());
			// Mulai sesi lewat jalur yang sama dengan login password (termasuk 2FA bila aktif).
			Object result = security.startLogin(user.getUserId(), request);
			// Arahkan browser ke halaman OTP atau ke halaman tujuan sesuai peran.
			response.sendRedirect(frontendUrl + (result instanceof AccountSecurityDtos.OtpResponse
					? "/two-factor-verification" : AccountSecurityService.destination(user.getRole())));
		// Kegagalan yang dikenali: kirim kode error ke halaman login.
		} catch (GoogleLoginException e) {
			invalidate(request);
			response.sendRedirect(frontendUrl + "/login?error=" + e.code);
		// Kegagalan tak terduga: catat di log dan tampilkan error umum.
		} catch (RuntimeException e) {
			log.error("Login Google gagal saat menyimpan/mengambil user", e);
			invalidate(request);
			response.sendRedirect(frontendUrl + "/login?error=google");
		}
	}

	// Menghapus sesi setengah jadi bila login gagal.
	private void invalidate(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) session.invalidate();
	}
}
