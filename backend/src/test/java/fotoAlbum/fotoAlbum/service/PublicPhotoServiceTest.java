package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.model.PhotoPost;
import fotoAlbum.fotoAlbum.repository.PhotoPostRepository;
import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicPhotoServiceTest {
    private static final long OWNER_ID = 7L;
    private static final long PHOTO_ID = 11L;

    private PhotoPostRepository posts;
    private PhotoRepository photos;
    private PhotoService photoService;
    private PublicPhotoService service;
    private Photo photo;

    @BeforeEach
    void setUp() {
        posts = mock(PhotoPostRepository.class);
        photos = mock(PhotoRepository.class);
        CurrentUser current = mock(CurrentUser.class);
        photoService = mock(PhotoService.class);
        service = new PublicPhotoService(posts, photos, current, photoService);

        photo = new Photo();
        photo.setId(PHOTO_ID);
        when(current.id()).thenReturn(OWNER_ID);
        when(photos.findForUpdateByIdAndAlbumOwnerId(PHOTO_ID, OWNER_ID)).thenReturn(Optional.of(photo));
    }

    @Test
    void ownerCanPublishPrivatePhoto() {
        when(posts.existsByPhotoId(PHOTO_ID)).thenReturn(false);

        assertTrue(service.setPublished(PHOTO_ID, true));

        // Zapis objave mora pripadati izbrani fotografiji in imeti čas objave.
        ArgumentCaptor<PhotoPost> publication = ArgumentCaptor.forClass(PhotoPost.class);
        verify(posts).save(publication.capture());
        assertSame(photo, publication.getValue().getPhoto());
        assertNotNull(publication.getValue().getPublishedAt());
    }

    @Test
    void ownerCanUnpublishPhotoWithoutDeletingIt() {
        PhotoPost publication = new PhotoPost(photo);
        when(posts.findByPhotoId(PHOTO_ID)).thenReturn(Optional.of(publication));

        assertFalse(service.setPublished(PHOTO_ID, false));

        // Umik izbriše samo objavo. Fotografija ostane v lastnikovi zbirki.
        verify(posts).delete(publication);
        verify(photos, never()).delete(any(Photo.class));
    }

    @Test
    void publicFileIsUnavailableAfterOwnerUnpublishesPhoto() {
        // Obiskovalec je galerijo odprl pred umikom, brskalnik pa sliko zahteva šele po njem.
        when(posts.findPublishedPhoto(PHOTO_ID)).thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class, () -> service.getFile(PHOTO_ID));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(photoService);
    }

    @Test
    void publicGalleryIsEmptyWhenNothingIsPublished() {
        // V zbirki je fotografija, seznam javnih objav pa je prazen.
        when(posts.findAllByOrderByPublishedAtDescIdDesc()).thenReturn(List.of());

        assertTrue(service.list().isEmpty());
        verifyNoInteractions(photos);
    }
}
