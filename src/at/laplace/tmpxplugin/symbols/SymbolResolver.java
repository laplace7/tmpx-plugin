package at.laplace.tmpxplugin.symbols;

import java.util.List;

import org.eclipse.core.resources.IFile;

public class SymbolResolver implements SymbolTableListener {

    private final String name;
    private SymbolLocation foundSymbol;

    public SymbolResolver(String name) {
        this.name = name;
    }

    public SymbolLocation getFoundSymbol() {
        return foundSymbol;
    }

    @Override
    public boolean entry(IFile file, SymbolKind kind,
            List<SymbolLocation> locations) {
        for (var location : locations) {
            if (name.equals(location.name())) {
                foundSymbol = location;
                return false;
            }
        }
        return true;
    }

}