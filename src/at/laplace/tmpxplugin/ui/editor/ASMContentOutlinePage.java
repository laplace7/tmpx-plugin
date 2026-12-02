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

import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.TextSelection;
import org.eclipse.jface.viewers.IContentProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.views.contentoutline.ContentOutlinePage;

import at.laplace.tmpxplugin.symbols.SymbolTree;
import at.laplace.tmpxplugin.symbols.TreeObject;


/**
 * Outlinepage for the ASM-Editor.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class ASMContentOutlinePage extends ContentOutlinePage {

	private IEditorInput input;
	private ASMEditor editor;
	private ContentProvider contentProvider;

	/**
	 * The constructor.
	 * 
	 * @param editor An ASM-Editor.
	 */
	public ASMContentOutlinePage(ASMEditor editor) {
		this.editor = editor;
		contentProvider = new ContentProvider();
	}
	
	/**
	 * Sets the input for the outlinepage.
	 * 
	 * @param input The new input.
	 */
	public void setInput(IEditorInput input) {
		this.input = input;

		final TreeViewer viewer = getTreeViewer();

		if ((viewer != null) && (viewer.getContentProvider() != null)) {
			editor.getSite().getShell().getDisplay().asyncExec(new Runnable() {
				public void run() {
					Control control = viewer.getControl();
					control.setRedraw(false);

					ITextSelection textselect = (ITextSelection) editor.getSelectionProvider().getSelection();

					TreeObject treeobj = getSelectedTreeObject(viewer);
					viewer.setInput(ASMContentOutlinePage.this.input);
					viewer.refresh();
					viewer.expandAll();
					selectTreeObject(viewer, treeobj);

					editor.getSelectionProvider().setSelection(textselect);

					control.setRedraw(true);
				}
			});
		}
	}

	/**
	 * Returns the selected element in the tree viewer.
	 * 
	 * @param viewer The tree viewer.
	 * 
	 * @return The selected element.
	 */
    private TreeObject getSelectedTreeObject(TreeViewer viewer) {
        ISelection selection = viewer.getSelection();

        if (!selection.isEmpty()
                && selection instanceof IStructuredSelection structSel
                && structSel.getFirstElement() instanceof TreeObject tree) {
            return tree;
        }

        return null;
    }

	/**
	 * Select a given TreeObject in the given TreeViewer.
	 * 
	 * @param viewer The given TreeViewer.
	 * @param treeobj The given TreeObject.
	 */
	private void selectTreeObject(TreeViewer viewer, TreeObject treeobj) {
		if (treeobj == null) {
			return;
		}

		IContentProvider icp = viewer.getContentProvider();
		if (icp instanceof ContentProvider) {
			ContentProvider cp = (ContentProvider) icp;
			TreeObject fto = cp.findEqualTreeObject(treeobj);

			if (fto != null) {
				ArrayList<Object> newSelection = new ArrayList<Object>();
				newSelection.add(fto);
				viewer.setSelection(new StructuredSelection(newSelection));
			}
		}
	}

	/**
	 * {@inheritDoc}
	 */
	public void createControl(Composite parent) {
		super.createControl(parent);

		TreeViewer viewer = getTreeViewer();
		viewer.setContentProvider(this.contentProvider);
		viewer.setLabelProvider(new ASMLabelProvider());
		viewer.addSelectionChangedListener(this);
		viewer.setAutoExpandLevel(TreeViewer.ALL_LEVELS);

		if (input != null) {
			viewer.setInput(input);
		}
	}

	/**
	 * {@inheritDoc}
	 */
	public void selectionChanged(SelectionChangedEvent event) {
		super.selectionChanged(event);

		ISelection selection = event.getSelection();

		if (selection.isEmpty()) {
			editor.resetHighlightRange();
		} else {
			if (selection instanceof IStructuredSelection) {
				Object object = ((IStructuredSelection) selection).getFirstElement();

				if (object instanceof TreeObject) {
					try {
						Position position = (Position) ((TreeObject) object).getData();

						if (position != null) {
							editor.setHighlightRange(position.offset, 0, true);
							editor.getSelectionProvider().setSelection(new TextSelection(position.offset, position.length));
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
	private class ContentProvider implements ITreeContentProvider {

		private IEditorInput input;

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
			if (inputElement == input) {
			    return getTree().getRoot().getChildren();
			}

			return null;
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
		public void inputChanged(Viewer viewer, Object oldInput, Object newInput) {
			if (oldInput instanceof IEditorInput) {
				input = null;
			}

			if (newInput instanceof IEditorInput editorInput) {
				input = editorInput;
				// update handled by getTree()
				// 
	            // IDocument document = editor.getDocumentProvider().getDocument(editor.getEditorInput());
				// tree.parse(document);
			}
		}
		
		public TreeObject findEqualTreeObject(TreeObject treeobj) {
		    return getTree().findEqualTreeObject(treeobj);
		}
		
		SymbolTree getTree() {
		    return editor.getSymbolTree();
		}

	}

}
