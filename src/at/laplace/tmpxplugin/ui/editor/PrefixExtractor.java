package at.laplace.tmpxplugin.ui.editor;

import at.laplace.tmpxplugin.scanner.LogicalColumn;
import at.laplace.tmpxplugin.scanner.Parser;
import at.laplace.tmpxplugin.scanner.TokenType;

public class PrefixExtractor extends Parser {

    public Prefix extract(String line, int offset) {
        init(line, SKIP_WHITESPACE_TOKEN);
        
        // Keep comment for debugging
        // System.out.format("line '%s', offset %d%n", line, offset);
        for (; t.type != TokenType.EOS; next(true)) {
            if (la.column == offset && !isSeparator(la.type)) {
                continue;
            }
            
            if (t.column <= offset && offset <= t.column + t.text.length()) {
                // Keep comment for debugging
                // System.out.format("token '%s', type %s, column %s%n", t.text, t.type, t.logicalColumn);
                if (t.type == TokenType.DIRECTIVE) {
                    return new Prefix(t.column + 1, t.text.substring(1), PrefixType.DIRECTIVE);
                }
                if (t.type == TokenType.INSTRUCTION) {
                    return new Prefix(t.column, t.text, PrefixType.INSTRUCTION);
                }
                if (t.type == TokenType.MACRO_CALL) {
                    return new Prefix(t.column + 1, t.text.substring(1), PrefixType.MACRO_CALL);
                }
                if (t.type == TokenType.LABEL) {
                    PrefixType[] types;
                    if (t.logicalColumn == LogicalColumn.LABEL) {
                        types = of(PrefixType.INSTRUCTION, PrefixType.LABEL); 
                    } else if (t.logicalColumn == LogicalColumn.COMMAND) {
                        types = of(PrefixType.INSTRUCTION);
                    } else {
                        types = of(PrefixType.LABEL);
                    }
                    return new Prefix(t.column, t.text, types);
                }
                break;
            }
        }
        if (t.logicalColumn == LogicalColumn.PARAMETERS) {
            return new Prefix(offset, "", PrefixType.LABEL);
        }
        return new Prefix(offset, "", PrefixType.UNKNOWN);
    }
    
    private static boolean isSeparator(TokenType type) {
        return switch(type) {
        case COMMENT, OPERATOR, EOS -> true;
        default -> false;
        };
    }

    private static PrefixType[] of(PrefixType...types) {
        return types;
    }

    public enum PrefixType {
        DIRECTIVE(1),
        INSTRUCTION(2),
        LABEL(4), 
        MACRO_CALL(8),
        UNKNOWN(15);
        private final int mask;
        
        PrefixType(int mask) {
            this.mask = mask;
        }
        
        public int getMask() {
            return mask;
        }
        
        public static String stringForMask(int mask) {
            var builder = new StringBuilder();
            builder.append("[");
            for (var type : values()) {
                if ((mask & type.getMask()) == type.getMask()) {
                    builder.append(" ");
                    builder.append(type);
                }
            }
            builder.append("]");
            return builder.toString();
        }
    }

    public record Prefix(int offset, String prefix, int mask) {
        
        public Prefix(int offset, String prefix, PrefixType... types) {
            this(offset, prefix, union(types));
        }
        
        public int getLength() {
            return prefix.length();
        }
        
        public boolean hasType(PrefixType type) {
            return (mask & type.getMask()) != 0;
        }
        
        static int union(PrefixType... types) {
            int mask = 0;
            for (var type : types) {
                mask |= type.getMask();
            }
            return mask;
        }
        
    }

}
