package at.laplace.tmpxplugin.scanner;

public interface ITokenFactory<T> {
    void setBuilder(StringBuilder builder);
    /* end of scanner */
    T eos();
    T undefined();
    T whitespace();
    T comment();
    T string();
    T constant();
    T operator();
    T macroCall();
    T macroParameter();
    T directive(String kind);
    T instruction(String kind);
    T label();
    T templateVariable();
    // tmpx symbol file
    default T lineNumber() {
        throw new IllegalStateException("Not implemented");
    };
    default T address() {
        throw new IllegalStateException("Not implemented");
    };
    default T value() {
        throw new IllegalStateException("Not implemented");
    };
}
