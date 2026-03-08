package ca.carleton.cmail.samhaskins.early_t3;

import lombok.RequiredArgsConstructor;
import lombok.val;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.util.Iterator;
import java.util.stream.Stream;

/**
 * Utility object for pretty-printing.
 * <p>
 * This class is similar to a {@link PrintWriter} but it maintains an indentation level
 * and prints lines with the appropriate indentation prepended. This makes re-using the
 * same pretty-printing code at different levels of indentation seamless.
 * <p>
 * One level of indentation is always three spaces ({@code "   "}); this is not currently
 * user-configurable.
 * <p>
 * This class is not thread-safe.
 */
@RequiredArgsConstructor
public final class PrettyPrinter {
    static private final String ONE_INDENT_LEVEL = "   ";

    /**
     * Iterate over the lines in a {@link String}.
     * <p>
     * This is <em>almost</em> equivalent to {@link String#lines()}, but with
     * one key difference: {@link String#lines()} will not return a final empty
     * line, so, e.g., {@code "foo\n"} and {@code "foo"} appear completely
     * identical to consuming code.
     * <p>
     * This corrects that flaw by including an additional empty string in the
     * returned iterator if the final character of {@code s} is {@code '\n'}.
     */
    static private Iterator<String> lines(String s) {
        if (s.endsWith("\n")) {
            return Stream.concat(s.lines(), Stream.of("")).iterator();
        } else {
            return s.lines().iterator();
        }
    }

    private final PrintWriter pw;
    private int indentLevel = 0;
    private boolean atStartOfLine = true;

    public PrettyPrinter(OutputStream os) {
        this(new PrintWriter(os, true));
    }

    /// Increase the indentation level.
    public void indent() {
        ++indentLevel;
    }

    /**
     * Decrease the indentation level.
     * <p>
     * If the indentation level is already 0, this does nothing.
     */
    public void dedent() {
        indentLevel = Math.max(indentLevel - 1, 0);
    }

    private void printIndent() {
        for (int i = 0; i < indentLevel; ++i) {
            pw.print(ONE_INDENT_LEVEL);
        }
    }

    public void print(String s) {
        val lines = lines(s);
        while (lines.hasNext()) {
            val line = lines.next();

            // We don't do anything, even print the indent, for empty lines.
            if (!line.isEmpty()) {
                if (atStartOfLine) {
                    printIndent();
                    atStartOfLine = false;
                }
                pw.print(line);
            }

            // This corresponds to a newline in the original string - handle it.
            if (lines.hasNext()) {
                println();
            }
        }
    }

    public void println() {
        pw.println();
        atStartOfLine = true;
    }

    public void println(String s) {
        print(s);
        println();
    }

    public void printf(String s, @Nullable Object... args) {
        print(String.format(s, args));
    }
}
