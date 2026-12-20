package com.pujan.urlshortener.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class Base62EncoderTest {

    @Test
    void encodesZero() {
        assertEquals("0", Base62Encoder.encode(0));
    }

    @Test
    void encodesSingleDigitValues() {
        assertEquals("1", Base62Encoder.encode(1));
        assertEquals("9", Base62Encoder.encode(9));
    }

    @Test
    void encodesLowercaseLetters() {
        assertEquals("a", Base62Encoder.encode(10));
        assertEquals("z", Base62Encoder.encode(35));
    }

    @Test
    void encodesUppercaseLetters() {
        assertEquals("A", Base62Encoder.encode(36));
        assertEquals("Z", Base62Encoder.encode(61));
    }

    @Test
    void encodesBaseBoundary() {
        assertEquals("10", Base62Encoder.encode(62));
        assertEquals("11", Base62Encoder.encode(63));
    }

    @Test
    void encodesMultipleDigitValues() {
        assertEquals("ZZ", Base62Encoder.encode(3843));
        assertEquals("100", Base62Encoder.encode(3844));
    }

    @Test
    void rejectsNegativeValues() {
        assertThrows(
                IllegalArgumentException.class,
                () -> Base62Encoder.encode(-1)
        );
    }

    @Test
    void rejectsMinimumLongValue() {
        assertThrows(
                IllegalArgumentException.class,
                () -> Base62Encoder.encode(Long.MIN_VALUE)
        );
    }

    @Test
    void encodesMaximumLongValue() {
        assertEquals("aZl8N0y58M7",
                Base62Encoder.encode(Long.MAX_VALUE));
    }

    @Test
    void generatesOnlyAlphanumericCharacters() {
        for (long value = 0; value < 1000; value++) {
            assertTrue(
                    Base62Encoder.encode(value)
                            .matches("[0-9a-zA-Z]+")
            );
        }
    }

    @Test
    void generatesUniqueCodesForDistinctValues() {
        Set<String> codes = new HashSet<>();

        for (long value = 0; value < 10000; value++) {
            assertTrue(codes.add(Base62Encoder.encode(value)));
        }

        assertEquals(10000, codes.size());
    }
}
