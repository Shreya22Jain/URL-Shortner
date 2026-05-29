package org.example.common.encoding;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Base62EncoderTest {

    @Test
    void encodeDecodeRoundTrip() {
        long value = 9_223_372_036_854_775L;
        String encoded = Base62Encoder.encode(value);
        assertEquals(value, Base62Encoder.decode(encoded));
    }

    @Test
    void encodeZero() {
        assertEquals("0", Base62Encoder.encode(0));
    }

    @Test
    void decodeInvalidCharacter() {
        assertThrows(IllegalArgumentException.class, () -> Base62Encoder.decode("abc!"));
    }
}
