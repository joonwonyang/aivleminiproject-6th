package com.boogle.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;

@Entity
@Table(name = "Books")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
public class Book {
    public static final String COVER_DATA_URL_PREFIX = "data:image/png;base64,";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false, length = 50)
    private String title;

    @Column(nullable = false, length = 20)
    private String author;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contents;

    @Column(length = 50)
    private String category;

    @Column(length = 50)
    private String genre;

    @JdbcTypeCode(SqlTypes.LONGVARBINARY)
    @Column(name = "image_url")
    private byte[] image;

    @Column(nullable = false)
    private Integer likeCount = 0;

    @Column(nullable = false)
    private Double rating = 0.0;

    @Column(nullable = false)
    private Integer ratingCount = 0;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public String getImageUrl() {
        if (image == null || image.length == 0) {
            return null;
        }
        return COVER_DATA_URL_PREFIX + Base64.getEncoder().encodeToString(image);
    }

    public String getCoverUrl() {
        if (image == null || image.length == 0) {
            return null;
        }
        return "/api/books/" + id + "/cover?v=" + Integer.toHexString(Arrays.hashCode(image));
    }
}
