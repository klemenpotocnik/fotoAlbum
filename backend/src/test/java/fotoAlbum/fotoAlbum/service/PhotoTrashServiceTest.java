package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.model.Album;
import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.repository.AlbumRepository;
import fotoAlbum.fotoAlbum.repository.PhotoPostRepository;
import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PhotoTrashServiceTest {
    private static final long OWNER_ID = 7L;
    private static final long PHOTO_ID = 11L;
    private static final long ALBUM_ID = 3L;

    private PhotoRepository photos;
    private AlbumRepository albums;
    private PhotoPostRepository posts;
    private PhotoTrashService service;
    private Photo photo;
    private Album album;

    @BeforeEach
    void setUp() {
        // Vsak test dobi sveže podatke in nadomestne repozitorije; prava baza ni potrebna.
        photos = mock(PhotoRepository.class);
        albums = mock(AlbumRepository.class);
        posts = mock(PhotoPostRepository.class);
        CurrentUser current = mock(CurrentUser.class);
        when(current.id()).thenReturn(OWNER_ID);
        service = new PhotoTrashService(photos, albums, posts, current, "unit-test-uploads");

        album = new Album("Obnovljeno");
        album.setId(ALBUM_ID);
        photo = new Photo();
        photo.setId(PHOTO_ID);
        photo.setTitle("Morje");
        photo.setDescription("Družinski izlet");
        photo.setFavorite(true);
        photo.setDeletedAt(LocalDateTime.now().minusDays(1));
    }

    @Test
    void ownerCanRestorePhotoWithoutLosingDetailsOrRepublishingIt() {
        when(photos.findOwnedForUpdate(PHOTO_ID, OWNER_ID)).thenReturn(Optional.of(photo));
        when(albums.findByIdAndOwnerId(ALBUM_ID, OWNER_ID)).thenReturn(Optional.of(album));

        service.restore(PHOTO_ID, ALBUM_ID);

        // Obnova odstrani čas izbrisa in izbere album, podatki fotografije pa ostanejo.
        assertNull(photo.getDeletedAt());
        assertSame(album, photo.getAlbum());
        assertEquals("Morje", photo.getTitle());
        assertEquals("Družinski izlet", photo.getDescription());
        assertTrue(photo.isFavorite());
        verify(photos).save(photo);
        // Javna objava se ob obnovi ne sme samodejno ustvariti.
        verifyNoInteractions(posts);
    }

    @Test
    void expiredPhotoCannotBeRestoredOrSaved() {
        LocalDateTime deletedAt = LocalDateTime.now().minusDays(31);
        photo.setDeletedAt(deletedAt);
        when(photos.findOwnedForUpdate(PHOTO_ID, OWNER_ID)).thenReturn(Optional.of(photo));

        var error = assertThrows(ResponseStatusException.class,
                () -> service.restore(PHOTO_ID, ALBUM_ID));

        // Pri poteklem roku preverimo tudi status, sporočilo in odsotnost sprememb.
        assertEquals(HttpStatus.GONE, error.getStatusCode());
        assertEquals("Rok za obnovitev fotografije je potekel.", error.getReason());
        assertEquals(deletedAt, photo.getDeletedAt());
        assertNull(photo.getAlbum());
        verify(photos, never()).save(any(Photo.class));
        verifyNoInteractions(albums, posts);
    }

    @Test
    void foreignAlbumIsRejectedWithoutChangingThePhoto() {
        LocalDateTime deletedAt = photo.getDeletedAt();
        when(photos.findOwnedForUpdate(PHOTO_ID, OWNER_ID)).thenReturn(Optional.of(photo));
        // Iskanje albuma vedno vključuje ID prijavljenega lastnika.
        when(albums.findByIdAndOwnerId(ALBUM_ID, OWNER_ID)).thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class,
                () -> service.restore(PHOTO_ID, ALBUM_ID));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Fotografija ali album ni na voljo.", error.getReason());
        assertEquals(deletedAt, photo.getDeletedAt());
        assertNull(photo.getAlbum());
        verify(albums).findByIdAndOwnerId(ALBUM_ID, OWNER_ID);
        verify(photos, never()).save(any(Photo.class));
        verifyNoInteractions(posts);
    }

    @Test
    void trashListIncludesPhotoWhoseAlbumWasDeletedAndCalculatesExpiry() {
        LocalDateTime deletedAt = photo.getDeletedAt();
        when(photos.findTrash(eq(OWNER_ID), any(LocalDateTime.class))).thenReturn(List.of(photo));
        LocalDateTime before = LocalDateTime.now().minusDays(30);

        var result = service.listTrash();

        // Fotografija lahko ostane v košu tudi po brisanju albuma.
        assertEquals(1, result.size());
        var response = result.getFirst();
        assertEquals(PHOTO_ID, response.id());
        assertEquals("Morje", response.title());
        assertEquals("Družinski izlet", response.description());
        assertNull(response.albumId());
        assertNull(response.albumTitle());
        assertEquals(deletedAt, response.deletedAt());
        assertEquals(deletedAt.plusDays(30), response.expiresAt());

        // Preverimo ID lastnika in mejo, poslano repozitoriju; SQL filtriranja tukaj ne izvajamo.
        ArgumentCaptor<LocalDateTime> cutoff = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(photos).findTrash(eq(OWNER_ID), cutoff.capture());
        assertFalse(cutoff.getValue().isBefore(before));
        assertFalse(cutoff.getValue().isAfter(LocalDateTime.now().minusDays(30)));
        verify(photos, never()).save(any(Photo.class));
        verifyNoInteractions(albums, posts);
    }
}
