package ca.carleton.cmail.samhaskins.early_t3;

import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Table;
import com.google.common.collect.TreeBasedTable;
import lombok.val;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Function;

import static ca.carleton.cmail.samhaskins.early_t3.Constants.FOUR_DECIMALS;
import static ca.carleton.cmail.samhaskins.early_t3.Constants.MONEY_TWO_DECIMALS;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.VT100_DIM;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.VT100_RESET;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.cyan;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.highlight;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.lightMagenta;
import static com.google.common.base.Verify.verifyNotNull;

/**
 * Build complete T3 tax slips from distribution and owned asset records.
 * <p>
 * Be warned, this doesn't handle every possible box or case: it is intended to support
 * my buy-and-hold ETF use case only.
 * <p>
 * Functions in this class expect the input data to be provided as domain objects;
 * it does not handle parsing from files/user input/etc.
 *
 * @see #computeAll(PrettyPrinter, Multimap, List)
 */
public final class SyntheticT3 {
    /**
     * Given the necessary distribution and owned asset records, compute T3 tax
     * slips for multiple brokerage accounts at once.
     * <p>
     * All individual steps are traced to the pretty-printer {@code pp} for
     * verification.
     *
     * @param distributions {@link Distribution}s broken down by asset.
     * @return A mapping of brokerage account names to {@link T3} tax slips.
     * @implNote This is the only function exposed publicly by the class and
     * must take care to maintain the invariants expected by the internal
     * functions it calls (e.g., it must make sure that all {@link OwnedAssetRecord}s
     * in a call to {@link #computeSingleAccount(PrettyPrinter, Multimap, Multimap)}
     * refer to the same account).
     */
    static public SortedMap<String, T3> computeAll(
            PrettyPrinter pp,
            Multimap<String, Distribution> distributions,
            List<OwnedAssetRecord> ownedAssetRecords
    ) {
        Table<String, String, List<OwnedAssetRecord>> recordsByAccountAndAsset = TreeBasedTable.create();
        for (val record : ownedAssetRecords) {
            if (!recordsByAccountAndAsset.contains(record.account(), record.asset())) {
                recordsByAccountAndAsset.put(record.account(), record.asset(), new ArrayList<>());
            }
            verifyNotNull(recordsByAccountAndAsset.get(record.account(), record.asset())).add(record);
        }

        val result = new TreeMap<String, T3>();
        for (String account : recordsByAccountAndAsset.rowKeySet()) {
            pp.printf("Computing T3 for account '%s':\n", lightMagenta(account));
            val byAssetMultimap = recordsByAccountAndAsset.row(account)
                    .entrySet()
                    .stream()
                    .collect(ImmutableListMultimap.flatteningToImmutableListMultimap(
                            x -> verifyNotNull(x.getKey()),
                            x -> x.getValue().stream()
                    ));

            pp.indent();

            T3 accountT3 = computeSingleAccount(pp, distributions, byAssetMultimap);
            result.put(account, accountT3);

            pp.dedent();
            pp.printf("Account '%s' complete.\n\n", lightMagenta(account));
        }

        return result;
    }

    /**
     * Compute a {@link T3} for a single brokerage account.
     * <p>
     * All {@link OwnedAssetRecord}s in {@code ownedAssetRecords} must refer to
     * the same account or the result is undefined. It is, however, OK to pass
     * in {@link Distribution}s of assets that weren't even held by the account
     * (&hellip;assuming you also pass in distributions of assets that <em>were</em>).
     *
     * @param distributions     {@link Distribution}s broken down by asset.
     * @param ownedAssetRecords {@link OwnedAssetRecord}s broken down by asset.
     */
    static private T3 computeSingleAccount(
            PrettyPrinter pp,
            Multimap<String, Distribution> distributions,
            Multimap<String, OwnedAssetRecord> ownedAssetRecords
    ) {
        T3Values acc = T3Values.ALL_ZERO;
        for (String asset : ownedAssetRecords.keySet()) {
            pp.printf("Asset '%s':\n", cyan(asset));
            if (!distributions.containsKey(asset)) {
                throw new IllegalArgumentException(String.format("no distributions for asset '%s'", asset));
            }

            val assetsByDate = ownedAssetRecords.get(asset)
                    .stream()
                    // There definitely shouldn't be more than one record per date,
                    // assuming the caller did the right thing and didn't pass records
                    // for more than one brokerage. `toImmutableMap` will throw if there is.
                    .collect(ImmutableMap.toImmutableMap(OwnedAssetRecord::date, Function.identity()));

            pp.indent();
            T3Values valuesForAsset = computeSingleAsset(pp, distributions.get(asset), assetsByDate);
            if (T3Values.ALL_ZERO == acc) {
                acc = valuesForAsset;
            } else {
                pp.printf("Add values for '%s' to values already calculated for this account:\n", asset);
                pp.indent();
                acc = T3Values.traceAdd(pp, acc, valuesForAsset);
                pp.dedent();
            }
            pp.dedent();
            pp.println();
        }

        pp.println("Calculate derived boxes:");
        pp.indent();
        T3 result = T3.traceCompute(pp, acc);
        pp.dedent();

        return result;
    }

    /**
     * Compute {@link T3Values} for a single asset, taking into account all
     * distributions and the number of shares owned on distribution dates.
     * <p>
     * For each distribution, an estimation of the brokerage log entry that
     * resulted from it is printed to aid verification.
     *
     * @apiNote It is the caller's responsibility to segregate records by
     * brokerage account, if that behavior is desired.
     */
    static private T3Values computeSingleAsset(
            PrettyPrinter pp,
            Collection<Distribution> distributions,
            Map<LocalDate, OwnedAssetRecord> assetsByDate
    ) {
        T3Values acc = T3Values.ALL_ZERO;
        for (val distribution : distributions) {
            pp.printf(
                    "Distribution with record date %s and payment date %s:\n",
                    highlight(distribution.recordDate().toString()),
                    highlight(distribution.paymentDate().toString())
            );
            pp.indent();

            @Nullable OwnedAssetRecord sharesAsOfRecordDate = assetsByDate.get(distribution.recordDate());
            if (null == sharesAsOfRecordDate) {
                throw new IllegalArgumentException(String.format(
                        "no data for # of owned '%s' shares on %s", distribution.asset(), distribution.recordDate()));
            }
            double ownedShares = sharesAsOfRecordDate.ownedShares();

            double brokerageLogEntry = distribution.brokerageLogEntry(ownedShares);
            pp.printf(
                    "You should have received %s on or about %s.\n",
                    highlight(MONEY_TWO_DECIMALS.format(brokerageLogEntry)),
                    highlight(distribution.paymentDate().toString())
            );

            pp.printf("Multiply the # of shares (%s) by the T3 factor breakdown of the distribution:\n",
                    highlight(FOUR_DECIMALS.format(ownedShares)));
            pp.indent();
            T3Values distValues = T3Values.traceMultiplyBy(pp, ownedShares, distribution.t3Values());
            pp.dedent();

            if (T3Values.ALL_ZERO == acc) {
                acc = distValues;
            } else {
                pp.print(VT100_DIM);
                pp.println("Add the result to the values already calculated for this asset:");
                pp.indent();
                acc = T3Values.traceAdd(pp, acc, distValues);
                pp.dedent();
            }

            pp.dedent();
            pp.print(VT100_RESET);
        }

        return acc;
    }

    private SyntheticT3() {} // static class
}
