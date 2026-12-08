/** Minimal ABI fixture for a proto-lite message: a = default instance, b = has-bits, l() = builder. */
public final class mjh {
    public static final mjh a = new mjh();
    public int b;
    public String c;
    public double d;

    public Builder l() {
        return new Builder();
    }

    public static final class Builder {
        public mjh b = a;

        public void t() {
            if (b == a) {
                b = new mjh();
            }
        }

        public mjh o() {
            return b;
        }
    }
}
