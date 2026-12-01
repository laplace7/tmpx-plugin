package at.laplace.tmpxplugin.symbols;

import org.eclipse.core.runtime.QualifiedName;

import at.laplace.tmpxplugin.Constants;

public enum SymbolKind {
    BLOCK(Constants.BLOCKS_SESSION_KEY), 
    CONST(Constants.CONST_SESSION_KEY), 
    LABEL(Constants.LABELS_SESSION_KEY), 
    MACRO(Constants.MACROS_SESSION_KEY);

    private final QualifiedName sessionKey;

    SymbolKind(QualifiedName sessionKey) {
        this.sessionKey = sessionKey;
    }

    public QualifiedName getSessionKey() {
        return sessionKey;
    }
}