package io.github.mcvassago.mclog.common;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.common.vector.Vectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VectorsTest {

    @Test
    void literalRoundTrips() {
        float[] vector = {0.25f, -1.5f, 3e-5f};
        String literal = Vectors.toLiteral(vector);
        assertEquals('[', literal.charAt(0));
        assertArrayEquals(vector, Vectors.parse(literal));
        assertArrayEquals(new float[0], Vectors.parse("[]"));
        assertThrows(LogException.class, () -> Vectors.parse("1,2"));
    }

    @Test
    void cosineIsScaleFree() {
        assertEquals(1.0, Vectors.cosine(new float[]{1, 2}, new float[]{2, 4}), 1e-9);
        assertEquals(0.0, Vectors.cosine(new float[]{1, 0}, new float[]{0, 1}), 1e-9);
        assertEquals(0.0, Vectors.cosine(new float[]{1, 0}, new float[]{1, 0, 0}), 1e-9);
        assertEquals(0.0, Vectors.cosine(new float[]{0, 0}, new float[]{1, 0}), 1e-9);
    }
}
