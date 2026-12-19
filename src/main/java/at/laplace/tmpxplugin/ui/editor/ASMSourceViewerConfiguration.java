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

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextHover;
import org.eclipse.jface.text.contentassist.ContentAssistant;
import org.eclipse.jface.text.contentassist.IContentAssistant;
import org.eclipse.jface.text.formatter.IContentFormatter;
import org.eclipse.jface.text.hyperlink.IHyperlinkDetector;
import org.eclipse.jface.text.presentation.IPresentationReconciler;
import org.eclipse.jface.text.presentation.PresentationReconciler;
import org.eclipse.jface.text.reconciler.IReconciler;
import org.eclipse.jface.text.reconciler.IReconcilingStrategy;
import org.eclipse.jface.text.reconciler.MonoReconciler;
import org.eclipse.jface.text.rules.DefaultDamagerRepairer;
import org.eclipse.jface.text.source.DefaultAnnotationHover;
import org.eclipse.jface.text.source.IAnnotationHover;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.ui.editors.text.TextSourceViewerConfiguration;

import at.laplace.tmpxplugin.Constants;


/**
 * Configurations for the ASMEditor. Provides syntax highlighting.
 * 
 * @author Andy Reek
 * @since 15.11.2005
 */
public class ASMSourceViewerConfiguration extends TextSourceViewerConfiguration {

  /**
   * The underlying ASM editor.
   */
  private ASMEditor editor;

  /**
   * Rule scanner for default ASM code.
   */
  private ASMCodeScanner asmcodescanner = null;

  /**
   * Rule scanner for comment, multi-comment and string parts.
   */
  private PropertyChangeRuleBaseScanner[] scanner = new PropertyChangeRuleBaseScanner[2];

  /**
   * The constructor.
   * 
   * @param editor The underlying ASM editor.
   */
  public ASMSourceViewerConfiguration(ASMEditor editor) {
    this.editor = editor;
  }
  
  /**
   * {@inheritDoc}
   */
  public IContentAssistant getContentAssistant(ISourceViewer sourceViewer) {
    ContentAssistant assistant = new ContentAssistant();
    var contentAssistProcessor = new ASMCompletionProcessor(editor);
    assistant.setContentAssistProcessor(contentAssistProcessor, IDocument.DEFAULT_CONTENT_TYPE);
    assistant.setContentAssistProcessor(contentAssistProcessor, Constants.PARTITION_STRING);
    assistant.setContextInformationPopupOrientation(IContentAssistant.PROPOSAL_OVERLAY);
    assistant.enableAutoActivation(true);
    assistant.enableAutoInsert(true);
    assistant.setAutoActivationDelay(500);
    
    assistant.enablePrefixCompletion(true);
    return assistant;
  }

  @Override
    public IContentFormatter getContentFormatter(ISourceViewer sourceViewer) {
        return new ASMContentFormatter();
    }
  
  /**
   * {@inheritDoc}
   */
  public IPresentationReconciler getPresentationReconciler(ISourceViewer sourceViewer) {
    PresentationReconciler reconciler = new PresentationReconciler();

    asmcodescanner = new ASMCodeScanner(sourceViewer);
    DefaultDamagerRepairer dr = new DefaultDamagerRepairer(asmcodescanner);
    reconciler.setDamager(dr, IDocument.DEFAULT_CONTENT_TYPE);
    reconciler.setRepairer(dr, IDocument.DEFAULT_CONTENT_TYPE);

    scanner[0] = new PropertyChangeRuleBaseScanner(editor, Constants.PREFERENCES_TEXTCOLOR_COMMENT);
    dr = new DefaultDamagerRepairer(scanner[0]);
    reconciler.setDamager(dr, Constants.PARTITION_COMMENT_SINGLE);
    reconciler.setRepairer(dr, Constants.PARTITION_COMMENT_SINGLE);

    scanner[1] = new PropertyChangeRuleBaseScanner(editor, Constants.PREFERENCES_TEXTCOLOR_STRING);
    dr = new DefaultDamagerRepairer(scanner[1]);
    reconciler.setDamager(dr, Constants.PARTITION_STRING);
    reconciler.setRepairer(dr, Constants.PARTITION_STRING);

    return reconciler;
  }

  /**
   * {@inheritDoc}
   */
  public IReconciler getReconciler(ISourceViewer sourceViewer) {
    IReconcilingStrategy reconcilingStrategy = new ASMReconcilingStategy(editor);

    MonoReconciler reconciler = new MonoReconciler(reconcilingStrategy, false);
    reconciler.setProgressMonitor(new NullProgressMonitor());
    reconciler.setDelay(500);

    return reconciler;
  }
  
  @Override
    public IHyperlinkDetector[] getHyperlinkDetectors(
            ISourceViewer sourceViewer) {
      return new IHyperlinkDetector[] {
              new ASMHyperlinkDetector(editor),
              new IncludeHyperlinkDetector()
          };
    }
  
  @Override
  public IAnnotationHover getAnnotationHover(ISourceViewer sourceViewer) {
      return new DefaultAnnotationHover();
  }

  @Override
  public ITextHover getTextHover(ISourceViewer sourceViewer,
          String contentType) {
      if (IDocument.DEFAULT_CONTENT_TYPE.equals(contentType)) {
          return new ASMSymbolTextHover(editor);
      }
      return null;
  }

  /**
   * Remove all rule scanners from property change listener.
   */
  public void dispose() {
    if (asmcodescanner != null) {
      asmcodescanner.dispose();
    }

    for (int i = 0; i < scanner.length; i++) {
      if (scanner[i] != null) {
        scanner[i].dispose();
      }
    }
  }
}
