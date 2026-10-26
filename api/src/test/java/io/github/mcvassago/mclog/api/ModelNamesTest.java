package io.github.mcvassago.mclog.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelNamesTest {

    @Test
    void normalizesToLowerCase() {
        assertEquals("openai/text-embedding-3-small", ModelNames.normalize(" OpenAI/Text-Embedding-3-Small "));
    }

    @Test
    void rejectsNamesWithoutExactlyOneSlash() {
        assertThrows(IllegalArgumentException.class, () -> ModelNames.normalize("text-embedding-3-small"));
        assertThrows(IllegalArgumentException.class, () -> ModelNames.normalize("a/b/c"));
        assertThrows(IllegalArgumentException.class, () -> ModelNames.normalize("/model"));
        assertThrows(IllegalArgumentException.class, () -> ModelNames.normalize("openai/"));
        assertThrows(IllegalArgumentException.class, () -> ModelNames.normalize(null));
    }
}
