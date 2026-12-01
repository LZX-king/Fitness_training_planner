package com.fitnessplanner.gui.screens;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** ActualSetsParser 的正常、边界与非法输入。 */
public class ActualSetsParserTest {

    @Test
    public void expandsSetsByReps() {
        assertEquals(List.of(6, 6, 6, 6), ActualSetsParser.parse("4x6"));
    }

    @Test
    public void acceptsSpacedAndUnicodeMultiplication() {
        assertEquals(List.of(10, 10, 10), ActualSetsParser.parse("3 x 10"));
        assertEquals(List.of(10, 10, 10), ActualSetsParser.parse("3X10"));
        assertEquals(List.of(10, 10, 10), ActualSetsParser.parse("3×10"));
    }

    @Test
    public void parsesPerSetList() {
        assertEquals(List.of(12, 10, 8), ActualSetsParser.parse("12, 10, 8"));
    }

    @Test
    public void parsesSingleSet() {
        assertEquals(List.of(12), ActualSetsParser.parse("12"));
    }

    @Test
    public void blankInputMeansSkip() {
        assertTrue(ActualSetsParser.parse("   ").isEmpty());
    }

    @Test
    public void rejectsNonNumericInput() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ActualSetsParser.parse("abc"));
        assertTrue(error.getMessage().contains("not a whole number"));
    }

    @Test
    public void rejectsEmptyListEntry() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ActualSetsParser.parse("12,,10"));
        assertTrue(error.getMessage().contains("empty values"));
    }

    @Test
    public void rejectsMixingSetsByRepsWithList() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ActualSetsParser.parse("4x6,5"));
        assertTrue(error.getMessage().contains("not both"));
    }

    @Test
    public void rejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException.class, () -> ActualSetsParser.parse("0"));
        assertThrows(IllegalArgumentException.class, () -> ActualSetsParser.parse("4x0"));
        assertThrows(IllegalArgumentException.class,
                () -> ActualSetsParser.parse("100x6"));
    }
}
