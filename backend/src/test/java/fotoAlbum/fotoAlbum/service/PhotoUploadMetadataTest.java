package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.model.Album;
import fotoAlbum.fotoAlbum.model.AppUser;
import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.repository.AlbumRepository;
import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import fotoAlbum.fotoAlbum.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:photo_metadata;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false", "app.trash.cleanup-delay-ms=86400000"
})
@Transactional
class PhotoUploadMetadataTest {
    private static final LocalDateTime CAPTURE_DATE = LocalDateTime.of(2024, 7, 16, 14, 32, 10);

    @TempDir
    static Path uploads;

    @DynamicPropertySource
    static void uploadDirectory(DynamicPropertyRegistry registry) {
        registry.add("app.upload-dir", () -> uploads.toString());
    }

    @Autowired UserRepository users;
    @Autowired AlbumRepository albums;
    @Autowired PhotoRepository photos;
    @Autowired PhotoService photoService;
    @Autowired EntityManager entityManager;

    private Long albumId;

    @BeforeEach
    void setUp() {
        AppUser owner = new AppUser();
        owner.setEmail("metadata-owner@example.test");
        owner.setPasswordHash("hash");
        users.saveAndFlush(owner);

        Album album = new Album("Potovanje");
        album.setOwner(owner);
        albumId = albums.saveAndFlush(album).getId();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(owner.getEmail(), null, List.of()));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void storesJpegCaptureDateAndSignedCoordinates() throws IOException {
        Photo photo = upload("south-west.jpg", "image/jpeg");

        assertEquals(CAPTURE_DATE, photo.getDateTaken());
        assertEquals(-33.5, photo.getLatitude());
        assertEquals(-70.75, photo.getLongitude());
    }

    @ParameterizedTest
    @CsvSource({
            "date-only.png, image/png",
            "gps-out-of-range.jpg, image/jpeg",
            "gps-incomplete.jpg, image/jpeg",
            "gps-invalid-direction.jpg, image/jpeg"
    })
    void keepsCaptureDateWhenCoordinatesAreMissingOrInvalid(String filename, String contentType) throws IOException {
        Photo photo = upload(filename, contentType);

        assertEquals(CAPTURE_DATE, photo.getDateTaken());
        assertNull(photo.getLatitude());
        assertNull(photo.getLongitude());
    }

    @Test
    void storesZeroCoordinatesFromPngDespiteInvalidCaptureDate() throws IOException {
        Photo photo = upload("gps-zero-invalid-date.png", "image/png");

        assertNull(photo.getDateTaken());
        assertEquals(0.0, photo.getLatitude());
        assertEquals(0.0, photo.getLongitude());
    }

    private Photo upload(String filename, String contentType) throws IOException {
        ClassPathResource fixture = new ClassPathResource("photo-metadata/" + filename);
        try (var input = fixture.getInputStream()) {
            MockMultipartFile file = new MockMultipartFile("files", filename, contentType, input);
            Long photoId = photoService.uploadPhoto(albumId, file).id();
            photos.flush();
            entityManager.clear();
            return photos.findById(photoId).orElseThrow();
        }
    }
}
