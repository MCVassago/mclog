package net.minecraft.mclogtest;

/**
 * A stand-in for the packet of a written sign.
 *
 * @param lines The lines of the sign.
 */
public record ServerboundSignUpdatePacket(String[] lines) {
}
