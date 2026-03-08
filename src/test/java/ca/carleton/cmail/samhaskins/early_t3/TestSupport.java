package ca.carleton.cmail.samhaskins.early_t3;

import java.io.OutputStream;
import java.util.Map;

import static com.google.common.truth.Truth.assertWithMessage;

public final class TestSupport {
    /// This epsilon represents "correct if rounded off to two digits after the decimal place",
    /// and is useful because most of my known-good values are only precise to cents.
    static public final double EPSILON = 0.005;

    static private final PrettyPrinter NULL_PRETTY_PRINTER = new PrettyPrinter(OutputStream.nullOutputStream());

    static public PrettyPrinter nullPrettyPrinter() {
        return NULL_PRETTY_PRINTER;
    }

    /**
     * Assert that a {@link T3Values} has values within {@link #EPSILON} of {@code expected}.
     * <p>
     * This is useful when comparing to known-good values that are only accurate to cents.
     * It is sometimes more useful to use {@link com.google.common.truth.Subject#isEqualTo(Object)},
     * which can also test the numerical stability of lower level operations.
     */
    static public void assertT3ValuesHasValuesWithinEpsilonOfExpectedValues(
            T3Values actual,
            Map<Box, Double> expected
    ) {
        for (Box box : Box.allBoxes()) {
            assertWithMessage("Comparing %s", box)
                    .that(actual.get(box))
                    .isWithin(EPSILON)
                    .of(expected.getOrDefault(box, 0.0));
        }
    }

    private TestSupport() {} // static class
}
