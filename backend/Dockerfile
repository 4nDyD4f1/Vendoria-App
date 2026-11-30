# --- build ---
# Tahap 1 memakai JDK penuh untuk membangun jar.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
# Salin wrapper dan pom lebih dulu agar unduhan dependensi di-cache selama pom tidak berubah.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sh mvnw -q -B dependency:go-offline
# Baru salin source, bangun jar (test dilewati di sini), lalu pindahkan hasilnya.
COPY src src
RUN sh mvnw -q -B -DskipTests package && mv target/backend-*.jar /app.jar

# --- run ---
# Tahap 2 hanya berisi JRE agar image kecil.
FROM eclipse-temurin:25-jre
# Buat user non-root dan folder data untuk kunci enkripsi KYC.
RUN useradd --system --create-home --uid 10001 vendoria \
 && mkdir -p /data/kyc && chown -R vendoria /data
# Aplikasi tidak berjalan sebagai root.
USER vendoria
WORKDIR /home/vendoria
# Ambil jar dari tahap build.
COPY --from=build /app.jar app.jar
# Port yang dipakai backend (hanya dokumentasi, tidak otomatis dipublikasikan).
EXPOSE 8080
# JAVA_OPTS diatur di docker-compose.yml (batas heap untuk VPS 2 GB)
# "exec" membuat Java menjadi proses utama container sehingga menerima sinyal stop.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
