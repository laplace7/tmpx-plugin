package at.laplace.tmpxplugin.symbols;

import org.eclipse.core.resources.IFile;

// line, and column are zero-based
public record SymbolLocation(String name, IFile file, int line, int column) {
    @Override
    public final String toString() {
        return "%s (%d, %d): %s".formatted(file, line, column, name);
    }
}
