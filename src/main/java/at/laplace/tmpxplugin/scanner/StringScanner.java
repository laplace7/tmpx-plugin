package at.laplace.tmpxplugin.scanner;

import org.eclipse.jface.text.rules.ICharacterScanner;

public class StringScanner implements ICharacterScanner {
    String line;
    int length;
    int column;
    
    public StringScanner() {
    }
    
    public void setLine(String line) {
        column = 0;
        this.line = line;
        length = line.length();
    }

    @Override
    public char[][] getLegalLineDelimiters() {
        return null;
    }

    @Override
    public int getColumn() {
        return column;
    }

    @Override
    public int read() {
        if (column < length) {
            int c = line.codePointAt(column);
            column ++;
            return c;
        }
        column ++;
        return -1;
    }

    @Override
    public void unread() {
        // TmpScanner does max one unread() after a read()!
        column--;            
    }
}