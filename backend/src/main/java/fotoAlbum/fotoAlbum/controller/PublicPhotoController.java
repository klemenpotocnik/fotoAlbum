package fotoAlbum.fotoAlbum.controller;

import fotoAlbum.fotoAlbum.dto.PhotoPublication;
import fotoAlbum.fotoAlbum.dto.PublicPhotoResponse;
import fotoAlbum.fotoAlbum.service.PublicPhotoService;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PublicPhotoController {
    private final PublicPhotoService photos;

    public PublicPhotoController(PublicPhotoService photos) {
        this.photos = photos;
    }

    @GetMapping("/photos/{id}/publication")
    public PhotoPublication getPublication(@PathVariable Long id) {
        return new PhotoPublication(photos.isPublished(id));
    }

    @PutMapping("/photos/{id}/publication")
    public PhotoPublication putPublication(@PathVariable Long id, @RequestBody PhotoPublication publication) {
        if (publication.published() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Izberi stanje objave.");
        }
        return new PhotoPublication(photos.setPublished(id, publication.published()));
    }

    @GetMapping("/public/photos")
    public List<PublicPhotoResponse> list() {
        return photos.list();
    }

    @GetMapping("/public/photos/{id}/file")
    public ResponseEntity<Resource> getFile(@PathVariable Long id) {
        Resource resource = photos.getFile(id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(PhotoFileController.imageContentType(resource))
                .body(resource);
    }
}
