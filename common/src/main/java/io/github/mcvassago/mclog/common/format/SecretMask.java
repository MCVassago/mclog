package io.github.mcvassago.mclog.common.format;

import java.util.regex.Pattern;

/**
 * Hides API keys wherever they appear in a captured text.
 */
final class SecretMask {

    /**
     * Keys of AI services ({@code sk-...}) and of the central server ({@code mcc_...}).
     */
    private static final Pattern KEY = Pattern.compile(
            "(?<![A-Za-z0-9])(sk-[A-Za-z0-9_-]{16,}|mcc_[A-Za-z0-9-]{8,}[A-Za-z0-9._-]*)");

    private SecretMask() {
    }

    static String mask(String text) {
        return KEY.matcher(text).replaceAll("[key hidden]");
    }
}
