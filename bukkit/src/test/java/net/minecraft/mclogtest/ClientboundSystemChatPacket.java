package net.minecraft.mclogtest;

/**
 * A stand-in for a Minecraft packet: the capture only describes classes under
 * {@code net.minecraft}.
 *
 * @param content The message text.
 */
public record ClientboundSystemChatPacket(String content) {
}
