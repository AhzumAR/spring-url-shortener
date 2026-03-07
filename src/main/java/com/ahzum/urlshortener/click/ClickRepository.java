package com.ahzum.urlshortener.click;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClickRepository extends JpaRepository<Click, UUID> {

    long countByShortUrlId(UUID shortUrlId);
}
