package at.laplace.tmpxplugin.ui.debug;

public class ExpressionParser {
    public static Integer valueOf(String expression) throws NumberFormatException {
        var n = expression.trim();
        if (n.startsWith("0x") || n.startsWith("0X")) {
            return Integer.valueOf(n.substring(2), 16);                
        }
        if (n.startsWith("$")) {
            return Integer.valueOf(n.substring(1), 16);
        }
        if (n.startsWith("%")) {
            return Integer.valueOf(n.substring(1), 2);
        }
        return Integer.valueOf(n);
    }
}
