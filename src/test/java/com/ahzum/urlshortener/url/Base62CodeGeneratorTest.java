package com.ahzum.urlshortener.url;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class Base62CodeGeneratorTest {

    private final Base62CodeGenerator generator = new Base62CodeGenerator();

    @Test
    void generatesBase62CodeWithRequestedLength() {
        assertThat(generator.generate(12)).hasSize(12).matches("[0-9A-Za-z]{12}");
    }

    @Test
    void rejectsInvalidLengths() {
        assertThatThrownBy(() -> generator.generate(3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> generator.generate(17)).isInstanceOf(IllegalArgumentException.class);
    }
}
