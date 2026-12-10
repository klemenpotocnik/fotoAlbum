package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.dto.PhotoDetailsRequest;
import fotoAlbum.fotoAlbum.model.*;
import fotoAlbum.fotoAlbum.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:trash;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false", "app.trash.cleanup-delay-ms=86400000"
})
@Transactional
class PhotoTrashDatabaseTest {
    static final Path uploads;
    static {
        try { uploads = Files.createTempDirectory("fotoalbum-trash-test-"); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.upload-dir", uploads::toString);
    }
    @Autowired UserRepository users;
    @Autowired AlbumRepository albums;
    @Autowired PhotoRepository photos;
    @Autowired PhotoPostRepository posts;
    @Autowired PhotoService photoService;
    @Autowired PhotoTrashService trash;
    @Autowired PublicPhotoService publicPhotos;
    @Autowired fotoAlbum.fotoAlbum.controller.AlbumController albumController;
    @Autowired org.springframework.web.context.WebApplicationContext webContext;
    @Autowired @org.springframework.beans.factory.annotation.Qualifier("springSecurityFilterChain")
    jakarta.servlet.Filter security;
    AppUser owner;
    Album album;

    @BeforeEach
    void setUp() {
        owner = new AppUser();
        owner.setEmail("owner@example.test");
        owner.setPasswordHash("hash");
        users.saveAndFlush(owner);
        album = new Album("Izlet");
        album.setOwner(owner);
        albums.saveAndFlush(album);
        login(owner.getEmail());
    }

    void login(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(email, null, List.of()));
    }

    Long upload() {
        return photoService.uploadPhoto(album.getId(),
                new MockMultipartFile("files", "morje.png", "image/png", new byte[]{1, 2, 3})).id();
    }

    @AfterEach
    void cleanUp() throws Exception {
        SecurityContextHolder.clearContext();
        try (var files = Files.list(uploads)) {
            for (Path file : files.toList()) Files.deleteIfExists(file);
        }
    }

    @Test
    void trashIsExcludedFromAllNormalAndPublicAccessAndRestoreKeepsMetadata() {
        Long id = upload();
        photoService.updateDetails(id, new PhotoDetailsRequest("Morje", "Opis"));
        photoService.setFavorite(id, true);
        publicPhotos.setPublished(id, true);
        assertEquals(1, publicPhotos.list().size());
        photoService.deletePhoto(id);
        photos.flush();
        assertTrue(photoService.getAllPhotos().isEmpty());
        assertTrue(photoService.getAllPhotos(null, null, true, "Morje").isEmpty());
        assertTrue(photoService.getPhotosByAlbumId(album.getId()).isEmpty());
        assertTrue(publicPhotos.list().isEmpty());
        assertThrows(ResponseStatusException.class, () -> photoService.getPhotoFile(id));
        assertThrows(ResponseStatusException.class, () -> photoService.getPhotoById(id));
        assertThrows(ResponseStatusException.class, () -> photoService.updateDetails(id, new PhotoDetailsRequest("X", "Y")));
        assertThrows(ResponseStatusException.class, () -> publicPhotos.setPublished(id, true));
        assertThrows(ResponseStatusException.class, () -> publicPhotos.getFile(id));
        assertEquals(1, trash.listTrash().size());
        assertTrue(trash.getFile(id).exists());
        trash.restore(id, album.getId());
        assertTrue(trash.listTrash().isEmpty());
        assertEquals("Morje", photoService.getPhotoById(id).title());
        assertTrue(photoService.getPhotoById(id).favorite());
        assertFalse(publicPhotos.isPublished(id));
    }

    @Test
    void albumDeletionLeavesPhotoInTrashAndAllowsRestoreToAnotherAlbum() {
        Long id = upload();
        publicPhotos.setPublished(id, true);
        albumController.delete(album.getId());
        albums.flush();
        assertFalse(albums.existsById(album.getId()));
        Photo photo = photos.findById(id).orElseThrow();
        assertNull(photo.getAlbum());
        assertEquals(owner.getId(), photo.getOwner().getId());
        assertNotNull(photo.getDeletedAt());
        assertEquals(1, trash.listTrash().size());
        Album other = new Album("Obnovljeno");
        other.setOwner(owner);
        albums.saveAndFlush(other);
        trash.restore(id, other.getId());
        assertEquals(other.getId(), photoService.getPhotoById(id).albumId());
    }

    @Test
    void anotherAccountCannotListReadDeleteOrRestoreOwnersTrash() {
        Long id = upload();
        photoService.deletePhoto(id);
        AppUser stranger = new AppUser();
        stranger.setEmail("other@example.test");
        stranger.setPasswordHash("hash");
        users.saveAndFlush(stranger);
        login(stranger.getEmail());
        assertTrue(trash.listTrash().isEmpty());
        assertThrows(ResponseStatusException.class, () -> trash.getFile(id));
        assertThrows(ResponseStatusException.class, () -> trash.moveToTrash(id));
        assertThrows(ResponseStatusException.class, () -> trash.restore(id, album.getId()));
    }

    @Test
    void purgeRemovesOnlyExpiredRowsAndFiles() {
        Long expiredId = upload();
        photoService.deletePhoto(expiredId);
        Photo expired = photos.findById(expiredId).orElseThrow();
        LocalDateTime now = LocalDateTime.now().withNano(0);
        expired.setDeletedAt(now.minusDays(30));
        photos.saveAndFlush(expired);
        Long activeId = upload();
        Path file = uploads.resolve(expired.getFilePath());
        assertTrue(Files.exists(file));
        assertEquals(List.of(expiredId), photos.findExpiredIds(now.minusDays(30),
                org.springframework.data.domain.PageRequest.of(0, 500)));
        trash.purgeExpiredPhoto(expiredId, now);
        assertFalse(photos.existsById(expiredId));
        assertFalse(Files.exists(file));
        assertTrue(photos.existsById(activeId));
    }

    @Test
    void apiRequiresLoginAndCsrfForRestore() throws Exception {
        Long id = upload();
        photoService.deletePhoto(id);
        SecurityContextHolder.clearContext();
        var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
                .webAppContextSetup(webContext).addFilters(security).build();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/trash/photos"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
        var session = new org.springframework.mock.web.MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new org.springframework.security.core.context.SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(owner.getEmail(), null, List.of())));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/trash/photos").session(session))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/trash/photos/" + id + "/restore")
                        .session(session).contentType("application/json").content("{\"albumId\":" + album.getId() + "}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        String json = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/csrf").session(session))
                .andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(json, "$.token");
        String header = com.jayway.jsonpath.JsonPath.read(json, "$.headerName");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/trash/photos/" + id + "/restore")
                        .session(session).header(header, token).contentType("application/json")
                        .content("{\"albumId\":" + album.getId() + "}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
    }
}
