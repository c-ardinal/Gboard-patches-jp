/** Minimal ABI fixture for a proto-lite repeated field (c = isModifiable). */
public final class aamd extends java.util.ArrayList<Object> {
    private final boolean modifiable;

    public aamd(boolean modifiable) {
        this.modifiable = modifiable;
    }

    public boolean c() {
        return modifiable;
    }
}
