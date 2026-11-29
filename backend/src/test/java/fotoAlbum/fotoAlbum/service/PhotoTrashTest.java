package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.controller.ApiExceptionHandler;
import fotoAlbum.fotoAlbum.controller.PhotoTrashController;
import fotoAlbum.fotoAlbum.model.*;
import fotoAlbum.fotoAlbum.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PhotoTrashTest {
    @TempDir Path uploads;
    PhotoRepository photos;
    AlbumRepository albums;
    PhotoPostRepository posts;
    CurrentUser current;
    PhotoTrashService trash;
    Photo photo;
    Album album;
    MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        photos = mock(PhotoRepository.class);
        albums = mock(AlbumRepository.class);
        posts = mock(PhotoPostRepository.class);
        current = mock(CurrentUser.class);
        when(current.id()).thenReturn(7L);
        trash = new PhotoTrashService(photos, albums, posts, current, uploads.toString());
        album = new Album("Izlet");
        album.setId(3L);
        photo = new Photo();
        photo.setId(11L);
        photo.setAlbum(album);
        photo.setFilePath("saved.png");
        photo.setTitle("Morje");
        photo.setDescription("Opis");
        photo.setFavorite(true);
        Files.write(uploads.resolve("saved.png"), new byte[]{1, 2, 3});
        when(photos.findOwnedForUpdate(11L, 7L)).thenReturn(Optional.of(photo));
        when(albums.findByIdAndOwnerId(3L, 7L)).thenReturn(Optional.of(album));
        mvc = MockMvcBuilders.standaloneSetup(new PhotoTrashController(trash))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void deleteKeepsFileAndMetadataButRemovesPublication() {
        PhotoPost post = new PhotoPost(photo);
        when(posts.findByPhotoId(11L)).thenReturn(Optional.of(post));
        trash.moveToTrash(11L);
        assertNotNull(photo.getDeletedAt());
        assertTrue(Files.exists(uploads.resolve("saved.png")));
        assertEquals("Morje", photo.getTitle());
        assertTrue(photo.isFavorite());
        verify(posts).delete(post);
        verify(photos, never()).delete(any(Photo.class));
        LocalDateTime original = photo.getDeletedAt();
        trash.moveToTrash(11L);
        assertEquals(original, photo.getDeletedAt());
    }

    @Test
    void restoreReturnsToOwnAlbumWithoutRepublishing() throws Exception {
        photo.setDeletedAt(LocalDateTime.now().minusDays(29));
        photo.setAlbum(null);
        mvc.perform(post("/api/trash/photos/11/restore").contentType(MediaType.APPLICATION_JSON)
                .content("{\"albumId\":3}")).andExpect(status().isNoContent());
        assertNull(photo.getDeletedAt());
        assertSame(album, photo.getAlbum());
        assertEquals("Morje", photo.getTitle());
        assertEquals("Opis", photo.getDescription());
        assertTrue(photo.isFavorite());
        verifyNoInteractions(posts);
    }

    @Test
    void expiredAndActivePhotosCannotBeRestored() throws Exception {
        photo.setDeletedAt(LocalDateTime.now().minusDays(30));
        mvc.perform(post("/api/trash/photos/11/restore").contentType(MediaType.APPLICATION_JSON)
                .content("{\"albumId\":3}")).andExpect(status().isGone());
        photo.setDeletedAt(null);
        mvc.perform(post("/api/trash/photos/11/restore").contentType(MediaType.APPLICATION_JSON)
                .content("{\"albumId\":3}")).andExpect(status().isConflict());
        verify(photos, never()).save(any());
    }

    @Test
    void anotherUserCannotRestoreOrReadFile() throws Exception {
        when(current.id()).thenReturn(8L);
        mvc.perform(post("/api/trash/photos/11/restore").contentType(MediaType.APPLICATION_JSON)
                .content("{\"albumId\":3}")).andExpect(status().isNotFound());
        mvc.perform(get("/api/trash/photos/11/file")).andExpect(status().isNotFound());
        verify(photos, never()).save(any());
    }

    @Test
    void foreignAlbumIsRejectedAndPhotoStaysInTrash() throws Exception {
        LocalDateTime deleted = LocalDateTime.now().minusDays(1);
        photo.setDeletedAt(deleted);
        mvc.perform(post("/api/trash/photos/11/restore").contentType(MediaType.APPLICATION_JSON)
                .content("{\"albumId\":99}")).andExpect(status().isNotFound());
        assertEquals(deleted, photo.getDeletedAt());
        verify(photos, never()).save(any());
    }

    @Test
    void missingNegativeAndMalformedAlbumAreRejected() throws Exception {
        for (String json : List.of("{}", "{\"albumId\":-1}", "{\"albumId\":\"abc\"}")) {
            mvc.perform(post("/api/trash/photos/11/restore").contentType(MediaType.APPLICATION_JSON)
                    .content(json)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(photos);
    }

    @Test
    void listAndFileAreAvailableOnlyForUnexpiredTrash() throws Exception {
        photo.setDeletedAt(LocalDateTime.now().minusDays(1));
        when(photos.findTrash(eq(7L), any())).thenReturn(List.of(photo));
        when(photos.findTrashPhoto(11L, 7L)).thenReturn(Optional.of(photo));
        mvc.perform(get("/api/trash/photos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].expiresAt").exists())
                .andExpect(jsonPath("$[0].filePath").doesNotExist());
        mvc.perform(get("/api/trash/photos/11/file")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
        photo.setDeletedAt(LocalDateTime.now().minusDays(30));
        mvc.perform(get("/api/trash/photos/11/file")).andExpect(status().isNotFound());
    }

    @Test
    void deletingAlbumPreservesAlreadyTrashedDatesAndDetachesPhotos() {
        when(albums.existsByIdAndOwnerId(3L, 7L)).thenReturn(true);
        when(photos.findAlbumPhotosForUpdate(3L, 7L)).thenReturn(List.of(photo));
        LocalDateTime deleted = LocalDateTime.now().minusDays(2);
        photo.setDeletedAt(deleted);
        trash.detachAlbum(3L);
        assertNull(photo.getAlbum());
        assertEquals(deleted, photo.getDeletedAt());
        assertTrue(Files.exists(uploads.resolve("saved.png")));
        verify(photos).flush();
    }

    @Test
    void purgeOnlyDeletesExpiredPhotoAtExactBoundary() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 1, 12, 0);
        when(photos.findForPurge(11L)).thenReturn(Optional.of(photo));
        photo.setDeletedAt(now.minusDays(30).plusSeconds(1));
        trash.purgeExpiredPhoto(11L, now);
        verify(photos, never()).delete(any(Photo.class));
        photo.setDeletedAt(now.minusDays(30));
        trash.purgeExpiredPhoto(11L, now);
        assertFalse(Files.exists(uploads.resolve("saved.png")));
        verify(photos).delete(photo);
    }

    @Test
    void purgeSkipsRestoredPhotoAndHandlesAlreadyMissingFile() throws Exception {
        when(photos.findForPurge(11L)).thenReturn(Optional.of(photo));
        trash.purgeExpiredPhoto(11L, LocalDateTime.now());
        verify(photos, never()).delete(any(Photo.class));
        photo.setDeletedAt(LocalDateTime.now().minusDays(31));
        Files.delete(uploads.resolve("saved.png"));
        trash.purgeExpiredPhoto(11L, LocalDateTime.now());
        verify(photos).delete(photo);
    }

    @Test
    void invalidPathDoesNotDeleteDatabaseRecord() {
        photo.setFilePath("../outside.png");
        photo.setDeletedAt(LocalDateTime.now().minusDays(31));
        when(photos.findForPurge(11L)).thenReturn(Optional.of(photo));
        assertThrows(ResponseStatusException.class, () -> trash.purgeExpiredPhoto(11L, LocalDateTime.now()));
        verify(photos, never()).delete(any(Photo.class));
    }

    @Test
    void fileDeletionFailureRetainsRecordForNextAttempt() throws Exception {
        photo.setDeletedAt(LocalDateTime.now().minusDays(31));
        photo.setFilePath("folder");
        Files.createDirectory(uploads.resolve("folder"));
        Files.writeString(uploads.resolve("folder/child"), "data");
        when(photos.findForPurge(11L)).thenReturn(Optional.of(photo));
        assertThrows(ResponseStatusException.class, () -> trash.purgeExpiredPhoto(11L, LocalDateTime.now()));
        verify(photos, never()).delete(any(Photo.class));
    }

    @Test
    void cleanupProcessesOtherPhotosWhenOneFileCannotBeDeleted() {
        PhotoTrashService worker = mock(PhotoTrashService.class);
        when(photos.findExpiredIds(any(), any())).thenReturn(List.of(11L, 12L));
        doThrow(new IllegalStateException("Datoteka je zaklenjena")).when(worker).purgeExpiredPhoto(eq(11L), any());
        new PhotoTrashCleanup(photos, worker).purgeExpired();
        verify(worker).purgeExpiredPhoto(eq(11L), any());
        verify(worker).purgeExpiredPhoto(eq(12L), any());
    }
}
