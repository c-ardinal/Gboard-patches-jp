/** Minimal ABI fixture for a proto-lite message: a = default instance, b = has-bits, l() = builder. */
public final class miq {
    public static final miq a = new miq();
    public int b;
    public int c;
    public mji f;

    public Builder l() {
        return new Builder();
    }

    public static final class Builder {
        public miq b = a;

        public void t() {
            if (b == a) {
                b = new miq();
            }
        }

        public miq o() {
            return b;
        }
    }
}
