package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.jface.text.IRegion;

public record WordAndRegion(String word, IRegion region) {
}