package com.ahzum.urlshortener.url;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, UUID> {

    boolean existsByShortCode(String shortCode);

    @EntityGraph(attributePaths = "user")
    Optional<ShortUrl> findByShortCodeAndDeletedAtIsNull(String shortCode);

    @Query("""
            select new com.ahzum.urlshortener.url.RedirectTarget(s.id, s.originalUrl, s.expiresAt)
            from ShortUrl s
            where s.shortCode = :shortCode and s.deletedAt is null
            """)
    Optional<RedirectTarget> findRedirectTargetByShortCode(@Param("shortCode") String shortCode);

    @EntityGraph(attributePaths = "user")
    List<ShortUrl> findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);
}
