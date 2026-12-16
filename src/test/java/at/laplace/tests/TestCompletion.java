package at.laplace.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import at.laplace.tmpxplugin.ui.editor.PrefixExtractor;
import at.laplace.tmpxplugin.ui.editor.PrefixExtractor.Prefix;
import at.laplace.tmpxplugin.ui.editor.PrefixExtractor.PrefixType;

class TestCompletion {

    private static PrefixType[] ANY = new PrefixType[] {
            PrefixType.DIRECTIVE,
            PrefixType.INSTRUCTION,
            PrefixType.LABEL,
            PrefixType.MACRO_CALL
    };
    
    private static void assertPrefix(Prefix prefix, String text,
            PrefixType... types) {
        assertEquals(text, prefix.prefix(), "prefix");
        int mask = 0;
        for (var type : types) {
            mask |= type.getMask();
            assertTrue(prefix.hasType(type), "%s not in %s".formatted(type,
                    PrefixType.stringForMask(prefix.mask())));
        }
        int actualMask = prefix.mask();
        var missing = PrefixType.stringForMask(actualMask & ~mask);
        assertEquals("[]", missing, "missing types");
    }

    private static Prefix extract(String text, int offset) {
        var extractor = new PrefixExtractor();
        return extractor.extract(text, offset);
    }

    @Test
    void emptyLine() {
        var prefix = extract("", 0);
        assertPrefix(prefix, "", ANY);
    }

    @Test
    void label() {
        var prefix = extract("label1 .macro ; comment", 0);
        // with look ahead we should expect only label
        assertPrefix(prefix, "", PrefixType.INSTRUCTION, PrefixType.LABEL);
    }

    @Test
    void directive1() {
        // --------------------------v
        var prefix = extract("label1 .macro ; comment", 7);
        assertPrefix(prefix, "", PrefixType.DIRECTIVE);
        // TODO ???
    }

    @Test
    void directive2() {
        // ---------------------------v
        var prefix = extract("label1 .macro ; comment", 8);
        assertPrefix(prefix, "", PrefixType.DIRECTIVE);
        assertEquals(8, prefix.offset());
        assertEquals(5, prefix.length());
    }

    @Test
    void directive3() {
        // ----------------------------v
        var prefix = extract("label1 .macro ; comment", 9);
        assertPrefix(prefix, "m", PrefixType.DIRECTIVE);
        assertEquals(8, prefix.offset());
        assertEquals(5, prefix.length());
    }

    @Test
    void directive4() {
        // ---------------------------v
        var prefix = extract("label1 . ; comment", 8);
        assertPrefix(prefix, "", PrefixType.DIRECTIVE);
    }

    @Test
    void directive5() {
        // --------------------------v
        var prefix = extract("    .bl", 7);
        assertPrefix(prefix, "bl", PrefixType.DIRECTIVE);
    }

    @Test
    void directive6() {
        // --------------------------v
        var prefix = extract("    .block", 7);
        assertPrefix(prefix, "bl", PrefixType.DIRECTIVE);
    }

    @Test
    void directive7() {
        // ------------------------v
        var prefix = extract("    .block", 5);
        assertPrefix(prefix, "", PrefixType.DIRECTIVE);
    }

    @Test
    void instruction1() {
        // ---------------------------v
        var prefix = extract("label1 a ; comment", 8);
        assertPrefix(prefix, "a", PrefixType.INSTRUCTION);
        assertEquals(7, prefix.offset());
        assertEquals(1, prefix.length());
    }

    @Test
    void instruction2() {
        // ---------------------------v
        var prefix = extract("label1 lda ; comment", 8);
        assertPrefix(prefix, "l", PrefixType.INSTRUCTION);
        assertEquals(7, prefix.offset());
        assertEquals(3, prefix.length());
    }

    @Test
    void instructionOrLabel1() {
        // ---------------------v
        var prefix = extract(" a", 2);
        assertPrefix(prefix, "a", PrefixType.INSTRUCTION, PrefixType.LABEL);
    }

    @Test
    void parameter1() {
        // ---------------------v
        var prefix = extract("*=", 2);
        assertPrefix(prefix, "", PrefixType.LABEL);
    }

    @Test
    void parameter2() {
        // -------------------------v
        var prefix = extract("  lda ", 6);
        assertPrefix(prefix, "", PrefixType.LABEL);
    }

    @Test
    void unknown() {
        // ---------------------- v
        var prefix = extract("    ", 4);
        assertPrefix(prefix, "", ANY);
    }

    @Test
    void macroCall1() {
        // -----------------------v
        var prefix = extract("    #", 5);
        assertPrefix(prefix, "", PrefixType.MACRO_CALL);
        assertEquals(5, prefix.offset());
        assertEquals(0, prefix.length());
    }

    @Test
    void macroCall2() {
        // -------------------------v
        var prefix = extract("    #c", 6);
        assertPrefix(prefix, "c", PrefixType.MACRO_CALL);
        assertEquals(5, prefix.offset());
        assertEquals(1, prefix.length());
    }

    @Test
    void macroCall3() {
        // -------------------------v
        var prefix = extract("    #call", 7);
        assertPrefix(prefix, "ca", PrefixType.MACRO_CALL);
        assertEquals(5, prefix.offset());
        assertEquals(4, prefix.length());
    }

    @Test
    void macroCall4() {
        // -------------------------v
        var prefix = extract("label #", 7);
        assertPrefix(prefix, "", PrefixType.MACRO_CALL);

    }

    @Test
    void macroCall5() {
        // --------------------------v
        var prefix = extract("label #c", 8);
        assertPrefix(prefix, "c", PrefixType.MACRO_CALL);

    }

    @Test
    void parameterAfterMacroCall1() {
        // -------------------------------v
        var prefix = extract("label #call ", 12);
        assertPrefix(prefix, "", PrefixType.LABEL);

    }

    @Test
    void labelAfterMacroCall2() {
        // ---------------------------------v
        var prefix = extract("label #call #p", 14);
        assertPrefix(prefix, "p", PrefixType.LABEL);
    }

    @Test
    void labelAfterMacroCall3() {
        // --------------------------------v
        var prefix = extract("label #call A,B", 13);
        assertPrefix(prefix, "A", PrefixType.LABEL);
    }

    @Test
    void labelAfterMacroCall4() {
        // ---------------------------------v
        var prefix = extract("label #call A,B", 14);
        assertPrefix(prefix, "", PrefixType.LABEL);
    }
    
    @Test
    void labelAfterHash1() {
        // ----------------------------v
        var prefix = extract("    lda #", 9);
        assertPrefix(prefix, "", PrefixType.LABEL);
    }

    @Test
    void labelAfterHash2() {
        // ----------------------------v
        var prefix = extract("    lda #l", 9);
        assertPrefix(prefix, "", PrefixType.LABEL);
    }

    @Test
    void labelAfterHash3() {
        // -----------------------------v
        var prefix = extract("    lda #label", 10);
        assertPrefix(prefix, "l", PrefixType.LABEL);
    }

    @Test
    void labelAfterInstruction1() {
        // ---------------------------v
        var prefix = extract("    jmp ", 8);
        assertPrefix(prefix, "", PrefixType.LABEL);
    }

    @Test
    void labelAfterInstruction2() {
        // ----------------------------v
        var prefix = extract("    jmp t", 9);
        assertPrefix(prefix, "t", PrefixType.LABEL);
        assertEquals(8, prefix.offset());
        assertEquals(1, prefix.length());
    }

    @Test
    void labelAfterInstruction3() {
        // ----------------------------v
        var prefix = extract("    jmp test", 9);
        assertPrefix(prefix, "t", PrefixType.LABEL);
        assertEquals(8, prefix.offset());
        assertEquals(4, prefix.length());
    }

    @Test
    void labelInArguments() {
        // ----------------------------v
        var prefix = extract("    #m 1,\n", 9);
        assertPrefix(prefix, "", PrefixType.LABEL);
    }
    
    @Test
    void petscii1a() {
        // ----------------------------v
        var prefix = extract(" .text \"{\n", 8);
        assertPrefix(prefix, "\"{", PrefixType.STRING);
    }
    
    @Test
    void petscii1b() {
        // -----------------------------v
        var prefix = extract(" .text \"{\n", 9);
        assertPrefix(prefix, "", PrefixType.PETSCII);
    }
    
    @Test
    void petscii2() {
        // -----------------------------v
        var prefix = extract(" .text \"{}\"\n", 9);
        assertPrefix(prefix, "", PrefixType.PETSCII);
    }
    
    @Test
    void petscii3() {
        // ------------------------------v
        var prefix = extract(" .text \"{r\n", 10);
        assertPrefix(prefix, "r", PrefixType.PETSCII);
    }
    
    @Test
    void petscii4() {
        // -------------------------------v
        var prefix = extract(" .text \"{return}\n", 11);
        assertPrefix(prefix, "re", PrefixType.PETSCII);
    }

    @Test
    void petscii5() {
        // -------------------------------v
        var prefix = extract(" .text \"{\"\n", 9);
        assertPrefix(prefix, "", PrefixType.PETSCII);
        assertEquals(0, prefix.length());
    }
    
    @Test
    void includeFile1() {
        // -------------------------------v
        var prefix = extract(" .include \"file\n", 11);
        assertPrefix(prefix, "", PrefixType.INCLUDE);
        assertEquals(11, prefix.offset());
        assertEquals(4, prefix.length());
    }

    @Test
    void includeFile2() {
        // --------------------------------v
        var prefix = extract(" .include \"file\"\n", 12);
        assertPrefix(prefix, "f", PrefixType.INCLUDE);
        assertEquals(11, prefix.offset());
        assertEquals(4, prefix.length());
    }

    @Test
    void includeFile3() {
        // ----------------------------------v
        var prefix = extract(" .include \"file\"\n", 14);
        assertPrefix(prefix, "fil", PrefixType.INCLUDE);
        assertEquals(11, prefix.offset());
        assertEquals(4, prefix.length());
    }
    
    @Test
    void includeFile4() {
        // -----------------------------v
        var prefix = extract(" .include \"file\n", 10);
        assertPrefix(prefix, "", PrefixType.INCLUDE);
        assertEquals(11, prefix.offset());
        assertEquals(4, prefix.length());
    }

}
