package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewer;

import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.scanner.LogicalColumn;
import at.laplace.tmpxplugin.scanner.Parser;
import at.laplace.tmpxplugin.scanner.TokenType;

public class PrefixExtractor extends Parser {

    public Prefix getPrefix(ITextViewer viewer, int offset) {
        try {
            IDocument document = viewer.getDocument();
            var region = document.getLineInformationOfOffset(offset);
            var line = document.get(region.getOffset(), region.getLength());
            offset = offset - region.getOffset();
            var prefix = extract(line, offset);
            var lineOffset = region.getOffset();
            return new Prefix(prefix.word(), lineOffset + prefix.offset(), prefix.length(), prefix.prefix(), prefix.mask());
        } catch (BadLocationException e) {
            return new Prefix(offset, "", PrefixType.UNKNOWN);
        }
    }
    
    public Prefix extract(String line, int offset) {
        init(line, SKIP_WHITESPACE_TOKEN);
        
        boolean includeDirective = false;
        
        // Keep comment for debugging
        // System.out.format("line '%s', offset %d%n", line, offset);
        for (; t.type != TokenType.EOS; next(true)) {
            
            if (la.column == offset && !isSeparator(la.type)) {
                includeDirective = t.type == TokenType.DIRECTIVE && Directives.INLCUDE.equals(t.text);
                continue;
            }
            
            if (t.column <= offset && offset <= t.column + t.text.length()) {
                // Keep comment for debugging
                // System.out.format("token '%s', type %s, column %s%n", t.text, t.type, t.logicalColumn);
                if (t.type == TokenType.DIRECTIVE) {
                    var directive =  t.text;
                    var index = offset - t.column;
                    var prefix = extractPrefix(directive, 1, index);
                    return new Prefix(t.column + 1, directive.length() - 1, prefix, PrefixType.DIRECTIVE);
                }
                if (t.type == TokenType.INSTRUCTION) {
                    var instr = t.text;
                    var index = offset - t.column;
                    var prefix = extractPrefix(instr, 0, index);
                    return new Prefix(t.column, instr.length(), prefix, PrefixType.INSTRUCTION);
                }
                if (t.type == TokenType.MACRO_CALL) {
                    var name = t.text;
                    var index = offset - t.column;
                    var prefix = extractPrefix(name,  1, index);
                    return new Prefix(t.column + 1, name.length() - 1, prefix, PrefixType.MACRO_CALL);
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
                    var label = t.text;
                    var index = offset - t.column;
                    var prefix = extractPrefix(label, 0, index);
                    return new Prefix(t.column, label.length(), prefix, types);
                }
                if (t.type == TokenType.STRING) {
                    if (includeDirective) {
                        var file = extractFile(t.text);
                        var index = offset - t.column - 1;
                        var prefix = extractPrefix(file, 0, index);
                        return new Prefix(file, t.column + 1, file.length(), prefix, PrefixType.INCLUDE);
                    }
                    var petscii = findPetscii(t.text, offset - t.column);
                    if (petscii != null) {
                        return new Prefix(t.column + petscii.offset, petscii.length, petscii.value, PrefixType.PETSCII);
                    }
                    return new Prefix(t.column, t.text, PrefixType.STRING);
                }
                break;
            }
            
            includeDirective = t.type == TokenType.DIRECTIVE && Directives.INLCUDE.equals(t.text);
        }
        if (t.logicalColumn == LogicalColumn.PARAMETERS) {
            return new Prefix(offset, "", PrefixType.LABEL);
        }
        return new Prefix(offset, "", PrefixType.UNKNOWN);
    }
    
    private static String extractPrefix(String text, int start, int end) {
        if (end >= start) {
            return text.substring(start, Math.min(end, text.length()));
        }
        return "";
    }
    
    private String extractFile(String text) {
        // string between quotation marks
        // the end quotation mark is optional
        int start = 1;
        var length = text.length();
        int end = length > 1 && text.charAt(text.length() - 1) == '"' ? length - 1 : length;
        return text.substring(start, end);
    }
    
    private record Petscii(int offset, int length, String value) {
        
    }
    
    // Cases: 
    // - "{" not terminated by }, or {,
    // - "{}" empty
    // - "{name}" not empty
    public static Petscii findPetscii(String text, int offset) {
        int start = findPetsciiStart(text, offset);
        if (start == -1) {
            return null;
        }
        int end = findPetsciiEnd(text, start);
        return new Petscii(start, end-start, text.substring(start, offset));
    }
    
    private static int findPetsciiStart(String text, int offset) {
        int endCount = 0;
        offset --;
        while (offset >= 0) {
            int c = text.charAt(offset);
            if (c == '}' && endCount == 1) {
                return -1;
            } else if (c == '}') {
                endCount ++;
            }
            if (c == '{') {
                return offset + 1;
            }
            offset --;
        }
        return -1;
    }
    
    private static int findPetsciiEnd(String text, int offset) {
        while (offset < text.length()) {
            int c = text.charAt(offset);
            if (c == '}' || c == '{' || c == '"') {
                return offset;
            }
            offset ++;
        }
        return offset;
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
        UNKNOWN(15),
        // {petscii} inside string
        PETSCII(16),
        // String after .include
        INCLUDE(32),
        STRING(64);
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

    public record Prefix(String word, int offset, int length, String prefix, int mask) {
        
        public Prefix(String word, int offset, int length, String prefix, PrefixType... types) {
            this(word, offset, length, prefix, union(types));
        }

        public Prefix(int offset, String prefix, PrefixType... types) {
            this(null, offset, prefix.length(), prefix, union(types));
        }
        
        public Prefix(int offset, int length, String prefix, PrefixType... types) {
            this(null, offset, length, prefix, union(types));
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
