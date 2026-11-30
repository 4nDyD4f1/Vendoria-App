package com.vendoria.backend.auth;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.vendoria.backend.auth.AuthDtos.LoginRequest;
import com.vendoria.backend.auth.AuthDtos.RegisterRequest;
import com.vendoria.backend.auth.AuthDtos.UserResponse;

// Logika pendaftaran dan login email + kata sandi.
@Service
class AuthService {

	private final PenggunaRepository repo;
	// BCrypt: hash kata sandi lambat dan ber-salt.
	private final PasswordEncoder encoder = new BCryptPasswordEncoder();
	// dipakai saat email tak ditemukan, agar waktu respons login tidak membocorkan email mana yang terdaftar
	private final String dummyHash = encoder.encode("timing-equalizer");

	private final AuthThrottle throttle;

	AuthService(PenggunaRepository repo, AuthThrottle throttle) {
		this.repo = repo;
		this.throttle = throttle;
	}

	// Mendaftarkan akun baru.
	UserResponse register(RegisterRequest req) {
		// Email dinormalkan agar "A@x.com" dan "a@x.com" dianggap akun yang sama.
		String email = normalize(req.email());
		// Cek awal duplikat email supaya pesan errornya jelas.
		if (repo.findByEmail(email).isPresent()) {
			throw emailTerpakai();
		}
		// Kata sandi hanya disimpan dalam bentuk hash.
		Pengguna p = new Pengguna(req.nama().trim(), email, req.noTelp(), encoder.encode(req.password()), req.role());
		try {
			return UserResponse.from(repo.saveAndFlush(p));
		} catch (DataIntegrityViolationException e) { // dua pendaftar bersamaan dengan email sama
			throw emailTerpakai();
		}
	}

	// Memverifikasi kredensial dan mengembalikan data user.
	UserResponse login(LoginRequest req) {
		String email = normalize(req.email());
		throttle.checkAccount(email); // sama untuk email yang tak terdaftar, agar tak bisa dipakai menebak email
		// Bila email tak ada, p = null dan tetap dibandingkan dengan dummyHash di baris berikutnya.
		Pengguna p = repo.findByEmail(email).orElse(null);
		boolean cocok = encoder.matches(req.password(), p == null ? dummyHash : p.getPasswordHash());
		// Pesan sama untuk "email tak ada" dan "sandi salah".
		if (p == null || !cocok) {
			// Kegagalan dihitung per email untuk progressive delay.
			throttle.recordFailure(email);
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email atau kata sandi salah");
		}
		// Login berhasil: hitungan kegagalan direset.
		throttle.recordSuccess(email);
		if (!Pengguna.AKTIF.equals(p.getStatusAkun())) { // dicek setelah kata sandi benar: tak membocorkan email terdaftar
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Akun dinonaktifkan. Hubungi administrator");
		}
		// Akun lama yang belum punya tanda "sandi pernah dibuat" ditandai sekarang, karena sandinya terbukti ada.
		if (p.getPasswordDibuat() == null) repo.confirmPasswordExists(p.getUserId(), p.getPasswordHash());
		return UserResponse.from(p);
	}

	// Mengambil profil berdasarkan user_id dari sesi; 401 bila akunnya sudah tidak ada.
	UserResponse me(Long userId) {
		return repo.findById(userId).map(UserResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesi tidak valid"));
	}

	// Bentuk baku email: tanpa spasi tepi dan huruf kecil (Locale.ROOT agar tak terpengaruh bahasa sistem).
	static String normalize(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static ResponseStatusException emailTerpakai() {
		return new ResponseStatusException(HttpStatus.CONFLICT, "Email sudah terdaftar");
	}
}
