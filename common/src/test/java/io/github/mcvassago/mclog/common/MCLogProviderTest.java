package io.github.mcvassago.mclog.common;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MCLogProviderTest {

    private static final Path SOURCE = Path.of("src/main/java/io/github/mcvassago/mclog/common/MCLogProvider.java");
    private static final Pattern WORK = Pattern.compile(
            "\\bfor \\(|\\bwhile \\(|\\.stream\\(\\)|\\bsynchronized\\b|new Thread|static [^;(]*\\binstance\\b");

    @Test
    void theProviderIsOnlyAnApiFile() throws IOException {
        assertFalse(WORK.matcher(Files.readString(SOURCE)).find(),
                "MCLogProvider only calls other classes; move the work to one of them");
    }

    @Test
    void aReadLimitStaysInRange() {
        assertEquals(1, ReadLimit.clamp(-1));
        assertEquals(ReadLimit.MAX, ReadLimit.clamp(5_000));
    }
}
