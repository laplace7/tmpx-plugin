package at.laplace.tmpxplugin.symbols;

import java.util.List;

import org.eclipse.core.runtime.IPath;

@FunctionalInterface
public interface SymbolTableListener {
    public boolean entry(IPath filePath, SymbolKind kind,
            List<SymbolLocation> locations);
}