package com.vendoria.backend.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;
import com.vendoria.backend.TooManyRequestsException;
import com.vendoria.backend.auth.EmailOtpService.Purpose;

// Unit test OTP keamanan akun.
class EmailOtpServiceTest {
	private final AtomicLong now = new AtomicLong(1_000_000);
	private final ResendMailer mailer = mock(ResendMailer.class);
	private final EmailOtpService service = new EmailOtpService(mailer, now::get);
	private final MockHttpSession session = new MockHttpSession();
	private final Pengguna user = mock(Pengguna.class);

	EmailOtpServiceTest() {
		when(user.getUserId()).thenReturn(7L);
		when(user.getEmail()).thenReturn("otp@example.test");
		when(user.getPasswordHash()).thenReturn("hash");
	}

	private String code() {
		var captor = ArgumentCaptor.forClass(String.class);
		verify(mailer, atLeastOnce()).sendSecurityOtp(eq("otp@example.test"), captor.capture(), anyString(), anyString());
		return captor.getValue();
	}

	// OTP 6 digit, terikat sesi dan tujuan, sekali pakai.
	@Test
	void sixDigitOtpIsSessionBoundSingleUseAndPurposeBound() {
		var response = service.start(session, user, Purpose.LOGIN, null);
		assertTrue(code().matches("[0-9]{6}"));
		assertEquals("login", response.purpose());
		assertThrows(ResponseStatusException.class, () -> service.verify(new MockHttpSession(), code()));
		var proof = service.verify(session, code());
		assertEquals(7L, proof.userId());
		assertEquals(Purpose.LOGIN, proof.purpose());
		assertThrows(ResponseStatusException.class, () -> service.verify(session, code()));
	}

	// Kedaluwarsa setelah 10 menit.
	@Test
	void expiresAfterTenMinutes() {
		service.start(session, user, Purpose.LOGIN, null);
		now.addAndGet(EmailOtpService.TTL_MS);
		assertThrows(ResponseStatusException.class, () -> service.verify(session, code()));
		assertThrows(ResponseStatusException.class, () -> service.resend(session));
	}

	// Kirim ulang tidak mereset hitungan percobaan maupun masa berlaku.
	@Test
	void attemptsAndExpiryDoNotResetOnResend() {
		var initial = service.start(session, user, Purpose.LOGIN, null);
		String wrong = code().equals("000000") ? "111111" : "000000";
		for (int i = 0; i < 4; i++) assertThrows(ResponseStatusException.class, () -> service.verify(session, wrong));
		assertThrows(TooManyRequestsException.class, () -> service.resend(session));
		now.addAndGet(EmailOtpService.COOLDOWN_MS);
		assertEquals(initial.expiresAt(), service.resend(session).expiresAt());
		String lastWrong = code().equals("000000") ? "111111" : "000000";
		assertThrows(ResponseStatusException.class, () -> service.verify(session, lastWrong));
		assertThrows(ResponseStatusException.class, () -> service.verify(session, code()));
	}

	// Batas kirim berlaku per akun lintas sesi dan tujuan.
	@Test
	void sendLimitIsPerAccountAcrossSessionsAndPurposes() {
		for (int i = 0; i < 5; i++) {
			service.start(new MockHttpSession(), user, Purpose.LOGIN, null);
			now.addAndGet(EmailOtpService.COOLDOWN_MS);
		}
		assertThrows(TooManyRequestsException.class, () -> service.start(new MockHttpSession(), user, Purpose.LOGIN, null));
		// Kuota login yang habis tidak menahan aksi di halaman Keamanan.
		assertDoesNotThrow(() -> service.start(new MockHttpSession(), user, Purpose.ENABLE, null));
	}

	// Aksi halaman Keamanan: tanpa jeda dan tanpa kuota, serta tidak memakan kuota login.
	@Test
	void securityPageOtpHasNoSendLimit() {
		for (Purpose purpose : new Purpose[] {Purpose.PASSWORD, Purpose.ENABLE, Purpose.DISABLE}) {
			for (int i = 0; i < 10; i++) service.start(session, user, purpose, null);
			var response = assertDoesNotThrow(() -> service.resend(session));
			assertEquals(java.time.Instant.ofEpochMilli(now.get()), response.resendAfter());
		}
		assertDoesNotThrow(() -> service.start(new MockHttpSession(), user, Purpose.LOGIN, null));
	}

	// Gagal kirim tidak membuat tantangan dan tidak menahan percobaan ulang.
	@Test
	void failedDeliveryDoesNotCreateChallengeOrLockOutRetry() {
		doThrow(new IllegalStateException("test delivery failure")).doNothing()
				.when(mailer).sendSecurityOtp(any(), any(), any(), any());
		assertThrows(IllegalStateException.class, () -> service.start(session, user, Purpose.LOGIN, null));
		assertThrows(ResponseStatusException.class, () -> service.status(session));
		assertDoesNotThrow(() -> service.start(session, user, Purpose.LOGIN, null));
	}
}
