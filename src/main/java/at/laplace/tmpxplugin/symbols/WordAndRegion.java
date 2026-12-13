package at.laplace.tmpxplugin.symbols;

import org.eclipse.jface.text.IRegion;

public record WordAndRegion(String word, IRegion region) {
}