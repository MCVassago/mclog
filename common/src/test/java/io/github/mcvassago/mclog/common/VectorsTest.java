package io.github.mcvassago.mclog.common;

import io.github.mcvassago.mclog.common.vector.Vectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class VectorsTest {

    @Test
    void bytesRoundTrip() {
        float[] vector = {0.25f, -1.5f, 3e-5f};
        assertEquals("[0.25,-1.5,3.0e-5]", Vectors.toLiteral(vector));
        assertArrayEquals(vector, Vectors.fromBytes(Vectors.toBytes(vector)));
    }

    @Test
    void cosineIsScaleFree() {
        assertEquals(1.0, Vectors.cosine(new float[]{1, 2}, new float[]{2, 4}), 1e-9);
        assertEquals(0.0, Vectors.cosine(new float[]{1, 0}, new float[]{0, 1}), 1e-9);
        assertEquals(0.0, Vectors.cosine(new float[]{1, 0}, new float[]{1, 0, 0}), 1e-9);
        assertEquals(0.0, Vectors.cosine(new float[]{0, 0}, new float[]{1, 0}), 1e-9);
    }
}
