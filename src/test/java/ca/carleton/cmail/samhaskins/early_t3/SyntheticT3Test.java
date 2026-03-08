package ca.carleton.cmail.samhaskins.early_t3;

import com.google.common.collect.ImmutableListMultimap;
import lombok.val;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static ca.carleton.cmail.samhaskins.early_t3.TestSupport.assertT3ValuesHasValuesWithinEpsilonOfExpectedValues;
import static ca.carleton.cmail.samhaskins.early_t3.TestSupport.nullPrettyPrinter;
import static com.google.common.base.Verify.verifyNotNull;
import static com.google.common.truth.Truth.assertThat;

/**
 * An end-to-end test of {@link SyntheticT3}, testing all the way from input
 * {@code .json} to results.
 * <p>
 * This uses real distributions from VBAL, XBAL, and XGRO in 2025 with one small
 * modification: the very small actual amount of non-eligible dividends entries
 * were removed. This change was made so the expected results could be created
 * using {@code Map.of}&mdash;which only has overloads for up to 10 key-value pairs.
 */
public final class SyntheticT3Test {
    /// Relative resource paths to files containing test distribution data.
    static private final List<String> DISTRIBUTION_DATA_PATHS = List.of(
            "distributions/VBAL.json",
            "distributions/XBAL.json",
            "distributions/XGRO.json"
    );

    /// Relative resource paths to files containing test asset data.
    static private final List<String> ASSETS_DATA_PATHS = List.of(
            "assets/Wealthsimple.json",
            "assets/Webull.json"
    );

    static private final Map<String, Map<Box, Double>> EXPECTED_T3_VALUES = Map.of(
            "Wealthsimple", Map.of(
                    Box.CAPITAL_GAINS, 109.58,
                    Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 178.93,
                    Box.FOREIGN_NON_BUSINESS_INCOME, 545.11,
                    Box.OTHER_INCOME, 267.84,
                    Box.RETURN_OF_CAPITAL, 2.28,
                    Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 62.71,
                    Box.TAXABLE_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 246.92,
                    Box.DIVIDEND_TAX_CREDIT_FOR_ELIGIBLE_DIVIDENDS, 37.09),
            "Webull", Map.of(
                    Box.CAPITAL_GAINS, 894.04,
                    Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 168.09,
                    Box.FOREIGN_NON_BUSINESS_INCOME, 518.71,
                    Box.OTHER_INCOME, 248.69,
                    Box.RETURN_OF_CAPITAL, 1.65,
                    Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 60.74,
                    Box.TAXABLE_AMOUNT_OF_ELIGIBLE_DIVIDENDS, 231.96,
                    Box.DIVIDEND_TAX_CREDIT_FOR_ELIGIBLE_DIVIDENDS, 34.84)
    );

    /**
     * Read {@code resourcePath} as a {@link JSONObject}.
     *
     * @throws UncheckedIOException so it can be used in a stream pipeline.
     */
    static private JSONObject readResourceJson(String resourcePath) throws UncheckedIOException {
        try (val is = SyntheticT3Test.class.getResourceAsStream(resourcePath)) {
            return new JSONObject(new String(verifyNotNull(is).readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    public void testEndToEnd() {
        val distributions = DISTRIBUTION_DATA_PATHS.stream()
                .map(SyntheticT3Test::readResourceJson)
                .flatMap(Distribution::distributionsFromJson)
                .collect(ImmutableListMultimap.toImmutableListMultimap(Distribution::asset, Function.identity()));

        val assets = ASSETS_DATA_PATHS.stream()
                .map(SyntheticT3Test::readResourceJson)
                .flatMap(OwnedAssetRecord::ownedAssetRecordsFromJson)
                .toList();

        val t3s = SyntheticT3.computeAll(nullPrettyPrinter(), distributions, assets);
        assertThat(t3s.keySet()).containsExactlyElementsIn(EXPECTED_T3_VALUES.keySet());
        
        for (String account : t3s.keySet()) {
            assertT3ValuesHasValuesWithinEpsilonOfExpectedValues(
                    t3s.get(account), verifyNotNull(EXPECTED_T3_VALUES.get(account)));
        }
    }
}
