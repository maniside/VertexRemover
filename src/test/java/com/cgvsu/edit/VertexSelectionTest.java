package com.cgvsu.edit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VertexSelectionTest {
    @Test
    void acceptsWhitespaceCommasRangesAndDuplicates() {
        assertEquals(Set.of(1, 3, 4, 5, 6), VertexSelection.parse(" 6,  1 3-5\t4-6 , 1 ", 6));
        assertEquals(Set.of(1), VertexSelection.parse("1-1", 1));
        assertTrue(VertexSelection.parse("  ", 0).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "3-1", "x", "1,,3", ",1", "1,", "1-","1.5",
            "4", "1-4", "99999999999999", "2-2147483647"})
    void rejectsMalformedOrOutOfRangeInput(String text) {
        assertThrows(IllegalArgumentException.class, () -> VertexSelection.parse(text, 3));
    }

    @Test
    void rejectsSelectionForEmptyModel() {
        assertThrows(IllegalArgumentException.class, () -> VertexSelection.parse("1", 0));
        assertThrows(IllegalArgumentException.class, () -> VertexSelection.parse("", -1));
    }
}
