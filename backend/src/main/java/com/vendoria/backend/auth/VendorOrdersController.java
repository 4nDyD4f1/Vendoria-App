package com.vendoria.backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.vendoria.backend.auth.VendorOrdersDtos.*;

// Endpoint pengelolaan pesanan masuk dari sisi vendor.
@RestController
@RequestMapping("/api/vendor/orders")
class VendorOrdersController {
	private final VendorOrdersService service;
	private final AuthThrottle throttle = new AuthThrottle();

	VendorOrdersController(VendorOrdersService service) {
		this.service = service;
	}

	// GET daftar pesanan dengan filter, pencarian, dan halaman.
	@GetMapping
	ResponseEntity<Listing> list(
			@RequestParam(defaultValue = "semua") String status,
			@RequestParam(defaultValue = "") String q,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "10") int size,
			HttpServletRequest request) {
		return noStore(service.list(id(request), status, q, page, size));
	}

	// POST membuat profil vendor bila belum ada.
	@PostMapping("/setup")
	ResponseEntity<Listing> setup(@Valid @RequestBody Setup input, HttpServletRequest request) {
		mutation(request);
		return noStore(service.setup(id(request), input));
	}

	// GET detail satu pesanan.
	@GetMapping("/{orderId}")
	ResponseEntity<Detail> detail(@PathVariable Long orderId, HttpServletRequest request) {
		return noStore(service.get(id(request), orderId));
	}

	// POST aksi pada pesanan (proses ke status berikut atau batalkan).
	@PostMapping("/{orderId}/action")
	ResponseEntity<Detail> action(
			@PathVariable Long orderId,
			@Valid @RequestBody ActionRequest input,
			HttpServletRequest request) {
		mutation(request);
		return noStore(service.action(id(request), orderId, input));
	}

	// user_id dari sesi.
	private static Long id(HttpServletRequest request) {
		return AccountSecurityService.userId(request.getSession(false));
	}

	// Header penangkal CSRF + rate limit untuk aksi tulis.
	private void mutation(HttpServletRequest request) {
		if (!"1".equals(request.getHeader("X-Vendor-Orders"))) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Permintaan pesanan tidak valid");
		}
		throttle.checkIp(request.getRemoteAddr());
	}

	private static <T> ResponseEntity<T> noStore(T value) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(value);
	}
}
