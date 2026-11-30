/* Describe.cpp - the hovers ("function descriptions") of the C/C++ editor */
#include "../sdk/sdk_io.h"
#define CLAMP(v, lo, hi)  ((v) < (lo) ? (lo) : (v) > (hi) ? (hi) : (v))

/**
 * Adds two values.
 * 두 값을 더해서 돌려준다.
 * @param a the first value
 * @param b the second value
 * @return a + b
 */
static int add(int a, int b) {
    return a + b;  // TODO: check for overflow
}

class Counter {
public:
    /** Creates a counter that starts at zero. */
    static Counter create() { return Counter(); }
    int next() { return ++count_; }
private:
    int count_;
};

int main() {
    Counter c = Counter::create();
    int total = add(c.next(), 2);
    sdk_print("total");
    return CLAMP(total, 0, 10);
}
