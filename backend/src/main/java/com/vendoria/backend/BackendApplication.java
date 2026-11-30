package com.vendoria.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// Titik masuk aplikasi Spring Boot (auto-configuration + component scan mulai dari paket ini).
@SpringBootApplication
// Mengaktifkan job berkala @Scheduled (mis. pembatalan pesanan tak dibayar dan rekonsiliasi pembayaran).
@EnableScheduling
public class BackendApplication {

	// Menjalankan server dan memuat seluruh bean.
	public static void main(String[] args) {
		SpringApplication.run(BackendApplication.class, args);
	}

}
