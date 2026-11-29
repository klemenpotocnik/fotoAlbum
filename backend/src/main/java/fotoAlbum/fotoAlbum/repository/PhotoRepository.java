package fotoAlbum.fotoAlbum.repository;

import fotoAlbum.fotoAlbum.model.Photo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    @Query("select p from Photo p where p.album.id = :albumId and p.album.owner.id = :ownerId and p.deletedAt is null")
    List<Photo> findByAlbumIdAndAlbumOwnerId(Long albumId, Long ownerId);

    @Query("select p from Photo p where p.id = :id and p.album.owner.id = :ownerId and p.deletedAt is null")
    Optional<Photo> findByIdAndAlbumOwnerId(Long id, Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Photo p where p.id = :id and p.album.owner.id = :ownerId and p.deletedAt is null")
    Optional<Photo> findForUpdateByIdAndAlbumOwnerId(Long id, Long ownerId);

    @Query("SELECT p FROM Photo p WHERE p.deletedAt is null AND p.album.owner.id = :ownerId AND (:favoritesOnly = false OR p.favorite = true) "
            + "ORDER BY COALESCE(p.dateTaken, p.uploadedAt) DESC, p.id DESC")
    List<Photo> findAllByCreationDateDesc(Long ownerId, boolean favoritesOnly);

    @Query("SELECT p FROM Photo p WHERE p.deletedAt is null AND p.album.owner.id = :ownerId AND p.dateTaken >= :start AND p.dateTaken < :endExclusive "
            + "AND (:favoritesOnly = false OR p.favorite = true) ORDER BY p.dateTaken DESC, p.id DESC")
    List<Photo> findByCreationDateRange(
            Long ownerId, LocalDateTime start, LocalDateTime endExclusive, boolean favoritesOnly);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Photo p where p.id = :id and p.owner.id = :ownerId")
    Optional<Photo> findOwnedForUpdate(Long id, Long ownerId);

    @Query("select p from Photo p left join fetch p.album where p.owner.id = :ownerId "
            + "and p.deletedAt is not null and p.deletedAt > :cutoff order by p.deletedAt desc, p.id desc")
    List<Photo> findTrash(Long ownerId, LocalDateTime cutoff);

    @Query("select p from Photo p where p.id = :id and p.owner.id = :ownerId and p.deletedAt is not null")
    Optional<Photo> findTrashPhoto(Long id, Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Photo p where p.album.id = :albumId and p.owner.id = :ownerId")
    List<Photo> findAlbumPhotosForUpdate(Long albumId, Long ownerId);

    @Query("select p.id from Photo p where p.deletedAt <= :cutoff order by p.id")
    List<Long> findExpiredIds(LocalDateTime cutoff, org.springframework.data.domain.Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Photo p where p.id = :id")
    Optional<Photo> findForPurge(Long id);
}
