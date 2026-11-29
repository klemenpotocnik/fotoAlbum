package fotoAlbum.fotoAlbum.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "photo_posts")
public class PhotoPost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "photo_id", nullable = false, unique = true)
    private Photo photo;

    @Column(name = "published_at", nullable = false)
    private LocalDateTime publishedAt;

    protected PhotoPost() {}

    public PhotoPost(Photo photo) {
        this.photo = photo;
        this.publishedAt = LocalDateTime.now();
    }
}
