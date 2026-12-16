package fotoAlbum.fotoAlbum.dto;

import java.time.LocalDateTime;

public record JourneyPhotoResponse(
        Long id,
        String displayName,
        LocalDateTime dateTaken,
        Double latitude,
        Double longitude
) {}
