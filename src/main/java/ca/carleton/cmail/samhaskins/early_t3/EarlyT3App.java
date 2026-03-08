package ca.carleton.cmail.samhaskins.early_t3;

import com.google.common.base.VerifyException;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import lombok.val;
import org.checkerframework.checker.nullness.qual.EnsuresNonNull;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;

import static ca.carleton.cmail.samhaskins.early_t3.VT100.VT100_BRIGHT;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.VT100_LIGHT_RED;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.VT100_RESET;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.highlight;
import static ca.carleton.cmail.samhaskins.early_t3.VT100.lightMagenta;
import static com.google.common.base.Verify.verifyNotNull;

/**
 * Create your T3 tax slip as soon as all the funds you invested in have uploaded
 * tax factor breakdowns to CDS. This is often considerably earlier than your lazy
 * brokerage will make it available to you.
 * <p>
 * This was created for my own personal use and is unlikely to handle complicated
 * or esoteric situations correctly. You have been warned!
 * <p>
 * This class is the entry point of the application and orchestrates the overall logic,
 * but implements little itself. Its responsibilities are further divided as follows:
 * <ol>
 *     <li>
 *         {@link #main(String[])} parses the arguments and hands them off to
 *         {@link #run(PrettyPrinter, Path, Path)}. It also pretty-prints any
 *         exceptions raised.
 *     </li>
 *     <li>
 *         {@link #run(PrettyPrinter, Path, Path)} reads in the data, hands it
 *         off to {@link SyntheticT3} for computations, and presents the results.
 *     </li>
 * </ol>
 */
public final class EarlyT3App {
    /// @see EarlyT3App
    static void main(String[] args) {
        VT100.enable();

        if (args.length < 2) {
            System.err.printf("Usage: early-t3-%s path/to/distributions path/to/assets\n", version());
            return;
        }

        Path distributionsPath = Path.of(args[0]);
        Path assetsPath = Path.of(args[1]);

        PrettyPrinter ppOut = new PrettyPrinter(System.out);
        PrettyPrinter ppErr = new PrettyPrinter(System.err);

        try {
            run(ppOut, distributionsPath, assetsPath);
        } catch (Exception e) {
            ppErr.print(VT100_LIGHT_RED);
            ppErr.printf("Error: %s: %s", e.getClass().getSimpleName(), e.getMessage());
            @Nullable Throwable cause = e.getCause();
            while (cause != null) {
                ppErr.println();
                ppErr.printf("Caused by: %s: %s", cause.getClass().getSimpleName(), cause.getMessage());
                cause = cause.getCause();
            }
            ppErr.println(VT100_RESET);
        }
    }

    /// @see EarlyT3App
    static private void run(PrettyPrinter pp, Path distributionsPath, Path assetsPath) throws Exception {
        ensureDirectory(distributionsPath);
        ensureDirectory(assetsPath);

        Multimap<String, Distribution> distributions;
        // The odd "stream-to-iterator" logic here is required as `Stream#map` can't
        // accept a function that throws a checked exception, i.e. an `IOException`
        // when reading the file.
        try (val files = Files.walk(distributionsPath).filter(EarlyT3App::isJsonFile)) {
            val builder = ImmutableMultimap.<String, Distribution>builder();
            for (val path : (Iterable<Path>) files::iterator) {
                try {
                    val json = new JSONObject(Files.readString(path));
                    Distribution.distributionsFromJson(json)
                            .forEach(x -> builder.put(x.asset(), x));
                } catch (Exception e) {
                    throw new Exception(String.format("error parsing '%s'", path), e);
                }
            }
            distributions = builder.build();
        }

        List<OwnedAssetRecord> assets;
        try (val files = Files.walk(assetsPath).filter(EarlyT3App::isJsonFile)) {
            val builder = new LinkedHashSet<OwnedAssetRecord>(); // discard duplicates
            for (val path : (Iterable<Path>) files::iterator) {
                try {
                    val json = new JSONObject(Files.readString(path));
                    OwnedAssetRecord.ownedAssetRecordsFromJson(json)
                            .forEach(builder::add);
                } catch (Exception e) {
                    throw new Exception(String.format("error parsing '%s'", path), e);
                }
            }
            assets = List.copyOf(builder);
        }

        pp.printf("Loaded %s asset(s) with %s distribution(s).\n",
                distributions.keySet().size(), distributions.size());
        pp.indent();
        for (String asset : distributions.keySet()) {
            pp.printf("- %s: %s distributions\n", asset, distributions.get(asset).size());
        }
        pp.dedent();

        pp.printf("Loaded %s record(s) of owned assets.\n", assets.size());
        pp.println("Beginning computation...");
        pp.printf("Note: Values that are %s can be directly cross-checked against your records.\n",
                highlight("highlighted"));
        pp.println();

        val results = SyntheticT3.computeAll(pp, distributions, assets);

        pp.println(VT100_BRIGHT);
        pp.println("========================================");
        pp.println("RESULTS");
        pp.println("========================================");
        pp.println(VT100_RESET);

        for (val entry : results.entrySet()) {
            val account = entry.getKey();
            val t3 = entry.getValue();

            pp.printf("Early T3 for '%s':\n", lightMagenta(account));
            pp.indent();
            t3.prettyPrint(pp);
            pp.println();
            pp.dedent();
        }
    }

    static private final String VERSION_RESOURCE_NAME = "version.properties";
    static private final String KEY_VERSION = "version";
    static private final String DEFAULT_VERSION = "UNKNOWN";
    static private @MonotonicNonNull String version = null;

    /**
     * Return the version of {@link EarlyT3App}, or a reasonable default value
     * if unknown.
     *
     * @implNote The build process places the version in the resource file
     * {@code "version.properties"} at key {@code "version"}.
     */
    @EnsuresNonNull("version")
    static public synchronized String version() {
        if (null != version) {
            return version;
        }

        try (@Nullable InputStream is = EarlyT3App.class.getResourceAsStream(VERSION_RESOURCE_NAME)) {
            val props = new Properties();
            props.load(verifyNotNull(is));
            version = props.getProperty(KEY_VERSION, DEFAULT_VERSION);
        } catch (IOException | VerifyException _) {
            version = DEFAULT_VERSION;
        }

        return version;
    }

    static private final String FILE_EXTENSION_JSON = ".json";

    /// Return {@code true} if {@code path} is a file with a name ending in {@code .json}.
    static private boolean isJsonFile(Path path) {
        return Files.isRegularFile(path) &&
                verifyNotNull(path.getFileName()).toString().endsWith(FILE_EXTENSION_JSON);
    }

    /// Throw an {@link IllegalArgumentException} if {@code path} is not a directory.
    static private void ensureDirectory(Path path) throws IllegalArgumentException {
        if (!Files.isDirectory(path)) {
            throw new IllegalArgumentException(String.format("'%s': not a directory", path));
        }
    }

    private EarlyT3App() {} // static class
}
