package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.model.Album;
import fotoAlbum.fotoAlbum.model.AppUser;
import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.repository.AlbumRepository;
import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import fotoAlbum.fotoAlbum.repository.UserRepository;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:photo_journey;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false", "app.trash.cleanup-delay-ms=86400000"
})
@Transactional
class PhotoJourneyApiTest {
    private static final String JOURNEY = "/api/albums/{albumId}/journey";
    private static final LocalDateTime CAPTURE_DATE = LocalDateTime.of(2024, 7, 16, 14, 32, 10);

    @Autowired UserRepository users;
    @Autowired AlbumRepository albums;
    @Autowired PhotoRepository photos;
    @Autowired WebApplicationContext webContext;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;

    private MockMvc mvc;
    private AppUser owner;
    private Album album;

    @BeforeEach
    void setUp() {
        owner = createUser("journey-owner@example.test");
        album = createAlbum();
        mvc = MockMvcBuilders.webAppContextSetup(webContext).addFilters(security).build();
    }

    @Test
    void returnsOnlyActivePhotosFromTheRequestedAlbum() throws Exception {
        Photo active = photoIn(album, "piran.jpg");
        active.setTitle("Izlet v Piran");
        active.setDateTaken(CAPTURE_DATE);
        active.setLatitude(45.528);
        active.setLongitude(13.568);
        photos.save(active);

        Photo deleted = photoIn(album, "v-kosu.jpg");
        deleted.setDeletedAt(LocalDateTime.now());
        photos.save(deleted);
        photos.save(photoIn(createAlbum(), "drug-album.jpg"));

        mvc.perform(get(JOURNEY, album.getId()).session(sessionFor(owner)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(content().json("""
                        [{"id":%d,"displayName":"Izlet v Piran","dateTaken":"2024-07-16T14:32:10",
                          "latitude":45.528,"longitude":13.568}]
                        """.formatted(active.getId()), JsonCompareMode.STRICT));
    }

    @Test
    void returnsFilenameAndExplicitNullsForMissingMetadata() throws Exception {
        Photo active = photoIn(album, "brez-metapodatkov.png");
        active.setTitle(" ");
        photos.save(active);

        mvc.perform(get(JOURNEY, album.getId()).session(sessionFor(owner)))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"id":%d,"displayName":"brez-metapodatkov.png","dateTaken":null,
                          "latitude":null,"longitude":null}]
                        """.formatted(active.getId()), JsonCompareMode.STRICT));
    }

    @Test
    void returnsEmptyListForAnEmptyOwnedAlbum() throws Exception {
        mvc.perform(get(JOURNEY, album.getId()).session(sessionFor(owner)))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @Test
    void hidesAnotherUsersAlbumAndReturnsNotFoundForMissingAlbum() throws Exception {
        Photo active = photoIn(album, "zasebna.jpg");
        active.setLatitude(45.528);
        active.setLongitude(13.568);
        photos.save(active);
        AppUser visitor = createUser("journey-visitor@example.test");

        mvc.perform(get(JOURNEY, album.getId()).session(sessionFor(visitor)))
                .andExpect(status().isNotFound());
        mvc.perform(get(JOURNEY, Long.MAX_VALUE).session(sessionFor(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get(JOURNEY, album.getId()))
                .andExpect(status().isUnauthorized());
    }

    private AppUser createUser(String email) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPasswordHash("hash");
        return users.save(user);
    }

    private Album createAlbum() {
        Album created = new Album("Potovanje");
        created.setOwner(owner);
        return albums.save(created);
    }

    private Photo photoIn(Album photoAlbum, String filename) {
        Photo photo = new Photo();
        photo.setAlbum(photoAlbum);
        photo.setOwner(owner);
        photo.setFilename(filename);
        return photo;
    }

    private MockHttpSession sessionFor(AppUser user) {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(user.getEmail(), null, List.of());
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(authentication));
        return session;
    }
}
