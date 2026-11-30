package com.vendoria.backend.auth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.vendoria.backend.TooManyRequestsException;

/**
 * Pembatas percobaan auth, disimpan di memori.
 * - Per IP: maks {@value #IP_MAX} request / menit (jendela tetap).
 * - Per akun (email): {@value #FREE_FAILS} gagal pertama gratis, lalu tunggu 2s, 4s, 8s, ... maks 5 menit.
 *   Akun TIDAK dikunci permanen; penundaan hilang saat login berhasil atau setelah 30 menit tanpa percobaan.
 * shortcut: memori satu instance, hilang saat restart & tidak dibagi antar server; pindah ke Redis/DB bila di-scale.
 */
@Component
class AuthThrottle {

	// Batas request per IP dalam satu jendela waktu, dan panjang jendelanya (1 menit).
	static final int IP_MAX = 20;
	static final long IP_WINDOW_MS = 60_000;
	// Jumlah gagal tanpa hukuman, jeda dasar, jeda maksimum, dan lama kegagalan diingat.
	static final int FREE_FAILS = 2;
	static final long BASE_DELAY_MS = 2_000;
	static final long MAX_DELAY_MS = 300_000;
	static final long FAIL_MEMORY_MS = 30 * 60_000;
	// Bila peta di memori melebihi ukuran ini, entri basi dibersihkan.
	private static final int PURGE_ABOVE = 10_000;

	// Window: awal jendela per IP + jumlah request di dalamnya.
	private record Window(long start, int count) {
	}

	// Fails: jumlah gagal per akun, sampai kapan ditahan, dan waktu gagal terakhir.
	private record Fails(int count, long lockedUntil, long last) {
	}

	// ConcurrentHashMap karena banyak request berjalan paralel.
	private final Map<String, Window> ips = new ConcurrentHashMap<>();
	private final Map<String, Fails> accounts = new ConcurrentHashMap<>();
	private final LongSupplier nowMillis;

	@Autowired
	AuthThrottle() {
		this(System::currentTimeMillis);
	}

	AuthThrottle(LongSupplier nowMillis) { // untuk test dengan jam palsu
		this.nowMillis = nowMillis;
	}

	// Menghitung request per IP; melempar 429 bila melewati batas.
	void checkIp(String ip) {
		long now = nowMillis.getAsLong();
		// compute() bersifat atomik: mulai jendela baru bila belum ada/sudah lewat, selain itu tambah hitungan.
		Window w = ips.compute(ip, (k, old) -> old == null || now - old.start >= IP_WINDOW_MS
				? new Window(now, 1)
				: new Window(old.start, old.count + 1));
		// Cegah peta membengkak tanpa batas.
		if (ips.size() > PURGE_ABOVE) {
			ips.values().removeIf(x -> now - x.start >= IP_WINDOW_MS);
		}
		// Sisa waktu jendela menjadi lama tunggu yang dilaporkan.
		if (w.count > IP_MAX) {
			throw new TooManyRequestsException(seconds(w.start + IP_WINDOW_MS - now));
		}
	}

	/** Panggil sebelum memeriksa password. Percobaan yang ditolak di sini tidak menambah hitungan gagal. */
	void checkAccount(String email) {
		// Akun sedang ditahan -> tolak dengan sisa waktunya.
		Fails f = accounts.get(email);
		long now = nowMillis.getAsLong();
		if (f != null && f.lockedUntil > now) {
			throw new TooManyRequestsException(seconds(f.lockedUntil - now));
		}
	}

	// Mencatat satu kegagalan login dan menghitung jeda berikutnya.
	void recordFailure(String email) {
		long now = nowMillis.getAsLong();
		accounts.compute(email, (k, old) -> {
			// Hitungan mulai lagi dari 1 bila kegagalan terakhir sudah terlalu lama.
			int n = old == null || now - old.last > FAIL_MEMORY_MS ? 1 : old.count + 1;
			// Jeda berlipat dua (shift kiri); eksponen dibatasi 20 agar tidak overflow, hasil dibatasi MAX_DELAY_MS.
			long delay = n <= FREE_FAILS ? 0 : Math.min(BASE_DELAY_MS << Math.min(n - FREE_FAILS - 1, 20), MAX_DELAY_MS);
			return new Fails(n, now + delay, now);
		});
		// Bersihkan entri yang sudah tak ditahan dan sudah basi.
		if (accounts.size() > PURGE_ABOVE) {
			accounts.values().removeIf(x -> x.lockedUntil <= now && now - x.last > FAIL_MEMORY_MS);
		}
	}

	// Login sukses menghapus riwayat gagal.
	void recordSuccess(String email) {
		accounts.remove(email);
	}

	// Milidetik -> detik dibulatkan ke atas, minimal 1.
	private static long seconds(long millis) {
		return Math.max(1, (millis + 999) / 1000);
	}
}
