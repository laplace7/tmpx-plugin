package at.laplace.tmpxplugin.ui.debug;

public enum TextMode {
    ASCII("ASCII"),
    SCREEN_CODE("Screen Code (Subset)");

    private final String label;

    TextMode(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
    
    public char decode(int raw) {
        if (this == TextMode.ASCII) {
            return (raw >= 32 && raw < 0x7F) ? (char)raw : '.';
        }
        return screenToAscii(raw & 0x7f);
    }

    static char screenToAscii(int screen) {
        if (1 <= screen && screen <= 26) {
            return (char) ('a' + (screen - 1));
        }
        if (48 <= screen && screen <= 57) {
            return (char) ('0' + (screen - 48));
        }
        if (65 <= screen && screen <= 90) {
            return (char) ('A' + (screen - 65));
        }
        return switch (screen) {
        case 0 -> '@';
        case 27 -> '[';
        case 28 -> '£';
        case 29 -> ']';
        case 30 -> '^';
        case 31 -> '_';
        case 32 -> ' ';
        case 33 -> '!';
        case 34 -> '"';
        case 35 -> '#';
        case 36 -> '$';
        case 37 -> '%';
        case 38 -> '&';
        case 39 -> '\'';
        case 40 -> '(';
        case 41 -> ')';
        case 42 -> '*';
        case 43 -> '+';
        case 44 -> ',';
        case 45 -> '-';
        case 46 -> '.';
        case 47 -> '/';
        case 58 -> ':';
        case 59 -> ';';
        case 60 -> '<';
        case 61 -> '=';
        case 62 -> '>';
        case 63 -> '?';
        default -> '.';
        };
    }
}