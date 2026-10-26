package net.minecraft.mclogtest;

/**
 * A stand-in for a Minecraft packet: the capture only describes classes under
 * {@code net.minecraft}.
 *
 * @param command The typed command.
 */
public record ServerboundChatCommandPacket(String command) {
}
