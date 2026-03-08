package ca.carleton.cmail.samhaskins.early_t3;

import lombok.Getter;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

/**
 * Represents a box on a T3 or a T3 tax factors sheet submitted to CDS.
 * <p>
 * Boxes can be {@link #derived()} from other boxes or directly computed from distributions.
 * <p>
 * Box values are aggregated in a {@link T3Values}, which performs additional validation.
 */
@Getter
public enum Box {
    CAPITAL_GAINS(
            "CAPITAL_GAINS",
            21,
            "Capital Gains",
            false,
            "capitalGains"
    ),
    ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS(
            "ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS",
            49,
            "Actual Amount of Eligible Dividends",
            false,
            "actualAmountOfEligibleDividends"
    ),
    ACTUAL_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS(
            "ACTUAL_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS",
            23,
            "Actual Amount of Non-Eligible Dividends",
            false,
            "actualAmountOfNonEligibleDividends"
    ),
    FOREIGN_BUSINESS_INCOME(
            "FOREIGN_BUSINESS_INCOME",
            24,
            "Foreign Business Income",
            false,
            "foreignBusinessIncome"
    ),
    FOREIGN_NON_BUSINESS_INCOME(
            "FOREIGN_NON_BUSINESS_INCOME",
            25,
            "Foreign Non-Business Income",
            false,
            "foreignNonBusinessIncome"
    ),
    OTHER_INCOME(
            "OTHER_INCOME",
            26,
            "Other Income",
            false,
            "otherIncome"
    ),
    RETURN_OF_CAPITAL(
            "RETURN_OF_CAPITAL",
            42,
            "Return of Capital",
            false,
            "returnOfCapital"
    ),
    FOREIGN_BUSINESS_INCOME_TAX_PAID(
            "FOREIGN_BUSINESS_INCOME_TAX_PAID",
            33,
            "Foreign Business Income Tax Paid",
            false,
            "foreignBusinessIncomeTaxPaid"
    ),
    FOREIGN_NON_BUSINESS_INCOME_TAX_PAID(
            "FOREIGN_NON_BUSINESS_INCOME_TAX_PAID",
            34,
            "Foreign Non-Business Income Tax Paid",
            false,
            "foreignNonBusinessIncomeTaxPaid"
    ),
    TAXABLE_AMOUNT_OF_ELIGIBLE_DIVIDENDS(
            "TAXABLE_AMOUNT_OF_ELIGIBLE_DIVIDENDS",
            50,
            "Taxable Amount of Eligible Dividends",
            true,
            null
    ),
    DIVIDEND_TAX_CREDIT_FOR_ELIGIBLE_DIVIDENDS(
            "DIVIDEND_TAX_CREDIT_FOR_ELIGIBLE_DIVIDENDS",
            51,
            "Dividend Tax Credit for Eligible Dividends",
            true,
            null
    ),
    TAXABLE_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS(
            "TAXABLE_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS",
            32,
            "Taxable Amount of Non-Eligible Dividends",
            true,
            null
    ),
    DIVIDEND_TAX_CREDIT_FOR_NON_ELIGIBLE_DIVIDENDS(
            "DIVIDEND_TAX_CREDIT_FOR_NON_ELIGIBLE_DIVIDENDS",
            39,
            "Dividend Tax Credit for Non-Eligible Dividends",
            true,
            null
    );

    static private final List<Box> ALL_BOXES = List.of(Box.values());

    static public List<Box> allBoxes() {
        return ALL_BOXES;
    }

    /// Internal label for this box (e.g., {@code "CAPITAL_GAINS"}).
    private final String label;

    /// This box's number as assigned by CRA (e.g., 21 for capital gains).
    private final int number;

    /// Human-readable description or label for this box.
    private final String description;

    /**
     * Human-readable description or label for this box that includes the box number.
     *
     * @apiNote Always {@code String.format("%s (Box %s)", description(), number());}.
     */
    private final String descriptionWithBoxNumber;

    /// {@code true} if this box's value is derived from the value of other boxes.
    private final boolean derived;

    /// JSON key for this box's value, or {@code null} for derived boxes.
    private final @Nullable String jsonKey;

    Box(String label, int number, String description, boolean derived, @Nullable String jsonKey) {
        if (derived && null != jsonKey) {
            throw new IllegalArgumentException("derived boxes must not have a JSON key");
        }
        if (!derived && null == jsonKey) {
            throw new IllegalArgumentException("non-derived boxes must have a JSON key");
        }

        this.label = label;
        this.number = number;
        this.description = description;
        this.descriptionWithBoxNumber = String.format("%s (Box %s)", description, number);
        this.derived = derived;
        this.jsonKey = jsonKey;
    }
}
