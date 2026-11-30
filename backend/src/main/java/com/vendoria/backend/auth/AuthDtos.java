package com.vendoria.backend.auth;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Kumpulan DTO (bentuk data request/response JSON) untuk autentikasi dan akun.
final class AuthDtos {

	// Constructor private: kelas ini hanya wadah, tidak untuk diinstansiasi.
	private AuthDtos() {
	}

	// Body pendaftaran; anotasi validasinya dijalankan oleh @Valid di controller.
	record RegisterRequest(
			@NotBlank @Pattern(regexp = "customer|vendor", message = "harus 'customer' atau 'vendor'") String role,
			@NotBlank @Size(max = 120) String nama,
			@NotBlank @Email @Size(max = 255) String email,
			@JsonProperty("no_telp") @NotBlank @Pattern(regexp = "\\+?[0-9]{8,15}", message = "harus 8-15 digit angka, boleh diawali +") String noTelp,
			// batas 72 = batas BCrypt
			@NotBlank @Size(min = 8, max = 72) String password) {
	}

	// Body login; toString disamarkan agar kata sandi tidak bocor ke log.
	record LoginRequest(@NotBlank String email, @NotBlank String password) {
		@Override public String toString() { return "LoginRequest[REDACTED]"; }
	}

	// Body permintaan "lupa kata sandi".
	record ForgotRequest(@NotBlank @Email @Size(max = 255) String email) {
	}

	// Body verifikasi kode OTP 6 digit.
	record VerifyOtpRequest(
			@NotBlank @Email @Size(max = 255) String email,
			@NotBlank @Pattern(regexp = "\\d{6}", message = "harus 6 digit angka") String otp) {
	}

	// Body reset kata sandi memakai token hasil verifikasi OTP.
	record ResetRequest(
			@JsonProperty("reset_token") @NotBlank @Size(max = 100) String resetToken,
			@NotBlank @Size(min = 8, max = 72) String password) {
	}

	// password: wajib saat menambah, kosong (null) saat mengedit = kata sandi tidak diubah
	record AdministratorRequest(
			@NotBlank @Size(max = 120) String nama,
			@NotBlank @Email @Size(max = 255) String email,
			@NotBlank @Pattern(regexp = "Aktif|Nonaktif", message = "harus Aktif atau Nonaktif") String status,
			@Size(max = 2000) String catatan,
			@Size(min = 8, max = 72) String password) {
	}

	// Data administrator yang dikirim ke frontend (tanpa hash kata sandi).
	record AdministratorResponse(
			@JsonProperty("user_id") Long userId,
			String nama,
			String email,
			String status,
			String catatan,
			@JsonProperty("created_at") Instant createdAt) {

		// Konversi entity -> DTO.
		static AdministratorResponse from(Pengguna p) {
			return new AdministratorResponse(p.getUserId(), p.getNama(), p.getEmail(),
					p.getStatusAkun(), p.getCatatanAdmin(), p.getCreatedAt());
		}
	}

	// Respons berisi pesan saja.
	record MessageResponse(String message) {
	}

	// Respons berisi token reset kata sandi.
	record ResetTokenResponse(@JsonProperty("reset_token") String resetToken) {
	}

	// Profil user yang aman dikirim ke frontend.
	record UserResponse(
			@JsonProperty("user_id") Long userId,
			String nama,
			String email,
			@JsonProperty("no_telp") String noTelp,
			String role,
			@JsonProperty("status_verifikasi") String statusVerifikasi,
			@JsonProperty("foto_profil") String fotoProfil,
			@JsonProperty("created_at") Instant createdAt,
			// true bila akun tertaut Google (google_sub terisi): email dikelola Google, tak boleh diubah di sini
			@JsonProperty("akun_google") boolean akunGoogle,
			@JsonProperty("login_event") String loginEvent) {

		// Konversi entity -> DTO; login_event diisi belakangan.
		static UserResponse from(Pengguna p) {
			return new UserResponse(p.getUserId(), p.getNama(), p.getEmail(), p.getNoTelp(), p.getRole(),
					p.getStatusVerifikasi(), p.getFotoProfil(), p.getCreatedAt(),
					p.getGoogleSub() != null, null);
		}

		// Salinan record dengan penanda sesi login (record bersifat immutable).
		UserResponse withLoginEvent(String event) {
			return new UserResponse(userId, nama, email, noTelp, role, statusVerifikasi, fotoProfil, createdAt, akunGoogle, event);
		}
	}
}
