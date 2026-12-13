package at.laplace.tmpxplugin.symbols;

import java.util.List;

import org.eclipse.core.runtime.IPath;

public record FileSymbolTable(
        IPath filePath,
        long modificationStamp,
        List<SymbolLocation> symbols) {
}
