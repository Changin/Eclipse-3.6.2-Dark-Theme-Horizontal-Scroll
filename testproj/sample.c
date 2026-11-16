/*
 * sample.c - preview for the Eclip Dark theme with CDT (C syntax).
 * Covers keywords, types, strings, numbers, comments, macros and #if 0.
 */
#include <stdio.h>
#include "config.h"

#define MAX_ITEMS   64
#define SQUARE(x)   ((x) * (x))

typedef enum { STATE_IDLE, STATE_RUN, STATE_STOP } state_t;

typedef struct {
    int id;
    const char *name;
    double ratio;
} item_t;

static int g_count = 0;          /* global counter */

static int add_item(item_t *items, int id, const char *name)
{
    if (g_count >= MAX_ITEMS) {
        return -1;               // TODO: grow the buffer instead
    }
    items[g_count].id = id;
    items[g_count].name = name;
    items[g_count].ratio = 0.5f * SQUARE(id);
    return g_count++;
}

int main(int argc, char *argv[])
{
    item_t items[MAX_ITEMS];
    state_t state = STATE_RUN;
    unsigned int mask = 0xFFu;
    char sep = ',';

    for (int i = 0; i < 3; i++) {
        add_item(items, i, "item");
    }
#if 0
    printf("disabled debug output\n");
#endif
    switch (state) {
    case STATE_RUN:
        printf("count=%d mask=%u sep=%c\n", g_count, mask, sep);
        break;
    default:
        break;
    }
    return 0;
}
