package ca.carleton.cmail.samhaskins.early_t3;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static ca.carleton.cmail.samhaskins.early_t3.TestSupport.EPSILON;
import static ca.carleton.cmail.samhaskins.early_t3.TestSupport.nullPrettyPrinter;
import static com.google.common.truth.Truth.assertThat;

public final class T3Test {
    @Test
    public void testEligibleDividendPath() {
        val input = new T3Values(Map.of(Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 356.07));
        val actual = T3.traceCompute(nullPrettyPrinter(), input);
        assertThat(actual.get(Box.TAXABLE_AMOUNT_OF_ELIGIBLE_DIVIDENDS)).isWithin(EPSILON).of(491.38);
        assertThat(actual.get(Box.DIVIDEND_TAX_CREDIT_FOR_ELIGIBLE_DIVIDENDS)).isWithin(EPSILON).of(73.80);
    }

    @Test
    public void testNonEligibleDividendPath() {
        val input = new T3Values(Map.of(Box.ACTUAL_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS, 100.0));
        val actual = T3.traceCompute(nullPrettyPrinter(), input);
        assertThat(actual.get(Box.TAXABLE_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS)).isWithin(EPSILON).of(115);
        assertThat(actual.get(Box.DIVIDEND_TAX_CREDIT_FOR_NON_ELIGIBLE_DIVIDENDS)).isWithin(EPSILON).of(10.38);
    }
}
