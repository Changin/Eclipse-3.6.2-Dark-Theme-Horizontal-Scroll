/* IntelliJColors.cpp - C++ sample for the IntelliJ colours in the C/C++ editor (CDT) */
#include "config.h"
#include "../sdk/sdk_io.h"
#define MAX_ITEMS   64
#define SQUARE(x)   ((x) * (x))

namespace demo {
enum State { IDLE, RUNNING, STOPPED };
typedef unsigned int u32;
int g_total = 0;

/** A box that holds one value. @param T the type of the value */
template <typename T>
class Box {
public:
    Box(T value) : value_(value) {}
    T get() const { return value_; }
    static Box<T> make(T value) { created++; return Box<T>(value); }
    static int created;
private:
    T value_;
};
template <typename T> int Box<T>::created = 0;

static int add_item(u32 id, const char *name) {
    if (g_total >= MAX_ITEMS) {
        return -1;               // TODO: grow the buffer instead
    }
    sdk_print(name);
    g_total += SQUARE(id) + 0x1F;
    return g_total;
}
} // namespace demo

int main() {
    demo::State state = demo::RUNNING;
    demo::Box<double> box = demo::Box<double>::make(0.5);
    for (int i = 0; i < 3; i++) {
        demo::add_item(i, "item");
    }
#if 0
    sdk_print("disabled debug output\n");
#endif
    char sep = ',';
    sdk_flush();
    return state == demo::IDLE ? sep : (int) box.get();
}
