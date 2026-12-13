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

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.reconciler.DirtyRegion;
import org.eclipse.jface.text.reconciler.IReconcilingStrategy;
import org.eclipse.jface.text.reconciler.IReconcilingStrategyExtension;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.Messages;

/**
 * The Reconciling Strategy for the ASM-Editor. Build the folding structure for
 * Folding.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class ASMReconcilingStategy
        implements IReconcilingStrategy, IReconcilingStrategyExtension {

    private IDocument document;

    private ASMEditor editor;

    /**
     * The constructor.
     * 
     * @param editor
     *            The ASM-Editor.
     */
    public ASMReconcilingStategy(ASMEditor editor) {
        this.editor = editor;
    }

    /**
     * {@inheritDoc}
     */
    public void setDocument(IDocument document) {
        this.document = document;
    }

    /**
     * {@inheritDoc}
     */
    public final void setProgressMonitor(final IProgressMonitor monitor) {
    }

    /**
     * Returns the document.
     * 
     * @return The document.
     */
    public IDocument getDocument() {
        return document;
    }

    /**
     * {@inheritDoc}
     */
    public void initialReconcile() {
        parse();
    }

    /**
     * {@inheritDoc}
     */
    public void reconcile(DirtyRegion dirtyRegion, IRegion subRegion) {
        parse();
    }

    /**
     * {@inheritDoc}
     */
    public void reconcile(IRegion partition) {
        parse();
    }

    /**
     * Parse the document for the folding structure.
     */
    private void parse() {
        if (document == null) {
            return;
        }

        final var detector = new PartitionDetector(document);
        final var positions = detector.getPositions();

        try {
            int numberOfLines = document.getNumberOfLines();
            for (int lineNumber = 0; lineNumber < numberOfLines; lineNumber++) {
                detector.nextLine(lineNumber);
            }
        } catch (BadLocationException e) {
            Activator.getDefault().getLog()
                    .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                            Status.OK, Messages.BADLOCATION_ERROR, e));
        }

        if (editor == null) {
            return;
        }

        editor.getSite().getShell().getDisplay().asyncExec(new Runnable() {
            public void run() {
                editor.updateFoldingStructure(positions);
            }
        });
    }

    private static record Scope(String expectedEndName, int startOffset,
            boolean blockAllowed, Scope parent) {

    }

    private static class PartitionDetector {

        private final IDocument document;
        private final int numberOfLines;
        private final ArrayList<Position> positions;

        private Scope scope;
        private int lineOffset;
        private String line;

        PartitionDetector(IDocument document) {
            this.document = document;
            numberOfLines = document.getNumberOfLines();
            positions = new ArrayList<>();
            scope = new Scope(null, -1, true, null);
        }

        public ArrayList<Position> getPositions() {
            return positions;
        }

        public void nextLine(int lineNumber) throws BadLocationException {
            lineOffset = document.getLineOffset(lineNumber);
            line = document.get(lineOffset, document.getLineLength(lineNumber));

            if (detect(Directives.MACRO) || detect(Directives.SEGMENT)) {
                scope = new Scope(Directives.ENDM, lineOffset, false, scope);
            } else if (scope.blockAllowed && detect(Directives.BLOCK)) {
                if (lineNumber > 0) {
                    // start in line with label
                    lineOffset = document.getLineOffset(lineNumber - 1);
                }
                scope = new Scope(Directives.BEND, lineOffset, true, scope);
            }

            if (scope.expectedEndName != null
                    && detect(scope.expectedEndName)) {
                var startOffset = scope.startOffset;
                scope = scope.parent;

                int length;
                if (lineNumber + 1 >= numberOfLines) {
                    length = lineOffset + document.getLineLength(lineNumber)
                            - startOffset;
                } else {
                    length = document.getLineOffset(lineNumber + 1)
                            - startOffset;
                }

                positions.add(new Position(startOffset, length));
            }
        }

        private boolean detect(String name) throws BadLocationException {
            int index = line.indexOf(name);
            return index != -1 && document.getContentType(lineOffset + index)
                    .equals(Document.DEFAULT_CONTENT_TYPE);
        }
    }
}
