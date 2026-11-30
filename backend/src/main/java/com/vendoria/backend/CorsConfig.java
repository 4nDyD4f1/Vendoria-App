package com.vendoria.backend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Konfigurasi CORS: mengizinkan frontend yang beda origin memanggil API ini.
@Configuration
class CorsConfig implements WebMvcConfigurer {

	// Daftar origin yang diizinkan, dibaca dari properti app.cors.allowed-origins.
	private final String[] allowedOrigins;

	CorsConfig(@Value("${app.cors.allowed-origins}") String[] allowedOrigins) {
		this.allowedOrigins = allowedOrigins;
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		// Aturan hanya berlaku untuk path /api/**.
		registry.addMapping("/api/**")
				.allowedOrigins(allowedOrigins)
				// Metode HTTP yang diterima; OPTIONS dibutuhkan untuk preflight browser.
				.allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
				.allowCredentials(true); // cookie sesi; origin harus eksplisit (bukan "*")
	}
}
