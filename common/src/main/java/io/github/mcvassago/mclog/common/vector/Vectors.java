package io.github.mcvassago.mclog.common.vector;

import io.github.mcvassago.mclog.api.LogException;

import java.util.Locale;

/**
 * Vector helpers shared by the stores: the text form both databases accept,
 * and cosine similarity for the backend that searches in Java.
 */
public final class Vectors {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private Vectors() {
    }

    /**
     * Renders a vector as {@code [a,b,c]}, the literal pgvector parses and the
     * text the SQLite store keeps.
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
     * Parses a literal written by {@link #toLiteral(float[])}.
     *
     * @param literal The literal.
     * @return The vector.
     * @throws LogException When the text is not a vector literal.
     */
    public static float[] parse(String literal) {
        String body = (literal == null) ? "" : literal.strip();
        if (body.length() < 2 || body.charAt(0) != '[' || body.charAt(body.length() - 1) != ']') {
            throw new LogException("Not a vector literal.");
        }
        body = body.substring(1, body.length() - 1).strip();
        if (body.isEmpty()) {
            return new float[0];
        }
        String[] parts = body.split(",");
        float[] vector = new float[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                vector[i] = Float.parseFloat(parts[i].strip());
            }
        } catch (NumberFormatException e) {
            throw new LogException("Not a vector literal.", e);
        }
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
