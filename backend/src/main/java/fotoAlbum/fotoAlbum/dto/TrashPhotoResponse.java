package fotoAlbum.fotoAlbum.dto;

import java.time.LocalDateTime;

public record TrashPhotoResponse(Long id, String filename, String title, String description,
                                 Long albumId, String albumTitle, LocalDateTime deletedAt,
                                 LocalDateTime expiresAt) {}
