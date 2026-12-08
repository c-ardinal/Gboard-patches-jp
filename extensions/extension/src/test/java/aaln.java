/** Minimal ABI fixture for the generated proto parser lookup. */
public final class aaln {
    public static aamx H(Class<?> type) {
        return (bytes, registry) -> {
            if (registry == null) throw new IllegalArgumentException("Missing registry");
            return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        };
    }

    /** Mutable copy of a repeated proto field, as GeneratedMessageLite.mutableCopy. */
    public static aamd E(aamd list) {
        aamd copy = new aamd(true);
        copy.addAll(list);
        return copy;
    }
}
