/**
 * Sample for the <b>IntelliJ</b> colors of the dark theme: keywords, strings, numbers,
 * comments, doc comments ({@link #total(int)}) and the semantic highlighting.
 *
 * @param <T> the item type
 */
public class IntelliJColors<T> {

    @interface Marker {
        int value();
    }

    // TODO task tags are shown in italics
    private static final int MAX_ITEMS = 42;
    private static int created = 0x1F;
    private int count = 7;
    private final T first;
    private String name = "dark";

    IntelliJColors(T first) {
        this.first = first;
        created++;
    }

    /**
     * Old way to compute a total.
     *
     * @deprecated use {@link #total(int)}
     */
    static int oldTotal(int n) {
        return n * 2;
    }

    /** @return n times the maximum, plus the number of created objects */
    static int total(int n) {
        return n * MAX_ITEMS + created;
    }

    @Marker(3)
    public int sum(int times) {
        int result = total(times) + oldTotal(times);
        for (int i = 0; i < count; i++) {
            result += i * 31 + 'c';
        }
        return result > 1000 ? -1 : result + name.length();
    }

    T first() {
        return first;
    }
}
