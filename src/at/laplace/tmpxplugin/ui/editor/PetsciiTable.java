package at.laplace.tmpxplugin.ui.editor;

import java.util.Arrays;

// PETSCII names (Bastext, Tok64, petcat)
public class PetsciiTable {
    private static String RAW_DATA[] = {
            // Extra names:
            "null", 
            "arrow up", "pound", "return",
            // Data extract from tmpx binary using objdump:
            "ct a", "ct b", "stop", "ct d", "white", "ct f", "ct g",
            "disable sh cm", "enable sh cm", "ct j", "ct k", "ct l",
            "lower case", "ct o", "ct p", "down", "rvs on", "home", "del",
            "ct u", "ct v", "ct w", "ct x", "ct y", "ct z", "right",
            // "!", "#", "%", ","
            "arrow left",
            // "096", "097", "098", "099", "100", "101", "102",
            // "103", "104", "105", "106", "107", "108", "109", "110", "111",
            // "112", "113", "114", "115", "116", "117", "118", "119", "120",
            // "121", "122", "123", "124", "125", "126", "127",
            "orange", 
            // "130",
            "run", 
            // "132",
            "f1", "f3", "f5", "f7", "f2", "f4", "f6", "f8", "sh return",
            "upper case",
            // "143",
            "black", "rvs off", "clr", "inst", "brown", "light red",
            "dark gray", "medium gray", "light green", "light blue",
            "light gray", "sh space", "cm k", "cm i", "cm t", "cm @", "cm g",
            "cm +", "cm m", "cm pound", "sh pound", "cm n", "cm q", "cm d",
            "cm z", "cm s", "cm p", "cm a", "cm e", "cm r", "cm w", "cm h",
            "cm j", "cm l", "cm y", "cm u", "cm o", "sh @", "cm f", "cm c",
            "cm x", "cm v", "cm b", "sh asterisk",
            // "A", "B", "C", "E", "F", "G", "J", "K", "N", "O", "Q", "T", "U",
            // "V", "W", "X", "Y", "Z",
            "sh +", "cm -", "sh -", "sh arrow up", "cm asterisk",
            // "224", "225", "226", "227", "228", "229", "230", "231", "232",
            // "233", "234", "235", "236", "237", "238", "239", "240", "241",
            // "242", "243", "244", "245", "246", "247", "248", "249", "250",
            // "251", "252", "253", "254",
            "pi", "bell", "ct h", "tab", "line feed", "enable sh cm 128",
            "disable sh cm 128", "tab toggle", "esc", "underline", "flash on",
            "underline off", "flash off", "c:01", "c:02", "c:05", "c:06",
            "c:08", "c:00", "c:09", "c:0a", "c:0b", "c:0c", "c:0d", "c:0e",
            "c:0f", "c:04", "c:07", "c:03", "wht", "orng", "blk", "brn",
            "l red", "m gry", "l grn", "l blu", "l gry", "pur", "yel", "cyn",
            "l green", "l blue", "l gray", "l grey", "lt red", "dk gry",
            "md gry", "lt grn", "lt blu", "lt gry", "dk gray", "md gray",
            "lt green", "lt blue", "lt gray", "dk grey", "md grey", "lt grey",
            "dark grey", "medium grey", "light grey", "dark red", "dark green",
            "dark blue", "dark purple", "dark yellow", "dark cyan",
            "light purple", "light yellow", "light cyan", "ct c", "ct i",
            "ct n", "reverse on", "delete", "reverse off", "clear", "pink",
            "ctrl-a", "ctrl-b", "ctrl-d", "ctrl-f", "ctrl-g", "dish", "ensh",
            "ctrl-k", "ctrl-l", "swlc", "ctrl-o", "ctrl-p", "rvon", "ctrl-u",
            "ctrl-v", "ctrl-w", "ctrl-x", "ctrl-y", "ctrl-z", "rght", "sret",
            "swuc", "rvof", "lred", "gry1", "gry2", "lgrn", "lblu", "gry3",
            "up/lo lock on", "up/lo lock off", "shift return", "grey1", "grey2",
            "grey3", "shift-space", "cbm-k", "cbm-i", "cbm-t", "cbm-@", "cbm-g",
            "cbm-+", "cbm-m", "cbm-pound", "shift-pound", "cbm-n", "cbm-q",
            "cbm-d", "cbm-z", "cbm-s", "cbm-p", "cbm-a", "cbm-e", "cbm-r",
            "cbm-w", "cbm-h", "cbm-j", "cbm-l", "cbm-y", "cbm-u", "cbm-o",
            "shift-@", "cbm-f", "cbm-c", "cbm-x", "cbm-v", "cbm-b", "shift-*",
            "shift-a", "shift-b", "shift-c", "shift-d", "shift-e", "shift-f",
            "shift-g", "shift-h", "shift-i", "shift-j", "shift-k", "shift-l",
            "shift-m", "shift-n", "shift-o", "shift-p", "shift-q", "shift-r",
            "shift-s", "shift-t", "shift-u", "shift-v", "shift-w", "shift-x",
            "shift-y", "shift-z", "shift-+", "cbm--", "shift--", "shift-^",
            "cbm-*" };

    public static String[] DATA = sort(RAW_DATA);

    private static String[] sort(String[] data) {
        var sorted = new String[data.length];
        System.arraycopy(data, 0, sorted, 0, data.length);
        Arrays.sort(sorted, String::compareToIgnoreCase);
        return sorted;
    }
}
