package ca.carleton.cmail.samhaskins.early_t3;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static ca.carleton.cmail.samhaskins.early_t3.TestSupport.EPSILON;
import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

public final class DistributionTest {
    @Test
    public void testTotalCheckInvalid() {
        // Use a real distribution of VBAL, but swap two digits to make sure
        // that gets caught.
        assertThrows(IllegalArgumentException.class, () -> new Distribution(
                "VBAL",
                LocalDate.of(2024, 4, 2),
                LocalDate.of(2024, 4, 9),
                0.20953,
                false,
                new T3Values(Map.of(
                        Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 0.04571,
                        Box.FOREIGN_NON_BUSINESS_INCOME, 0.12246,
                        Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 0.01509,
                        Box.OTHER_INCOME, 0.05164,
                        Box.RETURN_OF_CAPITAL, 0.00031
                ))
        ));
    }

    @Test
    public void testInvalidPaymentDateBeforeRecordDate() {
        assertThrows(IllegalArgumentException.class, () -> new Distribution(
                "TEST",
                LocalDate.of(2024, 4, 9),
                LocalDate.of(2024, 4, 2),
                0,
                false,
                new T3Values(Map.of())
        ));
    }

    @Test
    public void testBrokerageLogEntry_capitalGainsNotDistributedAsCash() {
        val dist = new Distribution(
                "VBAL",
                LocalDate.of(2024, 12, 30),
                LocalDate.of(2025, 1, 7),
                0.52280,
                false,
                new T3Values(Map.of(
                        Box.CAPITAL_GAINS, 0.33707,
                        Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 0.04051,
                        Box.FOREIGN_NON_BUSINESS_INCOME, 0.10856,
                        Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 0.01338,
                        Box.OTHER_INCOME, 0.04977,
                        Box.RETURN_OF_CAPITAL, 0.00027
                ))
        );
        assertThat(dist.brokerageLogEntry(1979.6680)).isWithin(EPSILON).of(367.68);
    }

    @Test
    public void testBrokerageLogEntry_capitalGainsDistributedAsCash() {
        val dist = new Distribution(
                "XBAL",
                LocalDate.of(2024, 9, 24),
                LocalDate.of(2024, 9, 27),
                0.14500,
                true,
                new T3Values(Map.of(
                        Box.CAPITAL_GAINS, 0.02501,
                        Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 0.02064,
                        Box.FOREIGN_NON_BUSINESS_INCOME, 0.05784,
                        Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 0.00543,
                        Box.OTHER_INCOME, 0.04372,
                        Box.RETURN_OF_CAPITAL, 0.00322
                ))
        );
        assertThat(dist.brokerageLogEntry(288.4192)).isWithin(EPSILON).of(41.82);
    }
}
