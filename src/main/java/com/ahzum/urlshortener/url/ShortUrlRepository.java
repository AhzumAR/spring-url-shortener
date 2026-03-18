package com.ahzum.urlshortener.url;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, UUID> {

    boolean existsByShortCode(String shortCode);

    @EntityGraph(attributePaths = "user")
    Optional<ShortUrl> findByShortCodeAndDeletedAtIsNull(String shortCode);

    @EntityGraph(attributePaths = "user")
    List<ShortUrl> findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);
}
