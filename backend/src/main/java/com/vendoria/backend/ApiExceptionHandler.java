package com.vendoria.backend;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

// Bentuk error seragam: {"message": "...", "errors": {"field": "pesan"}} -- hanya pesan yang kita tulis sendiri.
@RestControllerAdvice
// Advice global: setiap exception dari controller mana pun ditangkap di sini lalu diubah jadi respons JSON.
class ApiExceptionHandler {

	// Akun belum lolos KYC -> 403 + kode "KYC_REQUIRED" dan status verifikasi, agar frontend bisa mengarahkan ke halaman KYC.
	@ExceptionHandler(com.vendoria.backend.auth.KycRequiredException.class)
	ResponseEntity<Map<String, Object>> kycRequired(com.vendoria.backend.auth.KycRequiredException e) {
		// noStore: status verifikasi bisa berubah sewaktu-waktu, jadi respons ini tidak boleh di-cache.
		return ResponseEntity.status(HttpStatus.FORBIDDEN).cacheControl(org.springframework.http.CacheControl.noStore())
				.body(Map.of("message", e.getReason(), "code", "KYC_REQUIRED", "status_verifikasi", e.verification()));
	}

	// Berkas unggahan melebihi batas multipart -> 413.
	@ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
	ResponseEntity<Map<String, Object>> uploadTooLarge() {
		return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of("message", "Ukuran unggahan terlalu besar. Maksimal 5 MB per gambar"));
	}

	// Body request rusak / bagian multipart hilang -> 400 dengan pesan generik.
	@ExceptionHandler({org.springframework.web.multipart.support.MissingServletRequestPartException.class,
			org.springframework.http.converter.HttpMessageNotReadableException.class})
	ResponseEntity<Map<String, Object>> malformedBody() {
		return ResponseEntity.badRequest().body(Map.of("message", "Data pengajuan tidak lengkap atau tidak valid"));
	}

	// Error bisnis yang sengaja dilempar service/controller: status HTTP dan pesannya diteruskan apa adanya.
	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<Map<String, Object>> status(ResponseStatusException e) {
		return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", String.valueOf(e.getReason())));
	}

	// Rate limit -> 429; lama tunggu dikirim di header Retry-After sekaligus di body.
	@ExceptionHandler(TooManyRequestsException.class)
	ResponseEntity<Map<String, Object>> tooMany(TooManyRequestsException e) {
		long s = e.getRetryAfterSeconds();
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", String.valueOf(s))
				.body(Map.of("message", "Terlalu banyak percobaan. Coba lagi dalam " + s + " detik",
						"retry_after_seconds", s));
	}

	// Validasi @Valid gagal -> 400 berisi peta {field: pesan}.
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<Map<String, Object>> invalid(MethodArgumentNotValidException e) {
		// LinkedHashMap menjaga urutan field; putIfAbsent hanya menyimpan pesan pertama untuk tiap field.
		Map<String, String> errors = new LinkedHashMap<>();
		// nama field di JSON memakai snake_case (no_telp, reset_token), di Java camelCase
		e.getBindingResult().getFieldErrors().forEach(f -> errors.putIfAbsent(
				f.getField().replace("noTelp", "no_telp").replace("resetToken", "reset_token").replace("namaVendor", "nama_vendor"),
				f.getDefaultMessage()));
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "Data tidak valid", "errors", errors));
	}
}
