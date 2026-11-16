#include <stdio.h>
#include <string.h>

/* wide.c - horizontal scroll test: several lines below are wider than the editor,
 * and the file is longer than one screen so vertical scrolling can be checked too. */
static const char *WIDE = "0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij0123456789abcdefghij";

static int checksum(const char *text, int seed, int multiplier, int modulus, int offset, int limit, int (*transform)(int value, int position, int seed))
{
    int sum = seed;
    int i;
    for (i = 0; text[i] != '\0' && i < limit; i++) {
        sum = (sum * multiplier + (transform != NULL ? transform(text[i], i, seed) : text[i]) + offset) % modulus; /* keep the line long enough to need horizontal scrolling */
    }
    return sum;
}

static int step01(int v) { return v + 1; }
static int step02(int v) { return v + 2; }
static int step03(int v) { return v + 3; }
static int step04(int v) { return v + 4; }
static int step05(int v) { return v + 5; }
static int step06(int v) { return v + 6; }
static int step07(int v) { return v + 7; }
static int step08(int v) { return v + 8; }
static int step09(int v) { return v + 9; }
static int step10(int v) { return v + 10; }
static int step11(int v) { return v + 11; }
static int step12(int v) { return v + 12; }
static int step13(int v) { return v + 13; }
static int step14(int v) { return v + 14; }
static int step15(int v) { return v + 15; }
static int step16(int v) { return v + 16; }
static int step17(int v) { return v + 17; }
static int step18(int v) { return v + 18; }
static int step19(int v) { return v + 19; }
static int step20(int v) { return v + 20; }
static int step21(int v) { return v + 21; }
static int step22(int v) { return v + 22; }
static int step23(int v) { return v + 23; }
static int step24(int v) { return v + 24; }
static int step25(int v) { return v + 25; }
static int step26(int v) { return v + 26; }
static int step27(int v) { return v + 27; }
static int step28(int v) { return v + 28; }
static int step29(int v) { return v + 29; }
static int step30(int v) { return v + 30; }
static int step31(int v) { return v + 31; }
static int step32(int v) { return v + 32; }
static int step33(int v) { return v + 33; }
static int step34(int v) { return v + 34; }
static int step35(int v) { return v + 35; }
static int step36(int v) { return v + 36; }
static int step37(int v) { return v + 37; }
static int step38(int v) { return v + 38; }
static int step39(int v) { return v + 39; }
static int step40(int v) { return v + 40; }

int main(void)
{
    int v = 0;
    v = step01(v); v = step02(v); v = step03(v); v = step04(v); v = step05(v);
    v = step06(v); v = step07(v); v = step08(v); v = step09(v); v = step10(v);
    v = step11(v); v = step12(v); v = step13(v); v = step14(v); v = step15(v);
    v = step16(v); v = step17(v); v = step18(v); v = step19(v); v = step20(v);
    v = step21(v); v = step22(v); v = step23(v); v = step24(v); v = step25(v);
    v = step26(v); v = step27(v); v = step28(v); v = step29(v); v = step30(v);
    v = step31(v); v = step32(v); v = step33(v); v = step34(v); v = step35(v);
    v = step36(v); v = step37(v); v = step38(v); v = step39(v); v = step40(v);
    printf("length=%d checksum=%d text=%s v=%d\n", (int) strlen(WIDE), checksum(WIDE, 7, 31, 1000003, 11, 4096, NULL), WIDE, v); /* the end of this line is off screen until you scroll right */
    return 0;
}
