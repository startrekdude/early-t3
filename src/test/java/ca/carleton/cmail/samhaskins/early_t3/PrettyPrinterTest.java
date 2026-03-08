package ca.carleton.cmail.samhaskins.early_t3;

import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;

import static com.google.common.truth.Truth.assertThat;
import static java.lang.System.lineSeparator;

public final class PrettyPrinterTest {
    @Test
    public void testPrettyPrinter() {
        StringWriter sw = new StringWriter();
        PrettyPrinter pp = new PrettyPrinter(new PrintWriter(sw, true));

        pp.print("alpha");
        String expected = "alpha";
        assertThat(sw.toString()).isEqualTo(expected);

        pp.indent();
        pp.print(" beta");
        expected += " beta";
        assertThat(sw.toString()).isEqualTo(expected);

        pp.println();
        expected += lineSeparator();
        assertThat(sw.toString()).isEqualTo(expected);

        pp.print("\n");
        expected += lineSeparator();
        assertThat(sw.toString()).isEqualTo(expected);

        pp.print("milk\neggs\nbacon\n");
        expected += "   milk" + lineSeparator() + "   eggs" + lineSeparator() + "   bacon" + lineSeparator();
        assertThat(sw.toString()).isEqualTo(expected);

        pp.print("pepperoni");
        pp.print(" pizza\n");
        expected += "   pepperoni pizza" + lineSeparator();
        assertThat(sw.toString()).isEqualTo(expected);

        pp.indent();
        pp.print("\ngamma ray");
        expected += lineSeparator() + "      gamma ray";
        assertThat(sw.toString()).isEqualTo(expected);

        pp.dedent();
        pp.print(" radiation\n");
        expected += " radiation" + lineSeparator();
        assertThat(sw.toString()).isEqualTo(expected);

        pp.printf("\n- %s\n- %s\n", 1, 2);
        expected += lineSeparator() + "   - 1" + lineSeparator() + "   - 2" + lineSeparator();
        assertThat(sw.toString()).isEqualTo(expected);

        pp.indent();
        pp.indent();
        pp.indent();
        pp.print("hello world");
        expected += "            hello world";
        assertThat(sw.toString()).isEqualTo(expected);
    }
}
