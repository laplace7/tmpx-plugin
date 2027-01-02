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
package at.laplace.tmpxplugin;

import org.eclipse.jface.resource.ImageDescriptor;

/**
 * Class which holds several constants.
 *
 * @author Andy Reek
 * @since 06.10.2005
 */
public class Constants {

    // Important IDs.

    public static final String BUILDER_ID = "at.laplace.tmpxplugin.builder";
    public static final String CONSOLE_ID = "at.laplace.tmpxplugin.console";
    public static final String CONTENT_TYPE_ID = "at.laplace.tmpxplugin.asm.contenttype";
    public static final String CONTEXT_ID = "at.laplace.tmpxplugin.editorScope";
    public static final String DEBUG_MODEL_ID = "at.laplace.tmpxplugin.debug.model";
    public static final String EDITOR_ID = "at.laplace.tmpxplugin.AsmEditor";
    public static final String LINE_BREAKPOINT_MARKER_ID = "at.laplace.tmpxplugin.debug.lineBreakpointMarker";
    public static final String MESSAGES = "at.laplace.tmpxplugin.messages";
    public static final String NATURE_ID = "at.laplace.tmpxplugin.nature";
    public static final String NAVIGATOR_ID = "at.laplace.tmpxplugin.navigator";
    public static final String OCCURENCE_MARKER_ID = "at.laplace.tmpxplugin.occurrenceAnnotation";
    public static final String PERSPECTIVE_ID = "at.laplace.tmpxplugin.perspective";
    public static final String PLUGIN_ID = "at.laplace.tmpxplugin";
    public static final String PROBLEM_MARKER_ID = "at.laplace.tmpxplugin.marker";
    public static final String TEMPLATE_REGISTRY_ID = "at.laplace.tmpxplugin.templateRegistry";
    public static final String TEMPLATE_TYPE_ID = "at.laplace.tmpxplugin.templateType";

    public static final String TRIGGER_BUILD_ACTION_ID = "trigger.build";
    public static final String TRIGGER_BUILD_ACTION_DEF_ID = "at.laplace.tmpxplugin.trigger.build";
    public static final String TOGGLE_COMMENT_ACTION_ID = "toggle.comment";
    public static final String TOGGLE_COMMENT_DEF_ACTION_ID = "at.laplace.tmpxplugin.toggle.comment";
    
    /**
     * The LaunchConfigurationType ID.
     */
    public static final String LAUNCH_EMULATOR_CONFIG_TYPE_ID = "at.laplace.tmpxplugin.launchEmulator";
    public static final String C64U_LAUNCH_CONFIG_TYPE_ID = "at.laplace.tmpxplugin.launchC64U";

    public static final String WIZARD_NEW_PROJECT_ID = "at.laplace.tmpxplugin.wizardNewProject";
    public static final String WIZARD_NEW_FILE_ID = "at.laplace.tmpxplugin.wizardNewFile";

    // Names of properties in the PreferenceStore.

    public static final String PROPERTY_TEMPLATES = "templates";

    // Text style preference keys.
    public static final String PREFERENCES_THEME = "preferences.theme";

    public static final String PREFERENCES_TEXTCOLOR_DEFAULT = "preferences.textcolor.default";
    public static final String PREFERENCES_TEXTCOLOR_INSTRUCTION = "preferences.textcolor.instruction";
    public static final String PREFERENCES_TEXTCOLOR_INSTRUCTION_BRANCH = "preferences.textcolor.instruction.branch";
    public static final String PREFERENCES_TEXTCOLOR_DIRECTIVE = "preferences.textcolor.directive";
    public static final String PREFERENCES_TEXTCOLOR_DIRECTIVE_BRANCH = "preferences.textcolor.directive.branch";
    public static final String PREFERENCES_TEXTCOLOR_DIRECTIVE_BLOCK = "preferences.textcolor.directive.block";
    public static final String PREFERENCES_TEXTCOLOR_CONSTANT = "preferences.textcolor.constant";
    public static final String PREFERENCES_TEXTCOLOR_STRING = "preferences.textcolor.string";
    public static final String PREFERENCES_TEXTCOLOR_MACRO_CALL = "preferences.textcolor.macro.call";
    public static final String PREFERENCES_TEXTCOLOR_MACRO_PARAMETER = "preferences.textcolor.macro.parameter";
    public static final String PREFERENCES_TEXTCOLOR_OPERATOR = "preferences.textcolor.operator";
    public static final String PREFERENCES_TEXTCOLOR_COMMENT = "preferences.textcolor.comment";

    /**
     * Compiler name Property.
     */
    public static final String PREFERENCES_COMPILER_NAME = "preferences.compiler.name";

    /**
     * Compiler parameter Property.
     */
    public static final String PREFERENCES_COMPILER_PARAMS = "preferences.compiler.params";

    public static final String PREFERENCES_FORMATTER_INSTR_COL = "preferences.codeFormatter.instrCol";
    public static final String PREFERENCES_FORMATTER_EQUALS_COL = "preferences.codeFormatter.equalsCol";
    public static final String PREFERENCES_FORMATTER_VAR_COL = "preferences.codeFormatter.varCol";
    public static final String PREFERENCES_FORMATTER_ORIGIN_COL = "preferences.codeFormatter.originCol";
    
    public static final String PREFERENCES_FORMATTER_BRANCH_DIRECTIVE_COL = "preferences.codeFormatter.branchDirCol";
    
    public static final String PREFERENCES_FORMATTER_LINE_COMMENT_COL = "preferences.codeFormatter.lineComment.col";
    public static final String PREFERENCES_FORMATTER_SUFFIX_COMMENT_COL = "preferences.codeFormatter.sufficComment.col";
    
    public static final String PREFERENCES_FORMATTER_COMMA_SEP = "preferences.codeFormatter.commaSeparator";
    public static final String PREFERENCES_FORMATTER_EQUALS_SEP = "preferences.codeFormatter.equalsSeparator";

    /**
     * Debugger name Property.
     */
    public static final String PREFERENCES_DEBUGGER_NAME = "preferences.debugger.name";

    /**
     * Debugger parameter Property.
     */
    public static final String PREFERENCES_DEBUGGER_PARAMS = "preferences.debugger.params";

    public static final String PREFERENCES_C64U_HOST = "preferences.c64u.host";

    // Outline view preferences
    public static final String PREFERENCES_OUTLINE_LINK_WITH_EDITOR = "preferences.outline.linkWithEditor";
    public static final String PREFERENCES_OUTLINE_GROUPED = "preferences.outline.grouped";
    public static final String PREFERENCES_OUTLINE_SORTED = "preferences.outline.sorted";
    

    public static final String PREFERENCES_CONSOLE_REVEAL = "preferences.console.reveal";

    public static final String PREFERENCES_MEMORY_TEXT_MODE = "preferences.memory.textMode";
    
    // Partition names.

    /**
     * Name for the string partition.
     */
    public static final String PARTITION_STRING = "partition.string";

    /**
     * Name for the single line comment partition.
     */
    public static final String PARTITION_COMMENT_SINGLE = "partition.single";

    // Wizard constants.

    /**
     * Name for the multi line comment partition.
     */
    public static final ImageDescriptor WIZARD_NEW = Activator
            .getImageDescriptor("icons/wizards/newWizard.gif");

    // Launch

    public static final String LAUNCH_FILE = "launch.file";
    public static final String LAUNCH_LIST_FILE = "launch.listFile";
    public static final String LAUNCH_DEBUG_USE_VICE_MONITOR = "launch.debug.useViceMonitor";    
    public static final String LAUNCH_HOST = "launch.host";
    public static final String LAUNCH_ARGUMENTS = "launch.arguments";
    public static final String DEFAULT_LAUNCH_ARGUMENTS = """
            -autostartprgmode
            1
            -autostart
            """;
    public static final String LAUNCH_WORKING_DIRECTORY = "launch.working.directory";

    /**
     * Build output-directory.
     */
    public static final String DEFAULT_BUILD_DIRECTORY = "build";

    public static final String DEFAULT_SRC_DIRECTORY = "src";

    public static final String PROJECT_PREFS_COMPILER_KEY = "at.laplace.tmpxplugin.project.compiler";
    public static final String PROJECT_PREFS_SOURCE_DIR_KEY = "at.laplace.tmpxplugin.project.sourceDir";
    public static final String PROJECT_PREFS_INPUT_KEY = "at.laplace.tmpxplugin.project.input";
    public static final String PROJECT_PREFS_BUILD_DIRECTORY_KEY = "at.laplace.tmpxplugin.project.builddir";
    public static final String PROJECT_PREFS_OUTPUT_KEY = "at.laplace.tmpxplugin.project.output";
    public static final String PROJECT_PREFS_LIST_FILE_KEY = "at.laplace.tmpxplugin.project.list.file";
    public static final String PROJECT_PREFS_OPTIONS_KEY = "at.laplace.tmpxplugin.project.options";

    public static final String LINE_COMMENT_PREFIX = ";";

}
