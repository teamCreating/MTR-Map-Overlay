package io.github.teamcreating.mtrmap.extension;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MtrNameFormatTest {
    @Test
    void separatesBranchesFromTranslatedNames() {
        assertEquals("Gold Line  Westbound", MtrNameFormat.format("Gold|Line || Westbound"));
    }

    @Test
    void formatsPipeDelimitersAndCollapsesExtraWhitespace() {
        assertEquals("", MtrNameFormat.format(null));
        assertEquals("", MtrNameFormat.format("   "));
        assertEquals("滨海 Binhai", MtrNameFormat.format("滨海|Binhai"));
        assertEquals("2号线 Line 2  甘地>滨北→南苑T2 Nanyuan T2",
                MtrNameFormat.format("2号线|Line 2||甘地>滨北→南苑T2|Nanyuan T2"));
        assertEquals("7号线  新海>甘地", MtrNameFormat.format("7号线 || 新海>甘地"));
        assertEquals("—", MtrNameFormat.formatOrDash(null));
        assertEquals("—", MtrNameFormat.formatOrDash(" | || "));
        assertEquals("Alpha Beta", MtrNameFormat.formatOrDash("Alpha|Beta"));
    }
}
