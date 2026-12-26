# tmpx-plugin

Eclipse plug-in for cross-assembling binaries for the Commodore 64 with Turbo Macro Pro (`tmpx`).

> Copyright (C) 2026 Michael Pfeiffer under the GNU General Public License (v2).
>
> Based on the project `kickass-plugin`, https://github.com/p-a/kickass-plugin  
> Copyright (C) 2012 P-a Backstrom under the GNU General Public License (v2).
>
> Based on the project `ASM Plugin`, http://sourceforge.net/projects/asmplugin  
> by Andy Reek, Daniel Mitte  
> Copyright (C) 2006 Andy Reek, Daniel Mitte under the GNU General Public License (v2).
>
> This program is free software; you can redistribute it and/or modify
> it under the terms of the GNU General Public License as published by
> the Free Software Foundation; either version 2 of the License, or
> (at your option) any later version.
>
> This program is distributed in the hope that it will be useful,
> but WITHOUT ANY WARRANTY; without even the implied warranty of
> MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
> GNU General Public License for more details.
>
> You should have received a copy of the GNU General Public License
> along with this program; if not, write to the Free Software
> Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.

## Features
* Syntax highlighting for 6502 opcodes and Turbo Macro Pro directives.
* Auto-completion of labels, macros, constants, include file names, bastext codes between `{` and `}` inside strings (e.g. `"{white}"`, `"{return}"`), and configurable templates.
* Configurable code formatting.
* Code folding.
* Outline support.
* Automatic building of source files.
* Launch support for VICE: run or debug your `.prg` in VICE with labels and breakpoints.
* Launch support for C64 Ultimate.
* New project wizard.
* New file wizard with templates.
* Project-wide symbol rename refactoring.

## Requirements
* [Turbo Macro Pro](https://turbo.style64.org/about-the-turbo-assembler-homepage) (`tmpx`) for cross-assembling source files.
* [VICE](http://vice-emu.sourceforge.net/) for running and debugging on an emulator.
* C64 Ultimate for running on hardware.

## Installation
Either download the ZIP file from [GitHub Downloads](https://github.com/laplace7/tmpx-plugin/releases), or clone the repository from GitHub, build it, and export it in Eclipse. Place the resulting JAR into the `dropins` directory of your Eclipse installation.

## Usage
Install the plug-in (see above) and create a new TMP Assembler project.

### Configuration

**Preferences**  
Go to **Window > Preferences > Turbo Macro Pro** for syntax coloring. There are two presets: one for the light theme (default) and one for the dark theme.
* _Assembler_: Specify the path to the `tmpx` executable file.
* _C64 Ultimate_: Set the host address of your C64 Ultimate.
* _Code Formatter_: Adapt code formatter settings.
* _Templates_: Change code templates.
* _VICE_: Specify the path to the VICE emulator (e.g., `x64`, `x64sc`, `x64.exe`, `x64sc.exe`) and command-line parameters.

**Project Properties**  
On the **TMP Assembler** property page, specify the main assembler file that gets cross-assembled into a `.prg` file. To see this page, add the **TMPx Project Nature** under **Project Natures**, or create a new project using the **Turbo Macro Pro Project** wizard.

The working directory is the directory where `tmpx` is executed; all `.include` paths in your code are relative to it. The `.prg` and `.lst` files are written to the output folder. In the VICE launch configuration, the output folder should be used as the working directory. When debugging in VICE, labels and breakpoints are only available if a `.lst` file has been generated.

### Write Code
Create `.asm`, `.inc`, `.sym`, or `.s` files. Saving a source file triggers assembly of the main assembler file.

### Comment / Uncomment Code
Comment or uncomment the selected lines of code.

### Format Code
Format the entire file or only the selected lines.

### Build Code
In a TMP project, builds start automatically after a file is saved. You can also trigger a manual build from the editor context menu—typically only needed if the TMPx builder is not configured in the project or has been disabled.

Errors are shown in the editor and the **Problems** view.

### Run and Debug Program in VICE
In **Project Explorer**, open the context menu on your `.prg` file and select **Run As** or **Debug As > C64 Program in VICE** to create a launch configuration (if one does not already exist) and start your program in VICE.

**Shortcuts**
* `Ctrl+F11` (`Cmd+F11` on macOS): Run the compiled binary in VICE.
* `Shift+Ctrl+F11` (`Shift+Cmd+F11` on macOS): Start VICE with breakpoints attached (debug mode).

### Debugging with Breakpoints in VICE Monitor
Check the **Use VICE monitor for debugging** checkbox in the launch configuration.
Labels starting with `breakpoint` trigger a break in VICE when launched in Debug mode (you can also pass custom command-line arguments to VICE). Only global labels are exported to VICE; labels inside `.block`/`.bend` and `.macro`/`.endm` are local and are not exported to avoid name clashes. Labels starting with `breakpoint` are always exported—make sure each one has a unique name.

### Integrated Debugging
Uncheck the **Use VICE monitor for debugging** checkbox in the launch configuration.
Double-click the left ruler of the editor to set or clear a breakpoint.
Step into, out of, or over a subroutine or macro, and resume execution.
Inspect memory in the **Memory** view, registers in the **Variables** and **Registers** views, and expression values in the **Expressions** view.
Hover over a label in the editor to display its address.


### Run Program on C64 Ultimate
In **Project Explorer**, open the context menu on your `.prg` file and select **Run As > C64U Program** to create a launch configuration (if one does not already exist) that sends and starts your program on your C64 Ultimate.

## Known Bugs
Many. Pull requests are welcome.

## Disclaimer
This project is not operated by, sponsored by, endorsed by, or affiliated with either Turbo Macro Pro Cross Assembler or VICE in any way.

## Example Projects

See [`examples`](/examples) folder:
- [`multiply`](/examples/multiply) multi file project. Multiply two max 10 digits numbers.
- [`sid-visualizer`](/examples/sid-visualizer) single file project. Configure, play and draw SID VOICE 3.

## Screenshots

### Editor

![Editor Perspective](/images/editor.png)

### Debug

![Debugging](/images/debug.png)
