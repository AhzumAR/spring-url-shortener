package com.ahzum.urlshortener.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.ahzum.urlshortener.click.Click;
import com.ahzum.urlshortener.click.ClickRepository;
import com.ahzum.urlshortener.support.PostgresIntegrationTest;
import com.ahzum.urlshortener.url.ShortUrl;
import com.ahzum.urlshortener.url.ShortUrlRepository;
import com.ahzum.urlshortener.user.User;
import com.ahzum.urlshortener.user.UserRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RepositoryPersistenceTest extends PostgresIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private ClickRepository clickRepository;

    @Test
    void persistsUrlOwnershipAndClicks() {
        User user = userRepository.save(new User("owner@example.com", "$2a$10$hash"));
        ShortUrl shortUrl = shortUrlRepository.save(
                new ShortUrl("AbC123x", "https://example.com/long", user, Instant.now().plusSeconds(3600)));

        clickRepository.save(new Click(
                shortUrl,
                "127.0.0.1",
                "JUnit",
                "https://referrer.example",
                "US",
                "Desktop",
                "JUnit"));

        assertThat(userRepository.findByEmail("owner@example.com")).contains(user);
        assertThat(shortUrlRepository.findByShortCodeAndDeletedAtIsNull("AbC123x")).contains(shortUrl);
        assertThat(shortUrlRepository.findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(user.getId()))
                .containsExactly(shortUrl);
        assertThat(clickRepository.countByShortUrlId(shortUrl.getId())).isEqualTo(1);
    }
}
