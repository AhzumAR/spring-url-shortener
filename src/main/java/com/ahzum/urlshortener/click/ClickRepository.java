package com.ahzum.urlshortener.click;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClickRepository extends JpaRepository<Click, UUID> {

    long countByShortUrlId(UUID shortUrlId);

    @Query(
            value = """
                    SELECT to_char(clicked_at AT TIME ZONE 'UTC', 'YYYY-MM-DD') AS label, count(*) AS clicks
                    FROM clicks
                    WHERE url_id = :urlId AND clicked_at >= :since
                    GROUP BY label
                    ORDER BY label
                    """,
            nativeQuery = true)
    List<ClickAggregate> countByDaySince(@Param("urlId") UUID urlId, @Param("since") Instant since);

    @Query(
            value = """
                    SELECT COALESCE(NULLIF(referrer, ''), 'Direct') AS label, count(*) AS clicks
                    FROM clicks
                    WHERE url_id = :urlId
                    GROUP BY label
                    ORDER BY clicks DESC, label ASC
                    LIMIT :limit
                    """,
            nativeQuery = true)
    List<ClickAggregate> topReferrers(@Param("urlId") UUID urlId, @Param("limit") int limit);

    @Query(
            value = """
                    SELECT COALESCE(NULLIF(country, ''), 'Unknown') AS label, count(*) AS clicks
                    FROM clicks
                    WHERE url_id = :urlId
                    GROUP BY label
                    ORDER BY clicks DESC, label ASC
                    """,
            nativeQuery = true)
    List<ClickAggregate> countryDistribution(@Param("urlId") UUID urlId);

    @Query(
            value = """
                    SELECT COALESCE(NULLIF(device, ''), 'Unknown') AS label, count(*) AS clicks
                    FROM clicks
                    WHERE url_id = :urlId
                    GROUP BY label
                    ORDER BY clicks DESC, label ASC
                    """,
            nativeQuery = true)
    List<ClickAggregate> deviceDistribution(@Param("urlId") UUID urlId);

    @Query(
            value = """
                    SELECT COALESCE(NULLIF(browser, ''), 'Unknown') AS label, count(*) AS clicks
                    FROM clicks
                    WHERE url_id = :urlId
                    GROUP BY label
                    ORDER BY clicks DESC, label ASC
                    """,
            nativeQuery = true)
    List<ClickAggregate> browserDistribution(@Param("urlId") UUID urlId);

    interface ClickAggregate {
        String getLabel();

        long getClicks();
    }
}
