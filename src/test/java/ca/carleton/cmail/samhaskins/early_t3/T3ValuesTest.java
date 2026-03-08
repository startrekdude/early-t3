package ca.carleton.cmail.samhaskins.early_t3;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static ca.carleton.cmail.samhaskins.early_t3.TestSupport.nullPrettyPrinter;
import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

public final class T3ValuesTest {
    @Test
    public void testAllUnspecifiedBoxesAreZero() {
        val t3Values = new T3Values(Map.of(Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 100.0));
        assertThat(t3Values.get(Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS)).isEqualTo(100);
        for (val box : Box.allBoxes()) {
            if (Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS == box) {
                continue;
            }

            assertThat(t3Values.get(box)).isEqualTo(0);
        }
    }

    @Test
    public void testExplicitZeroComparesEqualToImplicitZero() {
        val implicitZero = T3Values.ALL_ZERO;
        val explicitZero = new T3Values(Map.of(Box.FOREIGN_BUSINESS_INCOME, 0.0));
        assertThat(implicitZero).isEqualTo(explicitZero);
    }

    @Test
    public void testDisallowDerivedBoxes() {
        assertThrows(IllegalArgumentException.class, () ->
                new T3Values(Map.of(Box.TAXABLE_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 1.0)));
    }

    @Test
    public void testBoxesMustBeNonNegative() {
        assertThrows(IllegalArgumentException.class, () ->
                new T3Values(Map.of(Box.ACTUAL_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS, -100.0)));
    }

    @Test
    public void testTraceMultiply() {
        double left = 500.0;
        val right = new T3Values(Map.of(
                Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 0.05,
                Box.FOREIGN_NON_BUSINESS_INCOME, 0.11,
                Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 0.02,
                Box.OTHER_INCOME, 0.03,
                Box.RETURN_OF_CAPITAL, 0.006
        ));
        val actual = T3Values.traceMultiplyBy(nullPrettyPrinter(), left, right);

        val expected = new T3Values(Map.of(
                Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 25.0,
                Box.FOREIGN_NON_BUSINESS_INCOME, 55.0,
                Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 10.0,
                Box.OTHER_INCOME, 15.0,
                Box.RETURN_OF_CAPITAL, 3.0
        ));
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    public void testTraceAdd() {
        val left = new T3Values(Map.of(
                Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 25.0,
                Box.FOREIGN_NON_BUSINESS_INCOME, 55.0,
                Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 10.0,
                Box.OTHER_INCOME, 15.0,
                Box.RETURN_OF_CAPITAL, 3.0
        ));
        // Include a value (`CAPITAL_GAINS`) in `right` that's not in `left`
        // to make sure it's included in the result.
        val right = new T3Values(Map.of(
                Box.CAPITAL_GAINS, 70.0,
                Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 25.0,
                Box.FOREIGN_NON_BUSINESS_INCOME, 60.0,
                Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 5.0,
                Box.OTHER_INCOME, 20.0,
                Box.RETURN_OF_CAPITAL, 3.0
        ));

        val expected = new T3Values(Map.of(
                Box.CAPITAL_GAINS, 70.0,
                Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 50.0,
                Box.FOREIGN_NON_BUSINESS_INCOME, 115.0,
                Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 15.0,
                Box.OTHER_INCOME, 35.0,
                Box.RETURN_OF_CAPITAL, 6.0
        ));
        // Verify that addition is commutative, as intended.
        assertThat(T3Values.traceAdd(nullPrettyPrinter(), left, right)).isEqualTo(expected);
        assertThat(T3Values.traceAdd(nullPrettyPrinter(), right, left)).isEqualTo(expected);
    }
}
