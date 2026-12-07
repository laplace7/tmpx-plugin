# tmpx-plugin
 
Eclipse plugin for convenient Turbo Macro Pro Cross Assembling binaries for the Commodore 64

    Based on the project kickass-plugin, https://github.com/p-a/kickass-plugin
    Copyright (C) 2012 P-a Backstrom under General Public License (v2).
   
    Based on the project ASM Plugin, http://sourceforge.net/projects/asmplugin
    by Andy Reek, Daniel Mitte
    Copyright (C) 2006 Andy Reek, Daniel Mitte under General Public License (v2).

    This program is free software; you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation; either version 2 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program; if not, write to the Free Software
    Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA  02110-1301  USA

## Features
* Syntax-highlighting of 6502-opcodes and Turbo Macro Pro directives.
* Auto-completion of labels, macros, constants, configurable templates.
* Configurable code formatting.
* Code folding.
* Outline support
* Automatic building of source-files
* Launch support in VICE. Run/Debug your .prg in VICE with labels and breakpoints.
* Launch support in C64 Ultimate.
* New project wizard
* New file wizard with templates


## Requirements
* For build support you will need the latest version of the Kick Assembler jar. [Turbo Macro Pro](https://turbo.style64.org/about-the-turbo-assembler-homepage)
* VICE for running/debugging [VICE](http://vice-emu.sourceforge.net/)
* C64U for running on hardware

## Installation
Either download the zip-file from github [Downloads](https://github.com/laplace7/tmpx-plugin/downloads)
Or clone the project from Github, and build and export in Eclipse.
The resulting jar goes into the `dropins`-directory in your Eclipse install.

## Usage
Install plugin (see above). Create new TMP Assembler project.

### Configuration

**Preferences**
Go to _Preferences_ > _Turbo Macro Pro_ for syntax coloring. 
There are two presets one for the light theme (= default) and one for the dark theme.   
- _Assembler_: Specify the path to the tmpx executable file.
- _C64 Ultimate_: Set the host address of C64 Ultimate.
- _Code Formatter: Adapt code formatter settings.
- _Templates_: Change code templates.
- _VICE_: Specify path to VICE emulator (e.g. x64, x64cs, x64.exe, x64cs.exe) and parameters.

**Project Properties**
On the page _TMP Assembler_ you specify the main assembler file, that gets cross assembled into a .prg-file.  
To see this page, add the _TMPx Project Nature_ to _Project Natures_, or create a new project using the _Turbo Macro Project Project_ wizard.  
The working directory is the directory where tmpx gets executed. All `.include`-paths in your code are relative to it.  
In the output folder the .prg-file and .lst-file are written into. In the VICE launch configuration, the output folder should be the working directory.  
If the .lst-file is empty, no file will be generated!  
However if you Debug the VICE launch configuration, the labels and breakpoints are only available, if a .lst-file has been generated!

### Write code
Create `.asm`, `.inc`, `.sym`, `.s` files.  
After a source file has been saved, the main assembler file gets assembled.

### Comment/Uncomment Code

Comment or uncomment the selected code lines.

### Format Code

Format entire code or the selected lines only.

### Build Code

In a TMP project the build starts automatically after a file has been saved.  
A manual build can be triggered from the editor context menu. This should be required only if the TMPx builder has not been configured in the project, or has been disabled.

Errors are shown in the editor and problems view.

### Run and Debug Program in VICE

Select your .prg-file in Project Explorer on the context menu, select `Run As` or `Debug As` > `C64 Program in VICE` to create a launch configuration, if it does not exist yet, that start your program in VICE.

**Shortcuts**
CTRL-F11 (CMD-F11) runs the compiled binary in VICE.  
Shift-CTRL-F11 starts VICE with breakpoints attached (debug-mode).

### Debugging with breakpoints
Labels starting with `breakpoint` will trigger a break in VICE if launched as Debug.
Of course there is always the option to provide your own scheme since you can specify command line arguments to VICE. 
Only global labels are exported to VICE. Labels between `.block` and `.bend`, and `.macro` and `.endm` are local labels, 
which are not exported, to avoid name clashes.  
Labels that start with `breakpoint` are always exported. Please ensure to use unique names for them!

### Run Program on C64 Ultimate

Select your .prg-file in Project Explorer on the context menu, select `Run As` > `C64U Program` to create launch configuration, if it does not exist yet, that sends and starts your program on your C64 Ultimate. 

## Known bugs
Many. Will accept pull requests.

## Disclaimer
Please note that this project is not operated by, sponsored by, endorsed by, or affiliated with neither Turbo Macro Pro Cross Assembler nor VICE in any way.

  
