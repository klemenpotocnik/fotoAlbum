package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.dto.TrashPhotoResponse;
import fotoAlbum.fotoAlbum.model.Album;
import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.repository.AlbumRepository;
import fotoAlbum.fotoAlbum.repository.PhotoPostRepository;
import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class PhotoTrashService {
    public static final int RETENTION_DAYS = 30;
    private final PhotoRepository photos;
    private final AlbumRepository albums;
    private final PhotoPostRepository posts;
    private final CurrentUser current;
    private final Path uploadDirectory;

    public PhotoTrashService(PhotoRepository photos, AlbumRepository albums,
                             PhotoPostRepository posts, CurrentUser current,
                             @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.photos = photos;
        this.albums = albums;
        this.posts = posts;
        this.current = current;
        Path path = Path.of(uploadDir);
        if (uploadDir.equals("uploads") && Files.isRegularFile(Path.of("backend", "pom.xml"))) {
            path = Path.of("backend", "uploads");
        }
        uploadDirectory = path.toAbsolutePath().normalize();
    }

    public void moveToTrash(Long photoId) {
        Photo photo = photos.findOwnedForUpdate(photoId, current.id()).orElseThrow(this::notFound);
        // Ponovni izbris ne podaljša roka za obnovitev.
        if (photo.getDeletedAt() == null) {
            photo.setDeletedAt(LocalDateTime.now());
            posts.findByPhotoId(photoId).ifPresent(posts::delete);
            photos.save(photo);
        }
    }

    @Transactional(readOnly = true)
    public List<TrashPhotoResponse> listTrash() {
        return photos.findTrash(current.id(), LocalDateTime.now().minusDays(RETENTION_DAYS)).stream()
                .map(photo -> new TrashPhotoResponse(photo.getId(), photo.getFilename(), photo.getTitle(),
                        photo.getDescription(), photo.getAlbum() == null ? null : photo.getAlbum().getId(),
                        photo.getAlbum() == null ? null : photo.getAlbum().getTitle(), photo.getDeletedAt(),
                        photo.getDeletedAt().plusDays(RETENTION_DAYS)))
                .toList();
    }

    public void restore(Long photoId, Long albumId) {
        Photo photo = photos.findOwnedForUpdate(photoId, current.id()).orElseThrow(this::notFound);
        if (photo.getDeletedAt() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Fotografija ni v košu.");
        }
        if (expired(photo, LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Rok za obnovitev fotografije je potekel.");
        }
        Album album = albums.findByIdAndOwnerId(albumId, current.id()).orElseThrow(this::notFound);
        photo.setAlbum(album);
        photo.setDeletedAt(null);
        photos.save(photo);
    }

    @Transactional(readOnly = true)
    public Resource getFile(Long photoId) {
        Photo photo = photos.findTrashPhoto(photoId, current.id()).orElseThrow(this::notFound);
        if (expired(photo, LocalDateTime.now())) throw notFound();
        try {
            Resource resource = new UrlResource(filePath(photo).toUri());
            if (!resource.exists() || !resource.isReadable()) throw notFound();
            return resource;
        } catch (java.net.MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Slike ni mogoče odpreti.", e);
        }
    }

    public void detachAlbum(Long albumId) {
        if (!albums.existsByIdAndOwnerId(albumId, current.id())) throw notFound();
        for (Photo photo : photos.findAlbumPhotosForUpdate(albumId, current.id())) {
            if (photo.getDeletedAt() == null) {
                photo.setDeletedAt(LocalDateTime.now());
                posts.findByPhotoId(photo.getId()).ifPresent(posts::delete);
            }
            photo.setAlbum(null);
            photos.save(photo);
        }
        // Odstranimo povezave, preden se izbriše album.
        photos.flush();
    }

    public void purgeExpiredPhoto(Long photoId, LocalDateTime now) {
        Photo photo = photos.findForPurge(photoId).orElse(null);
        if (photo == null || photo.getDeletedAt() == null || !expired(photo, now)) return;
        try {
            Files.deleteIfExists(filePath(photo));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Datoteke ni mogoče dokončno izbrisati.", e);
        }
        posts.findByPhotoId(photoId).ifPresent(posts::delete);
        photos.delete(photo);
        photos.flush();
    }

    private boolean expired(Photo photo, LocalDateTime now) {
        return !now.isBefore(photo.getDeletedAt().plusDays(RETENTION_DAYS));
    }

    private Path filePath(Photo photo) {
        Path path = uploadDirectory.resolve(photo.getFilePath()).normalize();
        if (!path.startsWith(uploadDirectory)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Neveljavna pot do fotografije.");
        }
        return path;
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Fotografija ali album ni na voljo.");
    }
}
