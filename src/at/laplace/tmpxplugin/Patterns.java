package at.laplace.tmpxplugin;

import java.util.regex.Pattern;

public class Patterns {

    public final static Pattern EXTENSION_PATTERN_ALL = Pattern.compile("(asm|inc|sym|s)",Pattern.CASE_INSENSITIVE);
    public final static Pattern EXTENSION_PATTERN_MAINFILES = Pattern.compile("(asm|s)",Pattern.CASE_INSENSITIVE);
    public final static Pattern EXTENSION_PATTERN_PROGRAM = Pattern.compile("prg",Pattern.CASE_INSENSITIVE);

    public final static Pattern LABEL_PATTERN = Pattern.compile("^(\\w+).*(\\r|\\n)*$", Pattern.CASE_INSENSITIVE);   
    public final static Pattern MACRO_PATTERN = Pattern.compile("^(\\w+)\\s*\\.(macro|segment).*$", Pattern.CASE_INSENSITIVE);
    public static final Pattern BLOCK_PATTERN = Pattern.compile("^(\\w+).*(\\n|\\r)*$", Pattern.CASE_INSENSITIVE);

    public static final Pattern CONSTVAR_PATTERN = Pattern.compile("^(\\w+)\\s+(\\=|\\.var)\\s+([^;\\n\\r]*)(;.*)?(\\r|\\n)*$",Pattern.CASE_INSENSITIVE);
    public static final Pattern EQUALS_PATTERN = Pattern.compile("\\s*=.*");
    
    // main.asm(10) : error 32: undefined label; 'label1'
    // include/test.asm(3) : error 5: missing operand at col 9
    // groups: file, line number, error number, message
    public static final Pattern ERROR_PATTERN = Pattern.compile("^([^(]+)\\((\\d+)\\) : error (\\d+): (.+)$");
    // group: column number
    public static final Pattern AT_COL_PATTERN = Pattern.compile(".*at col (\\d+).*");

}
