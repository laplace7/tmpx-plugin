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

import java.util.Map;
import java.util.TreeMap;

import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

import org.eclipse.core.runtime.Status;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;

/**
 * Loads an manages the instructions, which are uses in the editor.
 * 
 * @author Daniel Mitte
 * @since 24.02.2006
 */
public final class ASMInstructionSet {

    private static final String FILE_NAME = "asm_instruction_set.xml";

    private static final String DIRECTIVE_ELEMENT = "directive";
    private static final String INSTRUCTION_ELEMENT = "instruction";

    private static final String NAME_ATTR = "name";
    private static final String ARGS_ATTR = "args";
    private static final String DESCRIPTION_ATTR = "description";
    private static final String KIND_ATTR = "kind";

    private static final Map<String, Instruction> instructionMap = new TreeMap<>();
    private static final Map<String, Instruction> directiveMap = new TreeMap<>();

    public record Instruction(String name, boolean hasArguments, String kind, String description) {
    }
    
    static {
        loadXMLData();
    }

    /**
     * Must not be instantiated.
     */
    private ASMInstructionSet() {
        // Must not be instantiated.
    }

    public static Map<String, Instruction> getInstructions() {
        return instructionMap;
    }

    public static Map<String, Instruction> getDirectives() {
        return directiveMap;
    }
    
    public static Instruction getInstruction(String name) {
        return instructionMap.get(name);
    }
    
    public static Instruction getDirective(String name) {
        return instructionMap.get(name);
    }

    /**
     * Loads the instructions.
     */
    private static void loadXMLData() {
        try (var stream = ASMInstructionSet.class.getClassLoader()
                .getResourceAsStream(FILE_NAME)) {
            SAXParser parser = SAXParserFactory.newInstance().newSAXParser();
            parser.parse(stream, new DefaultHandler() {
                public void startElement(String uri, String localName,
                        String qName, Attributes attributes)
                        throws SAXException {
                    
                    var key = attributes.getValue(NAME_ATTR);
                    var description = attributes.getValue(DESCRIPTION_ATTR); 
                    var kind = attributes.getValue(KIND_ATTR);
                    var hasArguments = Boolean.valueOf(attributes.getValue(ARGS_ATTR));
                    Map<String, Instruction> map = null;
                    if (qName.equals(INSTRUCTION_ELEMENT)) {
                        map = instructionMap;
                    } else if (qName.equals(DIRECTIVE_ELEMENT)) {
                        map = directiveMap;
                    }
                    if (key != null) {
                        map.put(key, new Instruction(key, hasArguments, kind, description));
                    }
                }
            });
        } catch (Exception e) {
            Activator.getDefault().getLog()
                    .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                            Status.OK, Messages.LOAD_ASMISET_ERROR, e));
        }

    }
}
