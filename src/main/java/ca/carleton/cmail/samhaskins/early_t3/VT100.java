package ca.carleton.cmail.samhaskins.early_t3;

import lombok.val;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.util.Locale;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

/**
 * Utilities for formatting printed text.
 * <p>
 * This class contains:
 * <ul>
 *     <li>Constants for VT100 formatting escape codes (e.g., {@link #VT100_DIM}).</li>
 *     <li>
 *         Functions for formatting a single {@link String} with VT100 codes (e.g., {@link #lightMagenta(String)}).<br>
 *         In practice these prepend the appropriate code and append {@link #VT100_RESET}.
 *     </li>
 *     <li>{@link #enable()}, which ensures VT100 escape code processing is turned on.</li>
 * </ul>
 * <p>
 * Additional codes/functions may be added to this class as required.
 *
 * @see #enable()
 */
public final class VT100 {
    static public final String VT100_RESET = "\u001B[0m";
    static public final String VT100_BRIGHT = "\u001B[1m";
    static public final String VT100_DIM = "\u001B[2m";
    static public final String VT100_BLUE = "\u001B[34m";
    static public final String VT100_CYAN = "\u001B[36m";
    static public final String VT100_LIGHT_RED = "\u001B[91m";
    static public final String VT100_LIGHT_GREEN = "\u001B[92m";
    static public final String VT100_LIGHT_YELLOW = "\u001B[93m";
    static public final String VT100_LIGHT_MAGENTA = "\u001B[95m";
    static public final String VT100_BG_LIGHT_YELLOW = "\u001B[103m";

    /// Make {@code s} cyan.
    static public String cyan(String s) {
        return VT100_CYAN + s + VT100_RESET;
    }

    /// Make {@code s} light green.
    static public String lightGreen(String s) {
        return VT100_LIGHT_GREEN + s + VT100_RESET;
    }

    /// Make {@code s} light yellow.
    static public String lightYellow(String s) {
        return VT100_LIGHT_YELLOW + s + VT100_RESET;
    }

    /// Make {@code s} light magenta.
    static public String lightMagenta(String s) {
        return VT100_LIGHT_MAGENTA + s + VT100_RESET;
    }

    /**
     * Highlight {@code s}.
     * <p>
     * This uses a blue foreground and light yellow background for a high level of contrast.
     */
    static public String highlight(String s) {
        return VT100_BLUE + VT100_BG_LIGHT_YELLOW + s + VT100_RESET;
    }

    /**
     * Enable processing of VT100 escape codes.
     * <p>
     * This is a no-op on every operating system except Windows.
     * <p>
     * On Windows, this adjusts the console mode to enable "virtual terminal processing".
     * This is only supported on Windows 10 or newer.
     *
     * @apiNote This does not support 32-bit Windows. Neither does Java 24+. No loss.
     */
    static public synchronized void enable() {
        boolean isWindows = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("win");
        if (!isWindows || isInitialized) {
            return;
        }

        val linker = Linker.nativeLinker();
        val kernel32 = SymbolLookup.libraryLookup("kernel32", Arena.global());

        // HANDLE GetStdHandle(DWORD nStdHandle);
        val GetStdHandle = linker.downcallHandle(
                kernel32.findOrThrow("GetStdHandle"),
                FunctionDescriptor.of(JAVA_LONG, JAVA_INT)
        );

        // BOOL GetConsoleMode(HANDLE hConsoleHandle, LPDWORD lpMode);
        // BOOL on Windows is four bytes, so a Java `int`.
        val GetConsoleMode = linker.downcallHandle(
                kernel32.findOrThrow("GetConsoleMode"),
                FunctionDescriptor.of(JAVA_INT, JAVA_LONG, ADDRESS.withTargetLayout(JAVA_INT))
        );

        // BOOL SetConsoleMode(HANDLE hConsoleHandle, DWORD dwMode);
        val SetConsoleMode = linker.downcallHandle(
                kernel32.findOrThrow("SetConsoleMode"),
                FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_INT)
        );

        try (val arena = Arena.ofConfined()) {
            val mode = arena.allocate(JAVA_INT);

            long hOut = (long) GetStdHandle.invokeExact(STD_OUTPUT_HANDLE);
            long hErr = (long) GetStdHandle.invokeExact(STD_ERROR_HANDLE);

            /*
             * This could fail if standard output is not connected to a console
             * (i.e., if it is redirected).
             *
             * We don't do anything differently in that case---VT100 processing
             * is already exactly as turned on as is possible and the subsequent
             * `SetConsoleMode` call will just harmlessly fail. Therefore, we
             * don't bother checking the return value.
             *
             * Future work could disable VT100 code output when redirected,
             * but that is not currently necessary/supported.
             */
            int _ = (int) GetConsoleMode.invokeExact(hOut, mode);
            int newOutMode = mode.get(JAVA_INT, 0)
                    | ENABLE_PROCESSED_OUTPUT
                    | ENABLE_VIRTUAL_TERMINAL_PROCESSING;
            int _ = (int) SetConsoleMode.invokeExact(hOut, newOutMode);

            int _ = (int) GetConsoleMode.invokeExact(hErr, mode);
            int newErrMode = mode.get(JAVA_INT, 0)
                    | ENABLE_PROCESSED_OUTPUT
                    | ENABLE_VIRTUAL_TERMINAL_PROCESSING;
            int _ = (int) SetConsoleMode.invokeExact(hErr, newErrMode);
        } catch (Throwable e) {
            // `MethodHandle#invokeExact` is declared as `throws Throwable`
            // because it can point to Java methods; here we know that native
            // functions can't actually throw checked exceptions. "Handle" it here,
            // rather than adding a spurious `throws Throwable` to the function.
            switch (e) {
                case Error err -> throw err;
                case RuntimeException rte -> throw rte;
                default -> throw new RuntimeException(e);
            }
        }

        isInitialized = true;
    }

    static private final int STD_OUTPUT_HANDLE = -11;
    static private final int STD_ERROR_HANDLE = -12;
    static private final int ENABLE_PROCESSED_OUTPUT = 0x00000001;
    static private final int ENABLE_VIRTUAL_TERMINAL_PROCESSING = 0x00000004;
    static private boolean isInitialized = false;

    private VT100() {} // static class
}
