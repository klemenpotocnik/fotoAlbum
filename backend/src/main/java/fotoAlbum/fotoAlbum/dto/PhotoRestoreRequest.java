package fotoAlbum.fotoAlbum.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PhotoRestoreRequest(@NotNull @Positive Long albumId) {}
