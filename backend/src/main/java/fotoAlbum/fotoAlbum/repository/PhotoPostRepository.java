package fotoAlbum.fotoAlbum.repository;

import fotoAlbum.fotoAlbum.model.Photo;
import fotoAlbum.fotoAlbum.model.PhotoPost;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PhotoPostRepository extends JpaRepository<PhotoPost, Long> {
    boolean existsByPhotoId(Long photoId);

    Optional<PhotoPost> findByPhotoId(Long photoId);

    @EntityGraph(attributePaths = {"photo", "photo.album", "photo.album.owner"})
    List<PhotoPost> findAllByOrderByPublishedAtDescIdDesc();

    @Query("select post.photo from PhotoPost post where post.photo.id = :photoId")
    Optional<Photo> findPublishedPhoto(Long photoId);
}
