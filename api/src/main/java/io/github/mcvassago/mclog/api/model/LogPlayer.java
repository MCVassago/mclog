package io.github.mcvassago.mclog.api.model;

import java.util.UUID;

/**
 * A player involved in a capture, named exactly as the server knows them.
 *
 * @param uuid The player's UUID.
 * @param name The player's name.
 */
public record LogPlayer(UUID uuid, String name) {

    /**
     * Renders the player the way every log entry names them, so an embedding
     * search for either the name or the UUID finds the entry.
     *
     * @return {@code Name (uuid)}.
     */
    public String label() {
        return this.name + " (" + this.uuid + ")";
    }
}
