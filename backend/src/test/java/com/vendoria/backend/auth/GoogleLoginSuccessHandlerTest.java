package com.vendoria.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import com.vendoria.backend.auth.GoogleUserService.GoogleLoginException;

// Memastikan login Google "menjembatani" ke sesi yang sama dengan login password.
// Unit test penanganan login Google berhasil.
class GoogleLoginSuccessHandlerTest {

	private final GoogleUserService users = mock(GoogleUserService.class);
	private final AccountSecurityService security = mock(AccountSecurityService.class);
	private final GoogleLoginSuccessHandler handler = new GoogleLoginSuccessHandler(users, "http://localhost:5173", security);

	private static OAuth2AuthenticationToken googleAuth() {
		var token = new OidcIdToken("t", Instant.now(), Instant.now().plusSeconds(60),
				Map.of("sub", "S1", "email", "budi@mail.com", "email_verified", true, "name", "Budi"));
		var user = new DefaultOidcUser(List.of(new OidcUserAuthority(token)), token);
		return new OAuth2AuthenticationToken(user, user.getAuthorities(), "google");
	}

	// Sukses: sesi hanya berisi data login aplikasi lalu redirect.
	@Test
	void sukses_sesiBerisiUserIdSajaLaluRedirectKeBeranda() throws Exception {
		Pengguna p = mock(Pengguna.class);
		when(p.getUserId()).thenReturn(42L);
		when(users.findOrCreate("S1", "budi@mail.com", true, "Budi")).thenReturn(p);
		when(security.startLogin(eq(42L), any())).thenAnswer(invocation -> {
			jakarta.servlet.http.HttpServletRequest request = invocation.getArgument(1);
			request.getSession(true).setAttribute(AuthController.SESSION_USER_ID, 42L);
			return AuthDtos.UserResponse.from(p);
		});
		var req = new MockHttpServletRequest();
		req.getSession(true).setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, "konteks-security");
		var res = new MockHttpServletResponse();

		handler.onAuthenticationSuccess(req, res, googleAuth());

		assertEquals(42L, req.getSession().getAttribute(AuthController.SESSION_USER_ID)); // Long, sama seperti login password
		assertNull(req.getSession().getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
		assertEquals("http://localhost:5173/", res.getRedirectedUrl());
	}

	// Akun 2FA diarahkan ke halaman OTP tanpa sesi login.
	@Test
	void akunDenganTwoFactorDiarahkanKeOtpTanpaSesiLogin() throws Exception {
		Pengguna p = mock(Pengguna.class);
		when(p.getUserId()).thenReturn(42L);
		when(users.findOrCreate("S1", "budi@mail.com", true, "Budi")).thenReturn(p);
		when(security.startLogin(eq(42L), any())).thenReturn(new AccountSecurityDtos.OtpResponse(
				true, "budi@mail.com", "login", Instant.now().plusSeconds(600), Instant.now().plusSeconds(60)));
		var request = new MockHttpServletRequest();
		var response = new MockHttpServletResponse();
		handler.onAuthenticationSuccess(request, response, googleAuth());
		assertNull(request.getSession().getAttribute(AuthController.SESSION_USER_ID));
		assertEquals("http://localhost:5173/two-factor-verification", response.getRedirectedUrl());
	}

	// Gagal yang dikenali: sesi dihapus, kembali ke login dengan kode error.
	@Test
	void gagalDiketahui_sesiDihapusDanKembaliKeLoginDenganKode() throws Exception {
		when(users.findOrCreate(any(), any(), anyBoolean(), any())).thenThrow(new GoogleLoginException("akun_google_berbeda"));
		var req = new MockHttpServletRequest();
		var session = (MockHttpSession) req.getSession(true);
		var res = new MockHttpServletResponse();

		handler.onAuthenticationSuccess(req, res, googleAuth());

		assertEquals("http://localhost:5173/login?error=akun_google_berbeda", res.getRedirectedUrl());
		assertTrue(session.isInvalid());
	}

	// Gagal tak terduga: kembali ke login tanpa membocorkan detail.
	@Test
	void gagalTakTerduga_kembaliKeLoginTanpaMembocorkanDetail() throws Exception {
		when(users.findOrCreate(eq("S1"), any(), anyBoolean(), any())).thenThrow(new IllegalStateException("db mati"));
		var res = new MockHttpServletResponse();

		handler.onAuthenticationSuccess(new MockHttpServletRequest(), res, googleAuth());

		assertEquals("http://localhost:5173/login?error=google", res.getRedirectedUrl());
	}
}
