package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.debug.core.model.IDebugElement;
import org.eclipse.debug.ui.DebugUITools;
import org.eclipse.jface.text.AbstractReusableInformationControlCreator;
import org.eclipse.jface.text.DefaultInformationControl;
import org.eclipse.jface.text.IInformationControl;
import org.eclipse.jface.text.IInformationControlCreator;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextHover;
import org.eclipse.jface.text.ITextHoverExtension;
import org.eclipse.jface.text.ITextHoverExtension2;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.swt.widgets.Shell;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.symbols.DebugSymbols;
import at.laplace.tmpxplugin.symbols.ProjectSourceFilter;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolTree.ScopeTreeObject;
import at.laplace.tmpxplugin.symbols.SymbolUtil;
import at.laplace.tmpxplugin.symbols.TreeObject;
import at.laplace.tmpxplugin.symbols.TreeObjectType;
import at.laplace.tmpxplugin.ui.debug.ViceDebugTarget;

public class ASMSymbolTextHover
        implements ITextHover, ITextHoverExtension, ITextHoverExtension2 {

    private final ASMEditor editor;

    public ASMSymbolTextHover(ASMEditor editor) {
        this.editor = editor;
    }

    @Override
    public IRegion getHoverRegion(ITextViewer textViewer, int offset) {
        var wordAndRegion = SymbolUtil.findWord(textViewer.getDocument(),
                offset);
        return wordAndRegion != null ? wordAndRegion.region() : null;
    }

    @Override
    public IInformationControlCreator getHoverControlCreator() {
        return new AbstractReusableInformationControlCreator() {
            @Override
            protected IInformationControl doCreateInformationControl(
                    Shell parent) {
                return new DefaultInformationControl(parent, true);
            }
        };
    }

    @Override
    public Object getHoverInfo2(ITextViewer textViewer, IRegion hoverRegion) {
        return getHoverInfo(textViewer, hoverRegion);
    }

    @Override
    public String getHoverInfo(ITextViewer textViewer, IRegion hoverRegion) {
        if (hoverRegion == null) {
            return null;
        }

        var wordAndRegion = SymbolUtil.findWord(textViewer.getDocument(),
                hoverRegion.getOffset());
        if (wordAndRegion == null) {
            return null;
        }

        var project = ASMUtils.getProjectFromDocument(textViewer.getDocument());
        var word = wordAndRegion.word();
        int offset = wordAndRegion.region().getOffset();
        var symbol = editor.getSymbolTree().findSymbol(word, offset);
        if (symbol != null) {
            var qualifiedName = qualifiedName(symbol);
            var debugInfo = getDebugInfo(project, qualifiedName);
            return "<i>%s</i><b>%s</b>%s<br><br><i>File:</i> This file.".formatted(
                    getName(symbol.getType()), qualifiedName, debugInfo);
        } else if ("x".equals(word) || "y".equals(word) || "a".equals(word)) {
            return getRegisterInfo(word);
        }

        if (project == null) {
            return null;
        }

        // external symbols
        SymbolLocation target = SymbolTable.getInstance().find(project,
                ProjectSourceFilter.of(project), wordAndRegion.word());
        if (target == null) {
            return null;
        }

        var debugInfo = getDebugInfo(project, word);
        if (target.data() == null) {
            return String.format("<i>%s</i><b>%s</b>%s<br><br><i>File:</i> %s", getName(target.kind()),
                    target.name(), debugInfo, target.file());
        }

        return String.format("<i>%s</i><b>%s</b> = %s<br><br><i>File:</i> %s", getName(target.kind()),
                target.name(), target.data(), target.file());
    }

    private static ViceDebugTarget getActiveDebugTarget() {
        IAdaptable ctx = DebugUITools.getDebugContext();
        IDebugElement element = (ctx != null)
                ? ctx.getAdapter(IDebugElement.class)
                : null;
        return (element != null
                && element.getDebugTarget() instanceof ViceDebugTarget v) ? v
                        : null;
    }

    private String qualifiedName(TreeObject symbol) {
        var name = symbol.getName();
        var parent = symbol.getParent();
        while (parent instanceof ScopeTreeObject scope) {
            name = scope.getName() + "." + name;
            parent = parent.getParent();
        }
        return name;
    }

    private static String getDebugInfo(IProject project, String name) {
        var symbol = DebugSymbols.findSymbol(project, name);
        if (symbol == null || symbol.kind() != SymbolKind.LABEL) {
            return "";
        }
        // Note: Constant values are part of the regular symbol table/tree
        var address = symbol.value();
        String memoryInfo = getMemoryInfo(name, address);
        return "<br><i>Address:</i> $%04x (%d)%s".formatted(address, address,
                memoryInfo);
    }

    private static String getMemoryInfo(String name, int address) {
        var debugTarget = getActiveDebugTarget();
        if (debugTarget == null || !debugTarget.isSuspended()) {
            return "";
        }
        try {
            var bytes = debugTarget.getClient().getMemory(address, address + 1)
                    .get();
            if (bytes != null && bytes.length == 2) {
                int byteValue = bytes[0] & 0xff;
                int wordValue = (bytes[0] & 0xff) | (bytes[1] & 0xff) << 8;
                return "<br><i>byte:</i> $%02x (%d)<br><i>word:</i> $%04x (%d)"
                        .formatted(byteValue, byteValue, wordValue, wordValue);
            }
        } catch (Exception e) {
            // ignored
        }
        return "";
    }

    private static String getRegisterInfo(String name) {
        boolean accu = "a".equals(name);
        boolean xReg = "x".equals(name);
        boolean yReg = "y".equals(name);
        if (!(accu || xReg || yReg)) {
            return null;
        }
        var debugTarget = getActiveDebugTarget();
        if (debugTarget == null || !debugTarget.isSuspended()) {
            return null;
        }
        var regs = debugTarget.getCachedRegisters();
        if (regs == null) {
            return null;
        }
        int value = accu ? regs.a() : xReg ? regs.x() : regs.y();
        return "<b>%s</b> = $%02X (%d)".formatted(name, value, value);
    }

    private static String getName(TreeObjectType type) {
        return switch (type) {
        case BLOCK -> "Block: ";
        case CONST -> "Define: ";
        case LABEL -> "Label: ";
        case MACRO -> "Macro: ";
        default -> "";
        };
    }

    private static String getName(SymbolKind kind) {
        return switch (kind) {
        case BLOCK -> "Block: ";
        case CONST -> "Define: ";
        case LABEL -> "Label: ";
        case MACRO -> "Macro: ";
        default -> "";
        };
    }

}