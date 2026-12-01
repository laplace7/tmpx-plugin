package at.laplace.tmpxplugin.symbols;

import java.util.List;

import org.eclipse.core.resources.IFile;

@FunctionalInterface
public interface SymbolTableListener {
    public boolean entry(IFile file, SymbolKind kind,
            List<SymbolLocation> locations);
}