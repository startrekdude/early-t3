package ca.carleton.cmail.samhaskins.early_t3;

import java.text.DecimalFormat;
import java.text.Format;

/// It's worth noting that none of the {@link Format} objects provided by this
/// class are thread-safe.
/* package-private */ final class Constants {
    /// Two {@code double}s are considered equal if they differ by less than this value.
    static public final double EPSILON = 1e-8;

    static public final Format TWO_DECIMALS = new DecimalFormat("0.00");
    static public final Format FOUR_DECIMALS = new DecimalFormat("0.0000");
    static public final Format SIX_DECIMALS = new DecimalFormat("0.000000");
    static public final Format MONEY_TWO_DECIMALS = new DecimalFormat("$0.00");
    static public final Format MONEY_FOUR_DECIMALS = new DecimalFormat("$0.0000");

    private Constants() {} // static class
}
