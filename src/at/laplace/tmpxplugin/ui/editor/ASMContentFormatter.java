package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.core.runtime.Status;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.formatter.IContentFormatter;
import org.eclipse.jface.text.formatter.IFormattingStrategy;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.scanner.StringScanner;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenRingBufferFactory;
import at.laplace.tmpxplugin.scanner.TokenType;

public class ASMContentFormatter implements IContentFormatter {

    @Override
    public void format(IDocument document, IRegion region) {
        if (document == null || region == null) {
            return;
        }
        try {
            IRegion lineSpan = expandToFullLines(document, region);
            int offset = lineSpan.getOffset();
            int length = lineSpan.getLength();
            String source = document.get(offset, length);

            String formatted = formatAsm(source);
            if (!source.equals(formatted)) {
                document.replace(offset, length, formatted);
            }
        } catch (BadLocationException e) {
            Activator.getDefault().getLog()
                    .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                            Status.OK, "ASM Content Formatter", e));
        }
    }

    private IRegion expandToFullLines(IDocument document, IRegion region)
            throws BadLocationException {
        int docLength = document.getLength();
        int startOffset = Math.max(0, Math.min(region.getOffset(), docLength));
        int endOffset = Math.max(startOffset,
                Math.min(region.getOffset() + region.getLength(), docLength));

        int effectiveEnd = (region.getLength() > 0 && endOffset > startOffset)
                ? endOffset - 1
                : endOffset;

        int startLine = document.getLineOfOffset(startOffset);
        int endLine = document.getLineOfOffset(effectiveEnd);

        IRegion firstLineInfo = document.getLineInformation(startLine);
        IRegion lastLineInfo = document.getLineInformation(endLine);

        int expandedStart = firstLineInfo.getOffset();
        int expandedEnd = lastLineInfo.getOffset() + lastLineInfo.getLength();

        return new Region(expandedStart, expandedEnd - expandedStart);
    }

    private String formatAsm(String source) {
        String[] lines = source.split("\\R", -1);
        StringBuilder out = new StringBuilder(source.length());
        var formatter = new LineFormatter(out);
        for (int i = 0; i < lines.length; i++) {
            formatter.format(lines[i]);
            if (i < lines.length - 1) {
                out.append(System.lineSeparator());
            }
        }
        return out.toString();
    }

    @Override
    public IFormattingStrategy getFormattingStrategy(String contentType) {
        return null;
    }

    private static class LineFormatter {

        final StringScanner scanner;
        final TokenRingBufferFactory tokenRingBuffer;
        final TmpScanner<Token> tokenizer;
        final StringBuilder builder;

        private int instructionColumn = 8;
        private int varDirectiveColumn = 8;
        private int equalsColumn = 8;
        private int originColumn = 8;
        
        private int branchDirectiveColumn = 0;
        
        private int lineCommentColumn = 0;
        private int suffixCommentColumn = 32;
        
        private String separatorAfterComma = " ";
        private String separatorAfterEquals = " ";
        
        // current token
        private Token t;
        // look ahead token
        private Token la;
        int column;
        String separator;

        public LineFormatter(StringBuilder builder) {
            setPreferences();
            scanner = new StringScanner();
            tokenRingBuffer = new TokenRingBufferFactory(2);
            tokenizer = new TmpScanner<Token>(tokenRingBuffer);
            this.builder = builder;
        }
        
        private void setPreferences() {
            IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        
            instructionColumn = store.getInt(Constants.PREFERENCES_FORMATTER_INSTR_COL);
            varDirectiveColumn = store.getInt(Constants.PREFERENCES_FORMATTER_VAR_COL);
            equalsColumn = store.getInt(Constants.PREFERENCES_FORMATTER_EQUALS_COL);
            originColumn = store.getInt(Constants.PREFERENCES_FORMATTER_ORIGIN_COL);

            branchDirectiveColumn = store.getInt(Constants.PREFERENCES_FORMATTER_BRANCH_DIRECTIVE_COL);

            lineCommentColumn = store.getInt(Constants.PREFERENCES_FORMATTER_LINE_COMMENT_COL);
            suffixCommentColumn = store.getInt(Constants.PREFERENCES_FORMATTER_SUFFIX_COMMENT_COL);

            separatorAfterComma = store.getBoolean(Constants.PREFERENCES_FORMATTER_COMMA_SEP) ? " " : "";
            separatorAfterEquals = store.getBoolean(Constants.PREFERENCES_FORMATTER_EQUALS_SEP) ? " " : "";

        }

        private void init(String line) {
            scanner.setLine(line);
            la = evaluate();
            next(); // read look ahead token
            
            column = 1;
            separator = "";
        }

        private Token evaluate() {
            var token = tokenizer.evaluate(scanner);
            if (token.type != TokenType.WHITESPACE) {
                return token;
            }
            tokenRingBuffer.drop();
            return tokenizer.evaluate(scanner);
        }

        private void next() {
            t = la;
            if (t.type != TokenType.EOS) {
                la = evaluate();
            } else {
                la = null;
            }
        }

        private void append(String text, String nextSeparator) {
            builder.append(separator);
            column += separator.length();

            builder.append(text);
            column += text.length();

            separator = nextSeparator;
        }

        private void moveToColumn(int targetColumn) {
            // flush separator
            append("", "");

            while (column < targetColumn) {
                append(" ", "");
            }
        }
        
        private boolean commentNeedsSeparator() {
            int length = builder.length();
            if (length == 0) {
                // comment is allowed to start at line beginning
                return false;
            }
            var c = builder.charAt(length - 1);
            if (c == '\n') {
                // we are at the beginning of a new line
                return false;
            }
            return c != ' ';
        }

        public void format(String line) {
            init(line);

            if (t.type == TokenType.EOS) {
                return;
            }
            
            // optional label starts at begin of line
            if (t.type == TokenType.LABEL) {
                append(t.text, " ");
                next();
            } else if (t.type == TokenType.COMMENT && lineCommentColumn != -1) {
                moveToColumn(lineCommentColumn);
                append(t.text, "");
                next();
            }

            // 2nd column
            if (t.type == TokenType.INSTRUCTION || t.type == TokenType.DIRECTIVE
                    || t.type == TokenType.MACRO_CALL) {
                int column = instructionColumn;
                if (t.type == TokenType.DIRECTIVE && "branch".equals(ASMInstructionSet.getKind().get(t.text))) {
                    column = branchDirectiveColumn;
                } else if (t.type == TokenType.DIRECTIVE && Directives.VAR.equals(t.text)) {
                    column = varDirectiveColumn;
                }
                moveToColumn(column);
                append(t.text, " ");
                next();
            } else if (t.type == TokenType.OPERATOR && "=".equals(t.text)) {
                moveToColumn(equalsColumn);
                append(t.text, separatorAfterEquals);
                next();                
            } else if (t.text.equals("*") && la.text.equals("=")) {
                moveToColumn(originColumn);
                append(t.text, "");
                next();
            }

            while (t.type != TokenType.EOS) {
                if (t.type == TokenType.COMMENT) {
                    if (commentNeedsSeparator()) {
                        separator = " ";
                    }
                    moveToColumn(suffixCommentColumn);
                    append(t.text.stripTrailing(), "");
                } else if (t.type == TokenType.OPERATOR && ",".equals(t.text)) {
                    append(t.text, separatorAfterComma);
                } else if (t.type == TokenType.OPERATOR && "=".equals(t.text)) {
                    append(t.text, separatorAfterEquals);
                } else {
                    append(t.text, "");                    
                }
                next();
            }
        }
    }
}
