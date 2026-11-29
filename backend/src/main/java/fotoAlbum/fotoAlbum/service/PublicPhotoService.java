package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.dto.PublicPhotoResponse;
import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.model.PhotoPost;
import fotoAlbum.fotoAlbum.repository.PhotoPostRepository;
import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PublicPhotoService {
    private final PhotoPostRepository posts;
    private final PhotoRepository photos;
    private final CurrentUser current;
    private final PhotoService photoService;

    public PublicPhotoService(PhotoPostRepository posts, PhotoRepository photos, CurrentUser current,
                              PhotoService photoService) {
        this.posts = posts;
        this.photos = photos;
        this.current = current;
        this.photoService = photoService;
    }

    public boolean isPublished(Long photoId) {
        Photo photo = photos.findByIdAndAlbumOwnerId(photoId, current.id()).orElseThrow(this::photoNotFound);
        if (photo.getDeletedAt() != null) throw photoNotFound();
        return posts.existsByPhotoId(photoId);
    }

    @Transactional
    public boolean setPublished(Long photoId, boolean published) {
        Photo photo = photos.findForUpdateByIdAndAlbumOwnerId(photoId, current.id())
                .orElseThrow(this::photoNotFound);
        if (photo.getDeletedAt() != null) throw photoNotFound();
        if (published) {
            if (!posts.existsByPhotoId(photoId)) {
                posts.save(new PhotoPost(photo));
            }
        } else {
            posts.findByPhotoId(photoId).ifPresent(posts::delete);
        }
        return published;
    }

    public List<PublicPhotoResponse> list() {
        return posts.findAllByOrderByPublishedAtDescIdDesc().stream()
                .map(PhotoPost::getPhoto)
                .filter(photo -> photo.getDeletedAt() == null && photo.getAlbum() != null)
                .map(photo -> {
                    String email = photo.getAlbum().getOwner().getEmail();
                    int separator = email.lastIndexOf('@');
                    String authorName = separator > 0 ? email.substring(0, separator) : "Uporabnik";
                    return new PublicPhotoResponse(photo.getId(), authorName, photo.getTitle(), photo.getDescription());
                })
                .toList();
    }

    public Resource getFile(Long photoId) {
        Photo photo = posts.findPublishedPhoto(photoId).orElseThrow(this::photoNotFound);
        if (photo.getDeletedAt() != null || photo.getAlbum() == null) throw photoNotFound();
        return photoService.readPhotoFile(photo);
    }

    private ResponseStatusException photoNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Fotografija ne obstaja");
    }
}
