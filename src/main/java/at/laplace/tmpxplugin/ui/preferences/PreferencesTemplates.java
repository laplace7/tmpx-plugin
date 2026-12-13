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
package at.laplace.tmpxplugin.ui.preferences;

import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.rules.FastPartitioner;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.text.source.SourceViewerConfiguration;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.texteditor.templates.TemplatePreferencePage;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.ui.editor.ASMEditor;
import at.laplace.tmpxplugin.ui.editor.ASMPartitionScanner;
import at.laplace.tmpxplugin.ui.editor.ASMSourceViewerConfiguration;

/**
 * Preference page of Templates.
 * 
 * @author Andy Reek
 * @since 30.10.2005
 */
public class PreferencesTemplates extends TemplatePreferencePage {

    /**
     * Creates the page and set a ContextTypeRegistry, TemplateStore and
     * PreferenceStore.
     */
    public PreferencesTemplates() {
        setContextTypeRegistry(ASMEditor.getContextTypeRegistry());
        setTemplateStore(Activator.getTemplateStore());
        setPreferenceStore(Activator.getDefault().getPreferenceStore());
    }

    @Override
    protected SourceViewer createViewer(Composite parent) {
        int styles = SWT.V_SCROLL | SWT.H_SCROLL | SWT.MULTI | SWT.BORDER
                | SWT.FULL_SELECTION;
        SourceViewer viewer = new SourceViewer(parent, null, styles);

        SourceViewerConfiguration config = new ASMSourceViewerConfiguration(
                null);
        viewer.configure(config);

        if (viewer.getDocument() == null) {
            IDocument document = new Document();
            FastPartitioner partitioner = new FastPartitioner(
                    new ASMPartitionScanner(),
                    new String[] { Constants.PARTITION_STRING,
                            Constants.PARTITION_COMMENT_SINGLE });
            partitioner.connect(document);
            document.setDocumentPartitioner(partitioner);
            viewer.setDocument(document);
        }

        return viewer;
    }

    @Override
    protected boolean isShowFormatterSetting() {
        return false;
    }

}
