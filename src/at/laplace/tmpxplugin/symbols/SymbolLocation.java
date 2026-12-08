package at.laplace.tmpxplugin.symbols;

import org.eclipse.core.resources.IFile;

// line, and column are zero-based
public record SymbolLocation(String name, SymbolKind kind, IFile file, int line, int column, String data) {
    @Override
    public final String toString() {
        return "%s (%d, %d): %s, data '%s'".formatted(file, line, column, name, data);
    }
    
    public SymbolLocation setKind(SymbolKind kind) {
        return new SymbolLocation(name, kind, file, line, column, data);
    }
}
