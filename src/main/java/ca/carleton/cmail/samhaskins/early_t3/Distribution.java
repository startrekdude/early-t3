package ca.carleton.cmail.samhaskins.early_t3;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A distribution made from {@link #asset()} with record date {@link #recordDate()}
 * and payment date {@link #paymentDate()}, totaling {@link #total()} and broken down
 * into {@link #t3Values()} tax factors.
 * <p>
 * The constructor verifies that all the provided values make sense, and cross-checks
 * them against the {@link #total()}. You can never be too careful.
 *
 * @param capitalGainsDistributedAsCash {@code true} if this distribution's capital gains
 *                                      were distributed as cash.
 *                                      <p>
 *                                      False by default. It is more common to re-invest
 *                                      capital gains, creating a "phantom distribution".
 *                                      <p>
 *                                      Used to compute {@link #brokerageLogEntry(double)}.
 */
public record Distribution(
        String asset,
        LocalDate recordDate,
        LocalDate paymentDate,
        double total,
        boolean capitalGainsDistributedAsCash,
        T3Values t3Values
) {
    static private final String JSON_KEY_NAME = "name";
    static private final String JSON_KEY_DISTRIBUTIONS = "distributions";
    static private final String JSON_KEY_RECORD_DATE = "recordDate";
    static private final String JSON_KEY_PAYMENT_DATE = "paymentDate";
    static private final String JSON_KEY_TOTAL = "total";
    static private final String JSON_KEY_CAPITAL_GAINS_DISTRIBUTED_AS_CASH = "capitalGainsDistributedAsCash";

    static public Stream<Distribution> distributionsFromJson(JSONObject json) {
        String asset = json.getString(JSON_KEY_NAME);
        JSONArray distributions = json.getJSONArray(JSON_KEY_DISTRIBUTIONS);
        return IntStream.range(0, distributions.length())
                .mapToObj(i -> {
                    try {
                        return fromJson(asset, distributions.getJSONObject(i));
                    } catch (DateTimeParseException | JSONException | IllegalArgumentException e) {
                        throw new IllegalArgumentException(String.format("error parsing distribution %s", i), e);
                    }
                });
    }

    static public Distribution fromJson(String asset, JSONObject json) {
        return new Distribution(
                asset,
                JsonSupport.getDate(json, JSON_KEY_RECORD_DATE),
                JsonSupport.getDate(json, JSON_KEY_PAYMENT_DATE),
                json.getDouble(JSON_KEY_TOTAL),
                json.optBoolean(JSON_KEY_CAPITAL_GAINS_DISTRIBUTED_AS_CASH, false),
                T3Values.fromJson(json)
        );
    }

    /**
     * An estimate (that tries to be fairly accurate) of the brokerage log entry that
     * would be seen if this distribution was received for {@code ownedShares} shares.
     * <p>
     * Useful to help the user verify they have entered the correct information.
     */
    public double brokerageLogEntry(double ownedShares) {
        if (capitalGainsDistributedAsCash) {
            return total * ownedShares;
        } else {
            return (total - t3Values.get(Box.CAPITAL_GAINS)) * ownedShares;
        }
    }

    public Distribution {
        if (!paymentDate.isAfter(recordDate)) {
            throw new IllegalArgumentException("payment date must be after record date");
        }

        double checkTotal = t3Values.get(Box.CAPITAL_GAINS)
                + t3Values.get(Box.ACTUAL_AMOUNT_OF_ELIGIBLE_DIVIDENDS)
                + t3Values.get(Box.ACTUAL_AMOUNT_OF_NON_ELIGIBLE_DIVIDENDS)
                + t3Values.get(Box.FOREIGN_BUSINESS_INCOME)
                - t3Values.get(Box.FOREIGN_BUSINESS_INCOME_TAX_PAID)
                + t3Values.get(Box.FOREIGN_NON_BUSINESS_INCOME)
                - t3Values.get(Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID)
                + t3Values.get(Box.OTHER_INCOME)
                + t3Values.get(Box.RETURN_OF_CAPITAL);
        if (Math.abs(total - checkTotal) > Constants.EPSILON) {
            throw new IllegalArgumentException("provided values do not add to total");
        }
    }
}
