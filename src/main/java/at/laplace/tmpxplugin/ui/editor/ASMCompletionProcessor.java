/*
 Kick Assembler plugin - An Eclipse plugin for convenient Kick Assembling
 Copyright (c) 2012 - P-a Backstrom <pa.backstrom@gmail.com>

 Based on ASMPlugin - http://sourceforge.net/projects/asmplugin/
 Copyright (c) 2006 - Andy Reek, D. Mitte

 This program is free software; you can redistribute it and/or
 modify it under the terms of the GNU General Public License
 as published by the Free Software Foundation; either version 2
 of the License, or (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301, USA.
 */
package at.laplace.tmpxplugin.ui.editor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceProxy;
import org.eclipse.core.resources.IResourceProxyVisitor;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.contentassist.CompletionProposal;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.IContentAssistProcessor;
import org.eclipse.jface.text.contentassist.IContextInformation;
import org.eclipse.jface.text.contentassist.IContextInformationValidator;
import org.eclipse.jface.text.templates.DocumentTemplateContext;
import org.eclipse.jface.text.templates.Template;
import org.eclipse.jface.text.templates.TemplateContextType;
import org.eclipse.jface.text.templates.TemplateProposal;
import org.eclipse.jface.text.templates.persistence.TemplateStore;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Display;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Icons;
import at.laplace.tmpxplugin.Patterns;
import at.laplace.tmpxplugin.symbols.ProjectSourceFilter;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolTree;
import at.laplace.tmpxplugin.symbols.TreeObjectType;
import at.laplace.tmpxplugin.ui.editor.PrefixExtractor.Prefix;
import at.laplace.tmpxplugin.ui.editor.PrefixExtractor.PrefixType;

/**
 * Class for content assist. Create the content assist list.
 * 
 * @author Daniel Mitte
 * @since 13.02.2006
 */
public class ASMCompletionProcessor implements IContentAssistProcessor {

    private static Image constImage;
    private static Image labelImage;
    private static Image macroImage;
    private static Image blockImage;
    private static List<String> directives;
    private static List<String> instructions;

    private PrefixExtractor extractor;

    static {
        constImage = new Image(Display.getCurrent(),
                Activator.getFilePathFromPlugin(Icons.TREE_CONST_ITEM));
        labelImage = new Image(Display.getCurrent(),
                Activator.getFilePathFromPlugin(Icons.TREE_LABEL_ITEM));
        macroImage = new Image(Display.getCurrent(),
                Activator.getFilePathFromPlugin(Icons.TREE_MACRO_ITEM));
        blockImage = new Image(Display.getCurrent(),
                Activator.getFilePathFromPlugin(Icons.TREE_BLOCK_ITEM));

        directives = new ArrayList<String>();
        for (var directive : ASMInstructionSet.getDirectives().values()) {
            var name = directive.name().substring(1);
            if (directive.hasArguments()) {
                name += " ";
            }
            directives.add(name);
        }

        instructions = new ArrayList<String>();
        for (var instruction : ASMInstructionSet.getInstructions().values()) {
            var name = instruction.name();
            if (instruction.hasArguments()) {
                name += " ";
            }
            instructions.add(name);
        }
    }

    private final ASMEditor editor;

    private final TemplateStore templateStore;
    private final TemplateContextType contextType;
    
    private IDocument document;

    public ASMCompletionProcessor(ASMEditor editor) {
        this.editor = editor;
        templateStore = Activator.getTemplateStore();
        contextType = ASMTemplateContextType.DEFAULT;
        extractor = new PrefixExtractor();
    }

    /**
     * {@inheritDoc}
     */
    public ICompletionProposal[] computeCompletionProposals(ITextViewer viewer,
            int offset) {
        ITextSelection selection = (ITextSelection) viewer
                .getSelectionProvider().getSelection();
        
        document = viewer.getDocument();

        int selectionOffset = offset;

        if (selection.getOffset() != offset) {
            selectionOffset = selection.getOffset();
        }
        
        Prefix prefix = extractor.getPrefix(viewer, selectionOffset);
        Region region = new Region(prefix.offset(), prefix.length());

        ICompletionProposal[] keyWordsProposals = computeWordProposals(viewer,
                region, prefix);

        return keyWordsProposals;
    }

    /**
     * Computes the word proposals.
     * 
     * @param viewer
     *            The viewer.
     * @param region
     *            The region.
     * @param prefix
     *            The prefix.
     * 
     * @return A list of the word proposal.
     */
    private ICompletionProposal[] computeWordProposals(ITextViewer viewer,
            Region region, Prefix prefix) {
        List<ICompletionProposal> proposalList = new ArrayList<ICompletionProposal>();

        int offset = region.getOffset();
        String smprefix = prefix.prefix().toLowerCase();
                
        SymbolTree localSymbols = editor != null ? editor.getSymbolTree()
                : null;

        if (prefix.hasType(PrefixType.INCLUDE)) {
            addIncludeFiles(prefix.prefix(), region, proposalList, offset, smprefix);
        }
        
        if (prefix.hasType(PrefixType.PETSCII)) {
            addPetscii(region, proposalList, offset, smprefix);
        }
        
        if (prefix.hasType(PrefixType.LABEL) && localSymbols != null) {
            addToProposalList(region, proposalList, offset, smprefix,
                    localSymbols.getSymbolsInScope(offset, TreeObjectType.CONST::equals), 
                    constImage);
            
            addToProposalList(region, proposalList, offset, smprefix,
                    localSymbols.getSymbolsInScope(offset, TreeObjectType.LABEL::equals), 
                    labelImage);

            addToProposalList(region, proposalList, offset, smprefix,
                    localSymbols.getSymbolsInScope(offset, TreeObjectType.BLOCK::equals), 
                    blockImage);
        }

        if (prefix.hasType(PrefixType.MACRO_CALL) && localSymbols != null) {
            addToProposalList(region, proposalList, offset, smprefix,
                    localSymbols.getSymbolsInScope(offset, TreeObjectType.MACRO::equals), 
                    macroImage);
        }

        if (prefix.hasType(PrefixType.LABEL)
                || prefix.hasType(PrefixType.MACRO_CALL)) {
            var input = editor.getEditorInput();
            var file = input.getAdapter(IFile.class);
            if (file != null) {
                addExternalSymbols(region, proposalList, offset, smprefix,
                        prefix, file);
            }
        }

        if (prefix.hasType(PrefixType.INSTRUCTION)) {
            addToProposalList(region, proposalList, offset, smprefix,
                    instructions, null);
        }

        if (prefix.hasType(PrefixType.DIRECTIVE)) {
            addToProposalList(region, proposalList, offset, smprefix,
                    directives, null);
        }

        if (prefix.hasType(PrefixType.LABEL)) {
            addTemplateProposals(viewer, offset, proposalList);
        }
        return toArray(proposalList);
    }

    private static ICompletionProposal[] toArray(List<ICompletionProposal> proposalList) {
        if (proposalList.isEmpty()) {
            return null;
        }

        return proposalList.toArray(new ICompletionProposal[proposalList.size()]);
    }
    
    private void addIncludeFiles(String word, Region region,
            List<ICompletionProposal> proposalList, int offset,
            String smprefix) {
        final var sourceFolder = ASMUtils.getSourceFolder(document);
        if (sourceFolder == null) {
            return;
        }
        
        final var sourcePath = sourceFolder.getFullPath();
        
        try {
            sourceFolder.accept(new IResourceProxyVisitor() {

                @Override
                public boolean visit(IResourceProxy proxy) throws CoreException {
                    if (proxy.getType() == IResource.FILE && Patterns.EXTENSION_PATTERN_ALL.matcher(extractExtension(proxy.getName())).matches()) {
                        var path = proxy.requestFullPath();
                        var filePath = path.makeRelativeTo(sourcePath);
                        addIncludeFile(filePath, word, region, proposalList, offset, smprefix);
                        return false;
                    }
                    return proxy.getType() == IResource.FOLDER;
                }
                
            }, IResource.NONE);
        } catch (CoreException e) {
            // ignored
        }
    }
    
    private static String extractExtension(String name) {
        int index = name.lastIndexOf('.');
        if (index != -1) {
            return name.substring(index + 1);
        }
        return "";
    }
    
    private static void addIncludeFile(IPath filePath, String word, Region region,
            List<ICompletionProposal> proposalList, int offset,
            String smprefix) {
        var name = filePath.toPortableString();
        if (!name.toLowerCase().startsWith(smprefix)) {
            return;
        }
        int cursorpos = name.length();
        proposalList.add(new CompletionProposal(name, offset,
                region.getLength(), cursorpos, null, name,
                null, null));
    }
    
    private void addPetscii(Region region,
            List<ICompletionProposal> proposalList, int offset,
            String smprefix) {
        for (var petscii : PetsciiTable.DATA) {
            if (petscii.startsWith(smprefix)) {
                int cursorpos = petscii.length();
                proposalList.add(new CompletionProposal(petscii, offset,
                        region.getLength(), cursorpos, null, petscii,
                        null, null));
            }
        }
    }

    protected void addExternalSymbols(Region region,
            List<ICompletionProposal> proposalList, int offset,
            String smprefix, Prefix prefix, IFile currentFile) {

        var project = currentFile.getProject();
        if (project == null) {
            return;
        }

        final var symbolKinds = selectSymbolKind(prefix);
        var groupedSymbolds = SymbolTable.getInstance()
            .getProjectSymbols(project, ProjectSourceFilter.of(project))
            .stream()
            .filter(s -> s.name().toLowerCase().startsWith(smprefix) 
                    && containsKind(symbolKinds, s.kind()) 
                    && !currentFile.equals(s.file()))
            .collect(Collectors.groupingBy(s -> s.kind()));
        for (SymbolKind kind : symbolKinds) {
            var symbols = groupedSymbolds.get(kind);
            if (symbols == null) {
                continue;
            }
            symbols.sort((a, b) -> symbolOrder(a, b));
            for (var symbol : symbols) {
                proposalList.add(createCompletionProposal(symbol, region, offset));
            }
        }
    }
    
    private static SymbolKind[] selectSymbolKind(Prefix prefix) {
        if (prefix.hasType(PrefixType.LABEL)) {
            return new SymbolKind[] { 
                    SymbolKind.CONST, 
                    SymbolKind.BLOCK,
                    SymbolKind.LABEL };
        } 
        
        if (prefix.hasType(PrefixType.MACRO_CALL)) {
            return new SymbolKind[] { SymbolKind.MACRO };
        } 
        
        return new SymbolKind[] { SymbolKind.CONST, SymbolKind.BLOCK,
                    SymbolKind.LABEL, SymbolKind.MACRO };
        
    }

    private static boolean containsKind(SymbolKind[] kinds, SymbolKind kind) {
        for (var k : kinds) {
            if (k == kind) {
                return true;
            }
        }
        return false;
    }

    // sort by name and file
    private static int symbolOrder(SymbolLocation a, SymbolLocation b) {
        int r = a.name().compareToIgnoreCase(b.name());
        if (r != 0) {
            return r;
        }
        return a.file().toString().compareToIgnoreCase(b.file().toString());
    }

    public static Image imageForSymbolKind(SymbolKind kind) {
        switch (kind) {
        case BLOCK:
            return blockImage;
        case CONST:
            return constImage;
        case LABEL:
            return labelImage;
        case MACRO:
            return macroImage;
        default:
            return null;
        }
    }
    
    private static CompletionProposal createCompletionProposal(SymbolLocation symbol, Region region, int offset) {
        var label = symbol.name();
        var source = symbol.file().getProjectRelativePath().toString();
        var image = imageForSymbolKind(symbol.kind());
        int cursorpos = label.length();
        var displayString = source == null ? label
                : "%s [%s]".formatted(label, source);
        return new CompletionProposal(label, offset,
                region.getLength(), cursorpos, image, displayString,
                null, null);
    }

    protected void addToProposalList(Region region,
            List<ICompletionProposal> proposalList, int offset,
            String smprefix, Collection<String> labels,
            Image image) {

        if (labels == null)
            return;

        for (String label : labels.stream().sorted((a, b) -> a.compareToIgnoreCase(b)).toList()) {

            if (label.toLowerCase().startsWith(smprefix)) {
                int cursorpos = label.length();
                proposalList.add(new CompletionProposal(label, offset,
                        region.getLength(), cursorpos, image, label,
                        null, null));
            }
        }
    }

    public void addTemplateProposals(ITextViewer viewer, int offset,
            List<ICompletionProposal> proposals) {
        IDocument document = viewer.getDocument();
        IRegion region = getReplaceRegion(document, offset);

        var context = new DocumentTemplateContext(contextType, document,
                region.getOffset(), region.getLength());
        context.setVariable("selection", getSelectedText(viewer));

        for (Template template : templateStore
                .getTemplates(contextType.getId())) {
            if (template.matches(context.getKey(), contextType.getId())) {
                Image image = null;
                int relevance = getRelevance(template, context.getKey());
                proposals.add(new TemplateProposal(template, context, region,
                        image, relevance));
            }
        }
    }

    private IRegion getReplaceRegion(IDocument document, int offset) {
        int start = offset;
        try {
            while (start > 0 && isPrefixChar(document.getChar(start - 1))) {
                start--;
            }
        } catch (BadLocationException e) {
            start = offset;
        }
        return new Region(start, offset - start);
    }

    private boolean isPrefixChar(char c) {
        return Character.isJavaIdentifierPart(c) || c == '.' || c == '_';
    }

    private String getSelectedText(ITextViewer viewer) {
        Point sel = viewer.getSelectedRange();
        if (sel != null && sel.y > 0) {
            try {
                return viewer.getDocument().get(sel.x, sel.y);
            } catch (BadLocationException e) {
                return "";
            }
        }
        return "";
    }

    private int getRelevance(Template template, String prefix) {
        if (!prefix.isEmpty() && template.getName().startsWith(prefix)) {
            return 100;
        }
        return 50;
    }

    /**
     * {@inheritDoc}
     */
    public IContextInformation[] computeContextInformation(ITextViewer viewer,
            int offset) {
        return null;
    }

    /**
     * {@inheritDoc}
     */
    public char[] getCompletionProposalAutoActivationCharacters() {
        return null;
    }

    /**
     * {@inheritDoc}
     */
    public char[] getContextInformationAutoActivationCharacters() {
        return null;
    }

    /**
     * {@inheritDoc}
     */
    public String getErrorMessage() {
        return null;
    }

    /**
     * {@inheritDoc}
     */
    public IContextInformationValidator getContextInformationValidator() {
        return null;
    }
}
