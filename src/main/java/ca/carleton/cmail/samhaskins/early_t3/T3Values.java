package ca.carleton.cmail.samhaskins.early_t3;

import com.google.common.base.Strings;
import com.google.common.collect.Sets;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.val;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.json.JSONObject;

import java.util.Collections;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ca.carleton.cmail.samhaskins.early_t3.Constants.FOUR_DECIMALS;
import static ca.carleton.cmail.samhaskins.early_t3.Constants.MONEY_FOUR_DECIMALS;
import static ca.carleton.cmail.samhaskins.early_t3.Constants.MONEY_TWO_DECIMALS;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.highlight;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.lightGreen;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.lightYellow;

/**
 * A collection of values for T3 boxes.
 * <p>
 * This is used to represent, manipulate, and aggregate T3 tax factors from
 * sheets uploaded to CDS as well as to be the base class for a fully-computed T3.
 * <p>
 * Any unspecified boxes are assumed to have the value of 0.
 * <p>
 * Only a fully computed T3 has values for the {@link Box#derived()} boxes;
 * the logic to compute these lives in the subclass {@link T3} (see {@link DerivedBoxesComputer}).
 *
 * @see Box
 * @see T3
 */
@EqualsAndHashCode
public sealed class T3Values permits T3 {
    /**
     * Return the result of multiplying {@code right} by {@code left}, tracing
     * each step to the pretty-printer {@code pp}.
     * <p>
     * Individual operands are highlighted in the output for verification.
     */
    static public T3Values traceMultiplyBy(PrettyPrinter pp, double left, T3Values right) {
        val newBoxes = new TreeMap<Box, Double>();
        int padToLength = longestDescriptionWithBoxNumberLength(right.boxes.keySet().stream());
        for (val box : right.boxes.keySet()) {
            if (box.derived()) {
                continue; // Derived boxes don't go in a `T3Values` - use `T3#traceCompute`.
            }
            val rightValue = right.boxes.get(box);
            double result = left * rightValue;
            newBoxes.put(box, result);
            pp.printf(
                    "- %s: %s x %s = %s\n",
                    Strings.padEnd(box.descriptionWithBoxNumber(), padToLength, ' '),
                    highlight(FOUR_DECIMALS.format(left)),
                    highlight(MONEY_FOUR_DECIMALS.format(rightValue)),
                    MONEY_FOUR_DECIMALS.format(result)
            );
        }
        return new T3Values(newBoxes);
    }

    /**
     * Return the result of adding {@code left} to {@code right}, tracing
     * each step to the pretty-printer {@code pp}.
     */
    static public T3Values traceAdd(PrettyPrinter pp, T3Values left, T3Values right) {
        val newBoxes = new TreeMap<Box, Double>();
        int padToLength = longestDescriptionWithBoxNumberLength(Stream.concat(
                left.boxes.keySet().stream(),
                right.boxes.keySet().stream()
        ));
        for (val box : Sets.union(left.boxes.keySet(), right.boxes.keySet())) {
            if (box.derived()) {
                continue; // Derived boxes don't go in a `T3Values` - use `T3#traceCompute`.
            }
            val leftValue = left.get(box);
            val rightValue = right.get(box);
            double result = leftValue + rightValue;
            newBoxes.put(box, result);
            pp.printf(
                    "- %s: %s + %s = %s\n",
                    Strings.padEnd(box.descriptionWithBoxNumber(), padToLength, ' '),
                    MONEY_FOUR_DECIMALS.format(leftValue),
                    MONEY_FOUR_DECIMALS.format(rightValue),
                    MONEY_FOUR_DECIMALS.format(result)
            );
        }
        return new T3Values(newBoxes);
    }

    /// Return the length of the longest {@link Box#descriptionWithBoxNumber()} in {@code boxes}.
    static protected int longestDescriptionWithBoxNumberLength(Stream<? extends Box> boxes) {
        return boxes.map(Box::descriptionWithBoxNumber)
                .mapToInt(String::length)
                .max()
                .orElse(0);
    }

    static public T3Values fromJson(JSONObject json) {
        val boxMapping = new TreeMap<Box, Double>();
        for (Box box : Box.allBoxes()) {
            @Nullable String jsonKey = box.jsonKey();
            if (null != jsonKey && json.has(jsonKey)) {
                boxMapping.put(box, json.getDouble(jsonKey));
            }
        }
        return new T3Values(boxMapping);
    }

    /**
     * A function that may be provided to the {@code protected} constructor by a subclass
     * to compute derived boxes. It accepts the mapping of non-derived boxes and returns
     * a mapping of derived boxes to add to its {@link T3Values} superclass.
     * <p>
     * Traditionally this would be done via a non-{@code final} method, but that makes
     * it impossible for the derived boxes computer to have access to a {@link PrettyPrinter},
     * without awkwardly passing it through and mixing concerns. Allowing the subclass
     * to directly provide the function to use avoids this issue (as it can have whatever
     * it wants in its closure).
     * <p>
     * It's also now widely regarded as a bad idea for a superclass constructor to call
     * an overridable method; see <em>Effective Java</em> item 17.
     */
    @FunctionalInterface
    protected interface DerivedBoxesComputer {
        /// A {@link DerivedBoxesComputer} that doesn't do anything.
        DerivedBoxesComputer NONE = _ -> Map.of();

        /// @see DerivedBoxesComputer
        Map<Box, Double> computeDerivedBoxes(Map<Box, Double> otherBoxes);
    }

    static public final T3Values ALL_ZERO = new T3Values(new TreeMap<>());

    /// The mapping of (non-zero) boxes to values.
    /// This is guaranteed to not be modifiable.
    @Getter(AccessLevel.PROTECTED)
    private final SortedMap<Box, Double> boxes;

    // For external use: accept any {@code Map} and make a copy for us.
    public T3Values(Map<Box, Double> boxes) {
        this(new TreeMap<>(boxes), DerivedBoxesComputer.NONE);
    }

    protected T3Values(Map<Box, Double> boxes, DerivedBoxesComputer derivedBoxesComputer) {
        this(new TreeMap<>(boxes), derivedBoxesComputer);
    }

    // For internal use: accept a {@code TreeMap} directly.
    // Calling code must maintain the invariant that the passed-in {@code TreeMap} will not
    // be used again after, as that could break immutability.
    private T3Values(TreeMap<Box, Double> boxes) {
        this(boxes, DerivedBoxesComputer.NONE);
    }

    private T3Values(TreeMap<Box, Double> boxes, DerivedBoxesComputer derivedBoxesComputer) {
        for (val box : boxes.keySet()) {
            if (box.derived()) {
                throw new IllegalArgumentException(
                        String.format("may not provide a value for derived box %s", box.label()));
            }
        }

        val derivedEntries = derivedBoxesComputer.computeDerivedBoxes(Collections.unmodifiableMap(boxes));
        if (derivedEntries.keySet().stream().anyMatch(Predicate.not(Box::derived))) {
            throw new RuntimeException("subclass's derivedBoxesComputer may not override non-derived entries");
        }
        boxes.putAll(derivedEntries);

        for (val entry : boxes.entrySet()) {
            if (0 > entry.getValue()) {
                throw new IllegalArgumentException(
                        String.format("box %s: may not be negative", entry.getKey().label()));
            }
        }

        // 0 is stored implicitly, not explicitly
        // Remove it so equal objects compare equal
        boxes.entrySet().removeIf(x -> 0.0 == x.getValue());

        if (boxes.getOrDefault(Box.FOREIGN_BUSINESS_INCOME_TAX_PAID, 0.0) >
                boxes.getOrDefault(Box.FOREIGN_BUSINESS_INCOME, 0.0)) {
            throw new IllegalArgumentException("tax paid on foreign business income is " +
                    "greater than foreign business income");
        }

        if (boxes.getOrDefault(Box.FOREIGN_NON_BUSINESS_INCOME_TAX_PAID, 0.0) >
                boxes.getOrDefault(Box.FOREIGN_NON_BUSINESS_INCOME, 0.0)) {
            throw new IllegalArgumentException("tax paid on foreign non-business income is " +
                    "greater than foreign non-business income");
        }

        this.boxes = Collections.unmodifiableSortedMap(boxes);
    }

    public final double get(Box key) {
        return boxes.getOrDefault(key, 0.0);
    }

    public final void prettyPrint(PrettyPrinter pp) {
        int padToLength = longestDescriptionWithBoxNumberLength(boxes.keySet().stream());
        for (val box : boxes.keySet()) {
            pp.printf(
                    "%s (Box %s)%s = %s\n",
                    lightYellow(box.description()),
                    lightYellow(Integer.toString(box.number())),
                    " ".repeat(padToLength - box.descriptionWithBoxNumber().length()),
                    lightGreen(MONEY_TWO_DECIMALS.format(boxes.get(box)))
            );
        }
    }

    @Override
    public final String toString() {
        val boxesString = boxes.entrySet()
                .stream()
                .map(x ->
                        x.getKey().label() + "=" + MONEY_FOUR_DECIMALS.format(x.getValue()))
                .collect(Collectors.joining(", "));
        return getClass().getSimpleName() + "(" + boxesString + ")";
    }
}
