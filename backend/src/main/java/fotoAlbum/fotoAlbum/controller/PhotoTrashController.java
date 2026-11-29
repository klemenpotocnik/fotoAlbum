package fotoAlbum.fotoAlbum.controller;

import fotoAlbum.fotoAlbum.dto.PhotoRestoreRequest;
import fotoAlbum.fotoAlbum.dto.TrashPhotoResponse;
import fotoAlbum.fotoAlbum.service.PhotoTrashService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trash/photos")
public class PhotoTrashController {
    private final PhotoTrashService trash;

    public PhotoTrashController(PhotoTrashService trash) { this.trash = trash; }

    @GetMapping
    public List<TrashPhotoResponse> list() { return trash.listTrash(); }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable Long id) {
        Resource file = trash.getFile(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(PhotoFileController.imageContentType(file)).body(file);
    }

    @PostMapping("/{id}/restore")
    public ResponseEntity<Void> restore(@PathVariable Long id, @Valid @RequestBody PhotoRestoreRequest request) {
        trash.restore(id, request.albumId());
        return ResponseEntity.noContent().build();
    }
}
