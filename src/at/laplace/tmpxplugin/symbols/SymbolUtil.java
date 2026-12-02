package at.laplace.tmpxplugin.symbols;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.Region;

import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.ui.editor.WordAndRegion;

public class SymbolUtil {

    public static WordAndRegion findWord(IDocument document, int offset) {
        try {
            if (!TmpScanner.isWordPart(document.getChar(offset))) {
                return null;
            }

            var lineInfo = document.getLineInformationOfOffset(offset);
            if (lineInfo == null) {
                return null;
            }
            var text = document.get(lineInfo.getOffset(), lineInfo.getLength());
            int index = offset - lineInfo.getOffset();
            if (index < 0 || index >= lineInfo.getLength()) {
                return null;
            }
            int start = findWordStart(text, index);
            if (start == -1) {
                return null;
            }
            int end = findWordEnd(text, index);

            // TODO remove
            System.out.format("Index=%d, Line='%s', start=%d, end=%d%n", index,
                    text, start, end);
            var word = text.substring(start, end + 1);
            // TODO remove
            System.out.println("Word = '" + word + "'");
            return new WordAndRegion(word,
                    new Region(lineInfo.getOffset() + start, word.length()));
        } catch (BadLocationException e) {
            return null;
        }
    }

    private static int findWordStart(String text, int index) {
        while (index > 0 && TmpScanner.isWordPart(text.charAt(index - 1))) {
            index--;
        }
        if (TmpScanner.isWordStart(text.charAt(index))) {
            return index;
        }
        return -1;
    }

    private static int findWordEnd(String text, int index) {
        int length = text.length();
        while (index + 1 < length
                && TmpScanner.isWordPart(text.charAt(index + 1))) {
            index++;
        }
        return index;
    }

}
