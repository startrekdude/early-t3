package ca.carleton.cmail.samhaskins.early_t3;

import com.google.common.base.Strings;
import lombok.Getter;
import lombok.val;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static ca.carleton.cmail.samhaskins.early_t3.Constants.MONEY_FOUR_DECIMALS;
import static ca.carleton.cmail.samhaskins.early_t3.Constants.SIX_DECIMALS;
import static ca.carleton.cmail.samhaskins.early_t3.Constants.TWO_DECIMALS;

/**
 * A complete T3 tax slip containing values for all non-zero derived boxes.
 * <p>
 * This is computed after fully accumulating a {@link T3Values} for a
 * brokerage account, right before being displayed to the user.
 *
 * @implNote Uses {@link T3Values#T3Values(Map, DerivedBoxesComputer)}.
 */
public final class T3 extends T3Values {
    /**
     * The logic for calculating boxes 50 and 51 (for eligible dividends) is the same as
     * the logic for calculating boxes 32 and 39 (for non-eligible dividends)&mdash;except
     * for some constants.
     * <p>
     * This enum has those constants. This lets the same code calculate the tax credit
     * for both the eligible and non-eligible paths (by factoring out the constants).
     * <p>
     * It is called {@link TaxCreditCascade} because of the intermediate boxes; the
     * calculation "cascades" from the actual dividend value to the tax credit.
     * This could be simplified; blame tax law.
     */
    @Getter
    private enum TaxCreditCascade {
        ELIGIBLE_DIVIDEND(
                "ELIGIBLE_DIVIDEND",
                "Eligible Dividend",
                Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS,
                1.38,
                Box.TAXABLE_AMOUNT_OF_ELIGIBLE_DIVIDENDS,
                0.150198,
                Box.DIVIDEND_TAX_CREDIT_FOR_ELIGIBLE_DIVIDENDS
        ),
        NON_ELIGIBLE_DIVIDEND(
                "NON_ELIGIBLE_DIVIDEND",
                "Non-Eligible Dividend",
                Box.ACTUAL_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS,
                1.15,
                Box.TAXABLE_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS,
                0.090301,
                Box.DIVIDEND_TAX_CREDIT_FOR_NON_ELIGIBLE_DIVIDENDS
        );

        static private final List<TaxCreditCascade> ALL = List.of(TaxCreditCascade.values());

        static public List<TaxCreditCascade> all() {
            return ALL;
        }

        /// Internal label for this value (e.g., {@code ELIGIBLE_DIVIDEND}).
        private final String label;

        /// The {@link Box} that contains the value of actual dividends for this cascade.
        private final Box actualDividendsBox;

        /// The gross-up factor from actual dividends to taxable dividends.
        private final double grossUpFactor;

        /// The name of the gross-up factor (e.g., {@code "Eligible Dividend Gross-Up Factor"}).
        private final String grossUpFactorName;

        /// The {@link Box} that receives the value of taxable dividends for this cascade.
        private final Box taxableDividendsBox;

        /// The factor to multiply {@link #taxableDividendsBox()} by to get the tax credit.
        private final double taxCreditFactor;

        /// The name of the tax credit factor (e.g., {@code "Eligible Dividend Tax Credit Factor"}).
        private final String taxCreditFactorName;

        /// The {@link Box} that receives the tax credit for this cascade.
        private final Box taxCreditBox;

        /**
         * The derived {@link Box}es whose values are calculated by this cascade.
         * <p>
         * This is always {@code List.of(}{@link #taxableDividendsBox()}{@code , }{@link #taxCreditBox()}{@code )}
         */
        private final List<Box> derivedBoxes;

        /// @param name Human-readable name of this cascade (e.g., {@code "Eligible Dividend"}).
        TaxCreditCascade(
                String label,
                String name,
                Box actualDividendsBox,
                double grossUpFactor,
                Box taxableDividendsBox,
                double taxCreditFactor,
                Box taxCreditBox
        ) {
            this.label = label;
            this.actualDividendsBox = actualDividendsBox;
            this.grossUpFactor = grossUpFactor;
            this.grossUpFactorName = name + " Gross-Up Factor";
            this.taxableDividendsBox = taxableDividendsBox;
            this.taxCreditFactor = taxCreditFactor;
            this.taxCreditFactorName = name + " Tax Credit Factor";
            this.taxCreditBox = taxCreditBox;
            this.derivedBoxes = List.of(taxableDividendsBox, taxCreditBox);
        }
    }

    /**
     * Compute a complete {@link T3} from {@code values}, tracing each step
     * to the pretty-printer {@code pp}.
     * <p>
     * This fills in every non-zero derived {@link Box}.
     */
    static public T3 traceCompute(PrettyPrinter pp, T3Values values) {
        return new T3(values.boxes(), boxes -> {
            // Figure out what boxes we're going to make and calculate the right
            // amount of padding to use in the formatting.
            int padToLength;
            {
                val newBoxes = TaxCreditCascade.all()
                        .stream()
                        .filter(x -> boxes.containsKey(x.actualDividendsBox()))
                        .map(TaxCreditCascade::derivedBoxes)
                        .flatMap(List::stream);
                padToLength = longestDescriptionWithBoxNumberLength(newBoxes);
            }

            val derivedBoxes = new TreeMap<Box, Double>();
            for (val cascade : TaxCreditCascade.all()) {
                if (!boxes.containsKey(cascade.actualDividendsBox())) {
                    continue;
                }

                double actualValue = boxes.get(cascade.actualDividendsBox());
                double taxableValue = actualValue * cascade.grossUpFactor();
                derivedBoxes.put(cascade.taxableDividendsBox(), taxableValue);

                pp.printf(
                        "%s = %s x %s (%s)\n",
                        cascade.taxableDividendsBox().description(),
                        cascade.actualDividendsBox().description(),
                        cascade.grossUpFactorName(),
                        TWO_DECIMALS.format(cascade.grossUpFactor())
                );
                pp.indent();
                pp.printf(
                        "- %s: %s x %s = %s\n",
                        Strings.padEnd(cascade.taxableDividendsBox().descriptionWithBoxNumber(),
                                padToLength, ' '),
                        MONEY_FOUR_DECIMALS.format(actualValue),
                        TWO_DECIMALS.format(cascade.grossUpFactor()),
                        MONEY_FOUR_DECIMALS.format(taxableValue)
                );
                pp.dedent();

                double taxCreditValue = taxableValue * cascade.taxCreditFactor();
                derivedBoxes.put(cascade.taxCreditBox(), taxCreditValue);

                pp.printf(
                        "%s = %s x %s (%s)\n",
                        cascade.taxCreditBox().description(),
                        cascade.taxableDividendsBox().description(),
                        cascade.taxCreditFactorName(),
                        SIX_DECIMALS.format(cascade.taxCreditFactor())
                );
                pp.indent();
                pp.printf(
                        "- %s: %s x %s = %s\n",
                        Strings.padEnd(cascade.taxCreditBox().descriptionWithBoxNumber(), padToLength, ' '),
                        MONEY_FOUR_DECIMALS.format(taxableValue),
                        SIX_DECIMALS.format(cascade.taxCreditFactor()),
                        MONEY_FOUR_DECIMALS.format(taxCreditValue)
                );
                pp.dedent();
            }

            return derivedBoxes;
        });
    }

    private T3(Map<Box, Double> boxes, DerivedBoxesComputer derivedBoxesComputer) {
        super(boxes, derivedBoxesComputer);
    }
}
