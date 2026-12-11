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

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.TextSelection;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerComparator;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.texteditor.IDocumentProvider;
import org.eclipse.ui.views.contentoutline.ContentOutlinePage;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Icons;
import at.laplace.tmpxplugin.symbols.SymbolTree;
import at.laplace.tmpxplugin.symbols.SymbolTree.ElementComparer;
import at.laplace.tmpxplugin.symbols.SymbolTree.GroupTreeObject;
import at.laplace.tmpxplugin.symbols.TreeObject;
import at.laplace.tmpxplugin.symbols.TreeObjectType;

/**
 * Outlinepage for the ASM-Editor.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class ASMContentOutlinePage extends ContentOutlinePage
        implements IDocumentListener {

    private static final Image ALPHA_SORT_IMAGE;
    private static final Image GROUPED_IMAGE;
    
    static {
        String file = Activator.getFilePathFromPlugin(Icons.VIEW_ALPHA_SORT);
        ALPHA_SORT_IMAGE = new Image(Display.getCurrent(), file);
        
        file = Activator.getFilePathFromPlugin(Icons.VIEW_GROUPED);
        GROUPED_IMAGE = new Image(Display.getCurrent(), file);
    }
    
    private IEditorInput input;
    private IDocument document;
    private final ASMEditor editor;
    private final ContentProvider contentProvider;
    private final ViewerComparator alphabeticalComparator;
    private boolean linkWithEditor = false;
    private boolean grouped = true;
    private boolean sortAlphabetically = true;
    private Action toggleLinkWithEditorAction;
    private Action toggleGroupAction;
    private Action toggleSortAction;
    private boolean ignoreOwnSelection = false;

    /**
     * The constructor.
     * 
     * @param editor
     *            An ASM-Editor.
     */
    public ASMContentOutlinePage(ASMEditor editor) {
        this.editor = editor;
        contentProvider = new ContentProvider(grouped);
        alphabeticalComparator = new OutlineSortComparator();
    }

    public void setInput(IEditorInput newInput) {
        if (this.input == newInput) {
            return;
        }
        detachDocumentListener();
        this.input = newInput;
        this.document = resolveDocument(newInput);
        attachDocumentListener();

        syncActionStates(input);

        refreshViewerInput();
    }

    @Override
    public void createControl(Composite parent) {
        super.createControl(parent);

        getSite().getWorkbenchWindow().getSelectionService()
                .addPostSelectionListener(editorSelectionListener);

        readPreferences();

        TreeViewer viewer = getTreeViewer();
        contentProvider.grouped = this.grouped;
        viewer.setContentProvider(this.contentProvider);
        viewer.setLabelProvider(new ASMLabelProvider());
        viewer.addSelectionChangedListener(this);
        viewer.setAutoExpandLevel(TreeViewer.ALL_LEVELS);
        viewer.setComparer(new ElementComparer());
        applySortMode(viewer);
        
        toggleLinkWithEditorAction = createLinkWithEditorAction();
        toggleGroupAction = createToggleGroupAction();
        toggleSortAction = createToggleSortAction();

        IToolBarManager toolBarManager = getSite().getActionBars()
                .getToolBarManager();
        toolBarManager.add(toggleLinkWithEditorAction);
        toolBarManager.add(toggleGroupAction);
        toolBarManager.add(toggleSortAction);
        toolBarManager.update(false);

        refreshViewerInput();
    }

    private Action createLinkWithEditorAction() {
        Action action = new Action("Link with Editor", IAction.AS_CHECK_BOX) {
            public void run() {
                setLinkWithEditor(isChecked());
            };
        };
        action.setChecked(linkWithEditor);
        action.setToolTipText("Toggle link editor selection to element in outline");
        action.setImageDescriptor(PlatformUI.getWorkbench().getSharedImages()
                .getImageDescriptor(ISharedImages.IMG_ELCL_SYNCED));
        return action;
    }

    private Action createToggleGroupAction() {
        Action action = new Action("Group", IAction.AS_CHECK_BOX) {
            public void run() {
                setGrouped(isChecked());
            };
        };
        action.setChecked(grouped);
        action.setToolTipText("Toggle grouping");
        action.setImageDescriptor(ImageDescriptor.createFromImage(GROUPED_IMAGE));
        return action;
    }

    private Action createToggleSortAction() {
        Action action = new Action("Sort Alphabetically",
                IAction.AS_CHECK_BOX) {
            @Override
            public void run() {
                setSortAlphabetically(isChecked());
            }
        };
        action.setChecked(sortAlphabetically);
        action.setToolTipText("Sort outline entries alphabetically");
        action.setImageDescriptor(ImageDescriptor.createFromImage(ALPHA_SORT_IMAGE));
        return action;
    }
    
    @Override
    public void dispose() {
        getSite().getWorkbenchWindow().getSelectionService()
                .removePostSelectionListener(editorSelectionListener);
        super.dispose();
    }

    private void refreshViewerInput() {
        TreeViewer viewer = getTreeViewer();
        if (viewer == null || viewer.getControl().isDisposed()) {
            return;
        }
        Object model = editor.getSymbolTree();
        if (model != null) {
            viewer.setInput(model);
        }
    }

    private IDocument resolveDocument(IEditorInput editorInput) {
        if (editor == null || editorInput == null) {
            return null;
        }
        IDocumentProvider provider = editor.getDocumentProvider();
        return provider != null ? provider.getDocument(editorInput) : null;
    }

    private void attachDocumentListener() {
        if (document != null) {
            document.addDocumentListener(this);
        }
    }

    private void detachDocumentListener() {
        if (document != null) {
            document.removeDocumentListener(this);
        }
    }


    @Override
    public void documentAboutToBeChanged(DocumentEvent event) {
    }

    @Override
    public void documentChanged(DocumentEvent event) {
        refreshViewerInput();
    }

    private final ISelectionListener editorSelectionListener = new ISelectionListener() {
        @Override
        public void selectionChanged(IWorkbenchPart part,
                ISelection selection) {
            if (!linkWithEditor 
                    || part != editor
                    || !(selection instanceof ITextSelection textSelection)) {
                return;
            }
            try {
                ignoreOwnSelection = true;
                selectNearestOutlineItem(textSelection.getOffset());
            } finally {
                ignoreOwnSelection = false;
            }
        }
    };

    private void selectNearestOutlineItem(int caretOffset) {
        TreeViewer viewer = getTreeViewer();
        if (viewer == null || viewer.getControl().isDisposed()) {
            return;
        }

        var bestMatch = findNearestEntry(caretOffset);
        if (bestMatch == null) {
            return;
        }

        viewer.setSelection(new StructuredSelection(bestMatch), true);
    }

    private TreeObject findNearestEntry(int caretOffset) {
        return editor.getSymbolTree().findNearest(caretOffset);
    }
    
    private void readPreferences() {
        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        linkWithEditor = store.getBoolean(Constants.PREFERENCES_OUTLINE_LINK_WITH_EDITOR);
        grouped = store.getBoolean(Constants.PREFERENCES_OUTLINE_GROUPED);
        sortAlphabetically = store
                .getBoolean(Constants.PREFERENCES_OUTLINE_SORTED);        
    }

    private void syncActionStates(IEditorInput currentInput) {
        readPreferences();
        
        contentProvider.grouped = grouped;
        applySortMode(getTreeViewer());

        boolean hasInput = currentInput != null;
        if (toggleLinkWithEditorAction != null) {
            toggleLinkWithEditorAction.setChecked(linkWithEditor);
            toggleLinkWithEditorAction.setEnabled(hasInput);
        }
        if (toggleGroupAction != null) {
            toggleGroupAction.setChecked(grouped);
            toggleGroupAction.setEnabled(hasInput);
        }
        if (toggleSortAction != null) {
            toggleSortAction.setChecked(sortAlphabetically);
            toggleSortAction.setEnabled(hasInput);
        }
    }

    private void applySortMode(TreeViewer viewer) {
        if (viewer != null && !viewer.getControl().isDisposed()) {
            viewer.setComparator(
                    sortAlphabetically ? alphabeticalComparator : null);
            viewer.expandAll();
        }
    }
    
    private void setLinkWithEditor(boolean link) {
        linkWithEditor = link;
        
        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        store.setValue(Constants.PREFERENCES_OUTLINE_GROUPED, link);
    }
    
    private void setSortAlphabetically(boolean sort) {
        sortAlphabetically = sort;
        IPreferenceStore store = Activator.getDefault()
                .getPreferenceStore();
        store.setValue(Constants.PREFERENCES_OUTLINE_SORTED,
                sortAlphabetically);
        applySortMode(getTreeViewer());
    }

    private void setGrouped(boolean grouped) {
        this.grouped = grouped;
        contentProvider.grouped = grouped;
        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        store.setValue(Constants.PREFERENCES_OUTLINE_GROUPED, grouped);

        TreeViewer viewer = getTreeViewer();
        if (viewer == null || viewer.getControl().isDisposed()) {
            return;
        }

        viewer.refresh();
        viewer.expandAll();
    }

    /**
     * {@inheritDoc}
     */
    public void selectionChanged(SelectionChangedEvent event) {
        super.selectionChanged(event);
        
        if (ignoreOwnSelection) {
            return;
        }
        
        ISelection selection = event.getSelection();

        if (selection.isEmpty()) {
            editor.resetHighlightRange();
        } else {
            if (selection instanceof IStructuredSelection) {
                Object object = ((IStructuredSelection) selection)
                        .getFirstElement();

                if (object instanceof TreeObject tree) {
                    try {
                        Position position = tree.getPosition();

                        if (position != null) {
                            editor.setHighlightRange(position.offset, 0, true);
                            editor.getSelectionProvider().setSelection(
                                    new TextSelection(position.offset,
                                            position.length));
                        }
                    } catch (IllegalArgumentException x) {
                        editor.resetHighlightRange();
                    }
                }
            }
        }
    }

    /**
     * The ContentProvider for the TreeViewer in ContentOutlinePage.
     * 
     * @author Andy Reek
     * @since 08.09.2006
     */
    private static class ContentProvider implements ITreeContentProvider {

        private static TreeObjectType[] GROUPS = new TreeObjectType[] {
                TreeObjectType.CONST, TreeObjectType.LABEL,
                TreeObjectType.MACRO, TreeObjectType.BLOCK };

        private SymbolTree input;

        private boolean grouped;

        public ContentProvider(boolean grouped) {
            this.grouped = grouped;
        }

        /**
         * {@inheritDoc}
         */
        public Object[] getChildren(Object parentElement) {
            if (parentElement instanceof TreeObject tree) {
                return tree.getChildren();
            }

            return null;
        }

        /**
         * {@inheritDoc}
         */
        public Object getParent(Object element) {
            if (element instanceof TreeObject tree) {
                return tree.getParent();
            }

            return null;
        }

        /**
         * {@inheritDoc}
         */
        public boolean hasChildren(Object element) {
            if (element instanceof TreeObject tree) {
                return tree.getChildren().length > 0;
            }

            return false;
        }

        /**
         * {@inheritDoc}
         */
        public Object[] getElements(Object inputElement) {
            if (inputElement != input) {
                return null;
            }
            if (grouped) {
                return input.getGroups(GROUPS);
            }
            return input.getRoot().getChildren();
        }

        /**
         * {@inheritDoc}
         */
        public void dispose() {
            input = null;
        }

        /**
         * {@inheritDoc}
         */
        public void inputChanged(Viewer viewer, Object oldInput,
                Object newInput) {
            if (oldInput instanceof SymbolTree) {
                input = null;
            }

            if (newInput instanceof SymbolTree tree) {
                input = tree;
            }
        }

    }

    public static class OutlineSortComparator extends ViewerComparator {

        @Override
        public int compare(Viewer viewer, Object e1, Object e2) {
            if (e1 instanceof GroupTreeObject g1
                    && e2 instanceof GroupTreeObject g2) {
                return g1.getOrder() - g2.getOrder();
            }

            String label1 = getLabel(e1);
            String label2 = getLabel(e2);
            return label1.compareToIgnoreCase(label2);
        }

        private String getLabel(Object element) {
            return element != null ? element.toString() : "";
        }
    }

}
