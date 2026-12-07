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
package at.laplace.tmpxplugin.symbols;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.text.Position;

/**
 * An default TreeObject.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class TreeObject {

    // WARNING:
    // Do not override equals-method, we need identity for
    // selection of a TreeObject object in outline view
    // to work correctly!

    private TreeObject parent = null;

    private Position position = null;

    private ArrayList<TreeObject> children = new ArrayList<TreeObject>();

    private String name;

    private TreeObjectType type = TreeObjectType.NULL;

    /**
     * Construct an TreeObject with a given name.
     * 
     * @param name
     *            The name.
     */
    public TreeObject(String name) {
        this.name = name;
    }

    /**
     * Construct an TreeObject with a given name.
     * 
     * @param name
     *            The name.
     * @param type
     *            A type of a TreeObject.
     */
    public TreeObject(String name, TreeObjectType type) {
        this.name = name;
        this.type = type;
    }

    /**
     * Returns the parent object of the TreeObject.
     * 
     * @return The parent.
     */
    public TreeObject getParent() {
        return parent;
    }

    /**
     * Set a new parent.
     * 
     * @param parent
     *            The new parent.
     */
    public void setParent(TreeObject parent) {
        this.parent = parent;
    }

    public boolean contains(int offset) {
        return false;
    }
    
    /**
     * Get all Children of the TreeObject.
     * 
     * @return The children.
     */
    public TreeObject[] getChildren() {
        return children.toArray(new TreeObject[0]);
    }

    public List<TreeObject> getChildrenList() {
        return children;
    }

    /**
     * Set new Children.
     * 
     * @param children
     *            The new children.
     */
    public void setChildren(Object[] children) {
        this.children.clear();

        if (children != null) {
            for (Object child : children) {
                if (child instanceof TreeObject tree) {
                    this.children.add(tree);
                }
            }
        }
    }

    /**
     * Gets a child at the given position.
     * 
     * @param position
     *            The position.
     * 
     * @return The child or null if not available.
     */
    public Object getChild(int position) {
        return children.get(position);
    }

    /**
     * Adds a new Child.
     * 
     * @param child
     *            The new child.
     */
    public void addChild(Object child) {
        if (child instanceof TreeObject tree) {
            children.add(tree);
        }
    }

    /**
     * Removes a given child.
     * 
     * @param child
     *            The child to be removed.
     */
    public void removeChild(Object child) {
        children.remove(child);
    }

    /**
     * Removes a child a t the given position.
     * 
     * @param position
     *            The position.
     */
    public void removeChild(int position) {
        children.remove(position);
    }

    public String getName() {
        return name;
    }

    /**
     * Gets the position from the child.
     * 
     * @return The position.
     */
    public Position getPosition() {
        return position;
    }

    /**
     * Sets position of the TreeObejct.
     * 
     * @param position
     *            The data.
     */
    public void setPosition(Position position) {
        this.position = position;
    }

    /**
     * {@inheritDoc}
     */
    public String toString() {
        return name;
    }

    /**
     * Gets the type of the TreeObject
     * 
     * @return The type
     */
    public TreeObjectType getType() {
        return type;
    }

    /**
     * Sets a new type.
     * 
     * @param type
     *            The new type.
     */
    public void setType(TreeObjectType type) {
        this.type = type;
    }

}
