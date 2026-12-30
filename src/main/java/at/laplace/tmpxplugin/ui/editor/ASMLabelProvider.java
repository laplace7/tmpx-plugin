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

import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.model.WorkbenchLabelProvider;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Icons;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolTree.GroupTreeObject;
import at.laplace.tmpxplugin.symbols.TreeObject;

/**
 * LabelProvider for the tree objects in the outlinepage.
 * 
 * @author Daniel Mitte
 * @since 13.02.2006
 */
public class ASMLabelProvider extends LabelProvider {

    /** Refer to WorkbenchLabelProvider */
    private WorkbenchLabelProvider fWorkbenchLabelProvider;

    /** root procedure picture */
    private static final Image BLOCK_ROOT_IMAGE;

    private static final Image CONST_ROOT_IMAGE;
    

    /** root macro picture */
    private static final Image MACRO_ROOT_IMAGE;

    /** root label picture */
    private static final Image LABEL_ROOT_IMAGE;

    /** tree procedure picture */
    private static final Image BLOCK_IMAGE;

    private static final Image CONST_IMAGE;
    
    /** tree macro picture */
    private static final Image MACRO_IMAGE;

    /** tree label picture */
    private static final Image LABEL_IMAGE;

    static {
        String file;

        file = Activator.getFilePathFromPlugin(Icons.TREE_BLOCK_GROUP);
        BLOCK_ROOT_IMAGE = new Image(Display.getCurrent(), file);

        file = Activator.getFilePathFromPlugin(Icons.TREE_CONST_GROUP);
        CONST_ROOT_IMAGE = new Image(Display.getCurrent(), file);

        file = Activator.getFilePathFromPlugin(Icons.TREE_MACRO_GROUP);
        MACRO_ROOT_IMAGE = new Image(Display.getCurrent(), file);

        file = Activator.getFilePathFromPlugin(Icons.TREE_LABEL_GROUP);
        LABEL_ROOT_IMAGE = new Image(Display.getCurrent(), file);

        file = Activator.getFilePathFromPlugin(Icons.TREE_BLOCK_ITEM);
        BLOCK_IMAGE = new Image(Display.getCurrent(), file);

        file = Activator.getFilePathFromPlugin(Icons.TREE_CONST_ITEM);
        CONST_IMAGE = new Image(Display.getCurrent(), file);

        file = Activator.getFilePathFromPlugin(Icons.TREE_MACRO_ITEM);
        MACRO_IMAGE = new Image(Display.getCurrent(), file);

        file = Activator.getFilePathFromPlugin(Icons.TREE_LABEL_ITEM);
        LABEL_IMAGE = new Image(Display.getCurrent(), file);
    }

    /**
     * Constructor for ASMLabelProvider.
     * 
     * Create a custom LabelProvider to use images.
     */
    public ASMLabelProvider() {
        fWorkbenchLabelProvider = new WorkbenchLabelProvider();
    }

    /**
     * {@inheritDoc}
     */
    public String getText(Object element) {
        if (element instanceof TreeObject elem) {
            return elem.toString();
        }

        return fWorkbenchLabelProvider.getText(element);
    }

    /**
     * {@inheritDoc}
     */
    public Image getImage(Object element) {
        if (element instanceof GroupTreeObject group) {
            switch (group.getKind()) {
            case SymbolKind.BLOCK:
                return BLOCK_ROOT_IMAGE;
            case SymbolKind.CONST:
                return CONST_ROOT_IMAGE;
            case SymbolKind.MACRO:
                return MACRO_ROOT_IMAGE;
            case SymbolKind.LABEL:
                return LABEL_ROOT_IMAGE;     
            default:
                return null;
            }            
        }
        if (element instanceof TreeObject elem) {
            switch (elem.getKind()) {
            case SymbolKind.BLOCK:
                return BLOCK_IMAGE;
            case SymbolKind.CONST:
                return CONST_IMAGE;
            case SymbolKind.MACRO:
                return MACRO_IMAGE;
            case SymbolKind.LABEL:
                return LABEL_IMAGE;
            default:
                return null;
            }
        }

        return fWorkbenchLabelProvider.getImage(element);
    }

    /**
     * {@inheritDoc}
     */
    public void dispose() {
        if (fWorkbenchLabelProvider != null) {
            fWorkbenchLabelProvider.dispose();
            fWorkbenchLabelProvider = null;
        }
    }
}
