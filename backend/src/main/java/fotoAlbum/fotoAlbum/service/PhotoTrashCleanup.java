package fotoAlbum.fotoAlbum.service;

import fotoAlbum.fotoAlbum.repository.PhotoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class PhotoTrashCleanup {
    private static final Logger log = LoggerFactory.getLogger(PhotoTrashCleanup.class);
    private final PhotoRepository photos;
    private final PhotoTrashService trash;

    public PhotoTrashCleanup(PhotoRepository photos, PhotoTrashService trash) {
        this.photos = photos;
        this.trash = trash;
    }

    @Scheduled(fixedDelayString = "${app.trash.cleanup-delay-ms:3600000}", initialDelay = 10000)
    public void purgeExpired() {
        LocalDateTime now = LocalDateTime.now();
        for (Long id : photos.findExpiredIds(now.minusDays(PhotoTrashService.RETENTION_DAYS), PageRequest.of(0, 500))) {
            try {
                // Vsaka fotografija se obdeluje v svoji transakciji.
                trash.purgeExpiredPhoto(id, now);
            } catch (RuntimeException e) {
                log.warn("Fotografija {} ostaja za naslednji poskus čiščenja koša.", id, e);
            }
        }
    }
}
