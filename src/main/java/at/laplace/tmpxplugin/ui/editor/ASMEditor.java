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
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.ResourceBundle;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.ui.actions.IToggleBreakpointsTarget;
import org.eclipse.debug.ui.actions.IToggleBreakpointsTargetFactory;
import org.eclipse.debug.ui.actions.ToggleBreakpointAction;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.rules.FastPartitioner;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelExtension;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.IVerticalRuler;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.text.source.SourceViewerConfiguration;
import org.eclipse.jface.text.source.projection.ProjectionAnnotation;
import org.eclipse.jface.text.source.projection.ProjectionAnnotationModel;
import org.eclipse.jface.text.source.projection.ProjectionSupport;
import org.eclipse.jface.text.source.projection.ProjectionViewer;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.editors.text.TextEditor;
import org.eclipse.ui.editors.text.templates.ContributionContextTypeRegistry;
import org.eclipse.ui.texteditor.IDocumentProvider;
import org.eclipse.ui.texteditor.ITextEditorActionConstants;
import org.eclipse.ui.texteditor.ITextEditorActionDefinitionIds;
import org.eclipse.ui.texteditor.TextOperationAction;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.symbols.SymbolTree;
import at.laplace.tmpxplugin.ui.debug.ViceBreakpointAdapter;

/**
 * The editor class.
 * 
 * @author Andy Reek
 * @since 06.10.2005
 */
public class ASMEditor extends TextEditor {

    private final IDocumentListener documentListener;
    private IDocument trackedDocument;
    private final SymbolTree symbolTree;
    private boolean symbolTreeDirty;
    private ASMContentOutlinePage contentOutlinePage;
    private Annotation[] currentOccurences;

    /**
     * The ContextTypeRegistry of this Editor.
     */
    private static ContributionContextTypeRegistry contextTypeRegistry;

    private ProjectionAnnotationModel annotationModel;

    public ASMEditor() {
        super();
        setSourceViewerConfiguration(new ASMSourceViewerConfiguration(this));
        documentListener = new DocumentListener();
        symbolTree = new SymbolTree();
        symbolTreeDirty = true;
        currentOccurences = new Annotation[0];
    }
    
    /**
     * Returns the ContextTypeRegistry of this Editor.
     * 
     * @return The ContextTypeRegistry.
     */
    public static ContributionContextTypeRegistry getContextTypeRegistry() {
        if (contextTypeRegistry == null) {
            contextTypeRegistry = new ContributionContextTypeRegistry(Constants.TEMPLATE_REGISTRY_ID); 
        }

        return contextTypeRegistry;
    }

    @Override
    protected boolean isTabsToSpacesConversionEnabled() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    protected void initializeKeyBindingScopes() {
        setKeyBindingScopes(new String[] { Constants.CONTEXT_ID });
    }

    /**
     * {@inheritDoc}
     */
    public void init(IEditorSite site, IEditorInput input)
            throws PartInitException {
        super.init(site, input);

        IDocument document = getDocumentProvider()
                .getDocument(getEditorInput());
        FastPartitioner partitioner = new FastPartitioner(
                new ASMPartitionScanner(),
                new String[] { Constants.PARTITION_STRING,
                        Constants.PARTITION_COMMENT_SINGLE });
        partitioner.connect(document);
        document.setDocumentPartitioner(partitioner);
    }
    
    /**
     * {@inheritDoc}
     */
    protected void createActions() {
        super.createActions();

        ResourceBundle bundle = ResourceBundle
                .getBundle(Constants.MESSAGES);

        IAction action = new TextOperationAction(bundle,
                "ContentAssistProposal.", this,
                ISourceViewer.CONTENTASSIST_PROPOSALS);
        action.setActionDefinitionId(
                ITextEditorActionDefinitionIds.CONTENT_ASSIST_PROPOSALS);
        setAction("ContentAssistProposal", action);
        markAsStateDependentAction("ContentAssistProposal", true);
        
        if (getSourceViewer() instanceof SourceViewer viewer) {
            action = new ToggleCommentAction(viewer);
            action.setActionDefinitionId(Constants.TOGGLE_COMMENT_DEF_ACTION_ID);
            setAction(Constants.TOGGLE_COMMENT_ACTION_ID, action);
            markAsStateDependentAction(Constants.TOGGLE_COMMENT_ACTION_ID, true);

            action = new TriggerBuildAction(viewer, this.getEditorInput());
            action.setActionDefinitionId(Constants.TRIGGER_BUILD_ACTION_DEF_ID);
            setAction(Constants.TRIGGER_BUILD_ACTION_ID, action);
        }
        
        IAction toggleBreakpointAction = new ToggleBreakpointAction(this, null, getVerticalRuler());
        toggleBreakpointAction.setActionDefinitionId(IToggleBreakpointsTargetFactory.class.getName());
        setAction(ITextEditorActionConstants.RULER_DOUBLE_CLICK, toggleBreakpointAction);
    }

    /**
     * Refreshs the editor.
     */
    public void refreshSourceViewer() {
        ISourceViewer isv = getSourceViewer();
        if (isv instanceof SourceViewer viewer) {
            viewer.refresh();
        }
    }

    /**
     * {@inheritDoc}
     */
    public void dispose() {
        detachDocumentListener();

        SourceViewerConfiguration svc = getSourceViewerConfiguration();
        if (svc instanceof ASMSourceViewerConfiguration config) {
            config.dispose();
        }

        super.dispose();
    }

    /**
     * {@inheritDoc}
     */
    public <T> T getAdapter(Class<T> adapter) {
        if (ISourceViewer.class == adapter) {
            return adapter.cast(getSourceViewer());
        }
        if (IContentOutlinePage.class == adapter) {
            if (contentOutlinePage == null) {
                contentOutlinePage = new ASMContentOutlinePage(this);
                IEditorInput input = getEditorInput();

                if (input != null) {
                    contentOutlinePage.setInput(input);
                }
            }

            return adapter.cast(contentOutlinePage);
        }
        if (IToggleBreakpointsTarget.class == adapter) {
            return adapter.cast(new ViceBreakpointAdapter());
        }        
        return super.getAdapter(adapter);
    }

    /**
     * Updates the view of the outlinepage.
     */
    public void updateContentOutlinePage() {
        if (contentOutlinePage != null) {
            IEditorInput input = getEditorInput();

            if (input != null) {
                contentOutlinePage.setInput(input);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    public void createPartControl(Composite parent) {
        super.createPartControl(parent);
        ProjectionViewer viewer = (ProjectionViewer) getSourceViewer();

        ProjectionSupport projectionSupport = new ProjectionSupport(viewer,
                getAnnotationAccess(), getSharedColors());
        projectionSupport.install();

        // turn projection mode on
        viewer.doOperation(ProjectionViewer.TOGGLE);

        annotationModel = viewer.getProjectionAnnotationModel();
        
        getSelectionProvider().addSelectionChangedListener(event -> updateOccurrences(event));
    }

    /**
     * {@inheritDoc}
     */
    protected ISourceViewer createSourceViewer(Composite parent,
            IVerticalRuler ruler, int styles) {
        ISourceViewer viewer = new ProjectionViewer(parent, ruler,
                getOverviewRuler(), isOverviewRulerVisible(), styles);

        // ensure decoration support has been created and configured.
        getSourceViewerDecorationSupport(viewer);

        viewer.setDefaultPrefixes(new String[] { Constants.LINE_COMMENT_PREFIX },
                IDocument.DEFAULT_CONTENT_TYPE);
        viewer.setDefaultPrefixes(new String[] { Constants.LINE_COMMENT_PREFIX},
                Constants.PARTITION_COMMENT_SINGLE);
        return viewer;
    }

    /**
     * Update the folding structure with a given list of Positions.
     * 
     * @param positions
     *            The positions
     */
    public void updateFoldingStructure(ArrayList<Position> positions) {
        ArrayList<ProjectionAnnotation> deletions = new ArrayList<ProjectionAnnotation>();
        Object annotationObject = null;
        Position position = null;

        for (Iterator<?> iter = annotationModel.getAnnotationIterator(); iter
                .hasNext();) {
            annotationObject = iter.next();

            if (annotationObject instanceof ProjectionAnnotation annotation) {
                position = annotationModel.getPosition(annotation);

                if (positions.contains(position)) {
                    positions.remove(position);
                } else {
                    deletions.add(annotation);
                }
            }

        }

        Annotation[] removeAnnotations = deletions
                .toArray(new Annotation[deletions.size()]);

        // this will hold the new annotations along
        // with their corresponding positions
        HashMap<ProjectionAnnotation, Position> newAnnotations = new HashMap<ProjectionAnnotation, Position>();

        for (int i = 0; i < positions.size(); i++) {
            var annotation = new ProjectionAnnotation();
            newAnnotations.put(annotation, positions.get(i));
        }

        annotationModel.modifyAnnotations(removeAnnotations, newAnnotations,
                new Annotation[] {});
    }
    
    private void updateOccurrences(SelectionChangedEvent event) {
        if (!(event.getSelection() instanceof ITextSelection selection)) {
            return;
        }
        ISourceViewer viewer = getSourceViewer();
        if (viewer == null || viewer.getDocument() == null) {
            return;
        }

        IAnnotationModel model = viewer.getAnnotationModel();
        if (!(model instanceof IAnnotationModelExtension annotationModel)) {
            return;
        }

        IDocument doc = viewer.getDocument();
        String searchText = getTargetWordOrSelection(doc, selection.getOffset(), selection.getLength());

        Map<Annotation, Position> newAnnotations = new HashMap<>();

        if (searchText != null && searchText.length() >= 1) {
            String content = doc.get();
            for (int index = 0; (index = content.indexOf(searchText, index)) != -1; index += searchText.length()) {
                if (!isCompleteWord(index, searchText, content)) {
                    continue;
                }
                Annotation annotation = new Annotation(Constants.OCCURENCE_MARKER_ID, false, "Occurrence");
                newAnnotations.put(annotation, new Position(index, searchText.length()));
            }
        }

        annotationModel.replaceAnnotations(
                currentOccurences,
                newAnnotations
        );

        currentOccurences = newAnnotations.keySet().toArray(new Annotation[0]);
    }
    
    private static boolean isCompleteWord(int index, String searchText, String content) {
        if (index > 0 && TmpScanner.isWordPart(content.charAt(index - 1))) {
            return false;
        }
        int endIndex = index + searchText.length();
        if (endIndex < content.length() && TmpScanner.isWordPart(content.charAt(endIndex))) {
            return false;
        }
        return true;
    }
    
    private String getTargetWordOrSelection(IDocument doc, int offset, int length) {
        try {
            if (length == 0) {
                return null;
            }
            var selectedText = doc.get(offset, length);
            var selectedWord = extractWordAtOffset(doc, offset);
            // select complete words only!
            return selectedText.equals(selectedWord) ? selectedWord : null;
        } catch (BadLocationException e) {
            return null;
        }
    }

    private String extractWordAtOffset(IDocument doc, int offset) throws BadLocationException {
        int length = doc.getLength();
        if (offset < 0 || offset >= length) return null;

        int start = offset;
        while (start > 0 && TmpScanner.isWordPart(doc.getChar(start - 1))) {
            start--;
        }
        int end = offset;
        while (end < length && TmpScanner.isWordPart(doc.getChar(end))) {
            end++;
        }
        return (end > start) ? doc.get(start, end - start) : null;
    }
    
    @Override
    protected void doSetInput(IEditorInput input) throws CoreException {
        detachDocumentListener();
        super.doSetInput(input);
        attachDocumentListener();
    }

    private void attachDocumentListener() {
        IDocumentProvider provider = getDocumentProvider();
        IEditorInput input = getEditorInput();
        if (provider != null && input != null) {
            trackedDocument = provider.getDocument(input);
            if (trackedDocument != null) {
                trackedDocument.addDocumentListener(documentListener);
            }
        }
    }

    private void detachDocumentListener() {
        if (trackedDocument != null) {
            trackedDocument.removeDocumentListener(documentListener);
            trackedDocument = null;
        }
    }

    private void onDocumentModified(DocumentEvent event) {
        symbolTreeDirty = true;
    }

    private class DocumentListener implements IDocumentListener {

        @Override
        public void documentAboutToBeChanged(DocumentEvent event) {
        }

        @Override
        public void documentChanged(DocumentEvent event) {
           onDocumentModified(event);
        }
        
    }
    
    public SymbolTree getSymbolTree() {
        if (symbolTreeDirty && trackedDocument != null) {
            symbolTreeDirty = false;
            symbolTree.parse(trackedDocument);
        }
        return symbolTree;
    }
}
