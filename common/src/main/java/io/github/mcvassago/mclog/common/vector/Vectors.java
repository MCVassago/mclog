package io.github.mcvassago.mclog.common.vector;

import java.nio.ByteBuffer;
import java.util.Locale;

/**
 * Vector helpers shared by the stores: the forms the databases keep,
 * and cosine similarity for the backend that searches in Java.
 */
public final class Vectors {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private Vectors() {
    }

    /**
     * Renders a vector as {@code [a,b,c]}, the literal pgvector parses.
     *
     * @param vector The vector.
     * @return The literal.
     */
    public static String toLiteral(float[] vector) {
        StringBuilder out = new StringBuilder(vector.length * 12).append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(Float.toString(vector[i]).toLowerCase(Locale.ROOT));
        }
        return out.append(']').toString();
    }

    /**
     * Packs a vector into four bytes per number.
     *
     * @param vector The vector.
     * @return The bytes.
     */
    public static byte[] toBytes(float[] vector) {
        ByteBuffer bytes = ByteBuffer.allocate(vector.length * Float.BYTES);
        bytes.asFloatBuffer().put(vector);
        return bytes.array();
    }

    /**
     * Reads what {@link #toBytes} packed.
     *
     * @param bytes The bytes.
     * @return The vector.
     */
    public static float[] fromBytes(byte[] bytes) {
        float[] vector = new float[bytes.length / Float.BYTES];
        ByteBuffer.wrap(bytes).asFloatBuffer().get(vector);
        return vector;
    }

    /**
     * Computes the cosine similarity of two vectors.
     *
     * @param a The first vector.
     * @param b The second vector.
     * @return The similarity from -1 to 1, or 0 when the sizes differ or either
     *         vector is all zeros.
     */
    public static double cosine(float[] a, float[] b) {
        if (a.length != b.length || a.length == 0) {
            return 0;
        }
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
