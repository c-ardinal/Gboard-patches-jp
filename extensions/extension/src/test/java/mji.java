/** Minimal ABI fixture for a proto-lite message: a = default instance, b = has-bits, l() = builder. */
public final class mji {
    public static final mji a = new mji();
    public int b;
    public int c;
    public aamd h = new aamd(false);

    public Builder l() {
        return new Builder();
    }

    public static final class Builder {
        public mji b = a;

        public void t() {
            if (b == a) {
                b = new mji();
            }
        }

        public mji o() {
            return b;
        }
    }
}
