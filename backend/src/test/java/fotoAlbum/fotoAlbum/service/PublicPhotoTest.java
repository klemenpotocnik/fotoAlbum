package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.controller.ApiExceptionHandler;
import fotoAlbum.fotoAlbum.controller.PublicPhotoController;
import fotoAlbum.fotoAlbum.model.Album;
import fotoAlbum.fotoAlbum.model.AppUser;
import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.model.PhotoPost;
import fotoAlbum.fotoAlbum.repository.AlbumRepository;
import fotoAlbum.fotoAlbum.repository.PhotoPostRepository;
import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublicPhotoTest {
    @TempDir
    Path uploads;

    private PhotoPostRepository posts;
    private PhotoRepository photos;
    private CurrentUser current;
    private Photo photo;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        posts = mock(PhotoPostRepository.class);
        photos = mock(PhotoRepository.class);
        current = mock(CurrentUser.class);
        when(current.id()).thenReturn(7L);
        PhotoService photoService = new PhotoService(photos, mock(AlbumRepository.class), current, mock(PhotoTrashService.class), uploads.toString());
        mvc = MockMvcBuilders.standaloneSetup(new PublicPhotoController(new PublicPhotoService(posts, photos, current, photoService)))
                .setControllerAdvice(new ApiExceptionHandler()).build();

        AppUser owner = new AppUser();
        owner.setEmail("ana@example.test");
        Album album = new Album("Zaseben album");
        album.setOwner(owner);
        photo = new Photo();
        photo.setId(11L);
        photo.setAlbum(album);
        photo.setFilePath("saved.png");
        photo.setTitle("Morje");
        photo.setDescription("Opis");
        when(photos.findByIdAndAlbumOwnerId(11L, 7L)).thenReturn(Optional.of(photo));
        when(photos.findForUpdateByIdAndAlbumOwnerId(11L, 7L)).thenReturn(Optional.of(photo));
    }

    @Test
    void ownerCanPublishOnceAndRemovePublication() throws Exception {
        PhotoPost post = new PhotoPost(photo);
        when(posts.existsByPhotoId(11L)).thenReturn(false, false, true);
        when(posts.findByPhotoId(11L)).thenReturn(Optional.of(post));

        mvc.perform(get("/api/photos/11/publication"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.published").value(false));
        // Če odjemalec ponovi isto zahtevo, se sme shraniti samo ena objava.
        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/api/photos/11/publication").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"published\":true}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.published").value(true));
        }
        verify(posts, times(1)).save(any(PhotoPost.class));

        mvc.perform(put("/api/photos/11/publication").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"published\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.published").value(false));
        verify(posts).delete(post);
    }

    @Test
    void publicationRequiresExplicitValueAndOnlyOwnerCanReadState() throws Exception {
        mvc.perform(put("/api/photos/11/publication").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        // Stanje objave se bere v podrobnostih, do katerih ima dostop lastnik.
        when(current.id()).thenReturn(8L);
        mvc.perform(get("/api/photos/11/publication")).andExpect(status().isNotFound());
        verifyNoInteractions(posts);
    }

    @Test
    void publicListReturnsOnlyGalleryFields() throws Exception {
        // Stroga primerjava JSON zazna dodatna polja, na primer celoten e-poštni naslov.
        when(posts.findAllByOrderByPublishedAtDescIdDesc()).thenReturn(List.of(new PhotoPost(photo)));

        mvc.perform(get("/api/public/photos"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"id":11,"authorName":"ana","title":"Morje","description":"Opis"}]
                        """, org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void publicFileRequiresPublicationAndMustNotBeCached() throws Exception {
        byte[] image = {1, 2, 3};
        Files.write(uploads.resolve("saved.png"), image);
        when(posts.findPublishedPhoto(11L)).thenReturn(Optional.of(photo), Optional.empty());

        mvc.perform(get("/api/public/photos/11/file"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(image));
        // Če je bila objava medtem umaknjena, isti URL ne sme več vrniti slike.
        mvc.perform(get("/api/public/photos/11/file")).andExpect(status().isNotFound());
    }
}
