package net.minecraft.mclogtest;

/**
 * A stand-in for a signed chat packet, whose text is in a nested record.
 *
 * @param body The signed body.
 */
public record ClientboundPlayerChatPacket(Body body) {

    /**
     * The signed body.
     *
     * @param content The text.
     */
    public record Body(String content) {
    }
}
