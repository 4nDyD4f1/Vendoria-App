package com.vendoria.backend.auth;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

// Test penyimpanan foto katalog.
class CatalogPhotoStoreTest {
  private final InMemoryBlobStore blobs=new InMemoryBlobStore();
  // Foto dinormalkan dan tetap terbaca setelah store dibuat ulang.
  @Test void normalizesPhotoAndReadsAfterRestart() throws Exception {
    var store=new CatalogPhotoStore(blobs);
    String id=store.save(KycDocumentStoreTest.image("photo"));
    assertTrue(store.available(id));
    assertEquals(4,ImageIO.read(new ByteArrayInputStream(new CatalogPhotoStore(blobs).read(id))).getWidth());
    store.remove(id); assertEquals(404,assertThrows(ResponseStatusException.class,()->store.read(id)).getStatusCode().value());
  }
  // Menolak berkas samaran, terlalu besar, dan format tak didukung.
  @Test void rejectsDisguisedOversizeAndUnsupportedFiles() throws Exception {
    var store=new CatalogPhotoStore(blobs);
    assertThrows(ResponseStatusException.class,()->store.save(new MockMultipartFile("photo","fake.png","image/png","<script>bad</script>".getBytes(StandardCharsets.UTF_8))));
    assertThrows(ResponseStatusException.class,()->store.save(new MockMultipartFile("photo","large.jpg","image/jpeg",new byte[5*1024*1024+1])));
    assertThrows(ResponseStatusException.class,()->store.save(new MockMultipartFile("photo","photo.svg","image/svg+xml",KycDocumentStoreTest.image("photo").getBytes())));
    assertTrue(blobs.blobs.isEmpty());
  }
  // Path atau URL sembarang tidak bisa dibaca/dihapus.
  @Test void cannotReadOrDeleteArbitraryPathsOrUrls() throws Exception {
    var store=new CatalogPhotoStore(blobs);
    blobs.put(BlobStore.Kind.CATALOG,"outside","outside".getBytes(StandardCharsets.UTF_8));
    for(String locator:new String[]{"catalog://../outside","https://example.test/photo.png","outside"}) {
      assertFalse(store.available(locator)); assertThrows(ResponseStatusException.class,()->store.read(locator)); store.remove(locator);
    }
    assertEquals(1,blobs.blobs.size());
  }
  // Berkas yang hilang menghasilkan 404, bukan error server.
  @Test void missingRemoteFileIsNotFoundNotServerError() {
    var store=new CatalogPhotoStore(blobs);
    var e=assertThrows(ResponseStatusException.class,()->store.read("catalog://"+java.util.UUID.randomUUID()));
    assertEquals(404,e.getStatusCode().value());
  }
}
