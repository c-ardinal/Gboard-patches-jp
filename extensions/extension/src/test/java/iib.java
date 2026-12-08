/** Minimal ABI fixture for the Japanese IME renderer: a() = current composing text. */
public final class iib {
    public String composing = "";

    public String a() {
        return composing;
    }
}
