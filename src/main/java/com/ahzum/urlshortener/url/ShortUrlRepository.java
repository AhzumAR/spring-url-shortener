package com.ahzum.urlshortener.url;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, UUID> {

    boolean existsByShortCode(String shortCode);

    Optional<ShortUrl> findByShortCodeAndDeletedAtIsNull(String shortCode);

    List<ShortUrl> findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);
}
