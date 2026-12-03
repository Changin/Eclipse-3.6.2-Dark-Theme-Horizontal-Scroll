/* Test file for eclip.members: the headers below are NOT on this machine,
 * so CDT cannot resolve any struct here. obj.field and p->field must still
 * be coloured, calls p->func(x) must not, and nothing inside comments. */
#include <app/order_types.h>
#include "net/session.h"

#define MAX_ITEMS 64
#define RETRY_COUNT 3
#define DEFAULT_MODE MODE_FAST

/* ALL_CAPS types (plain) next to ALL_CAPS macros (olive) */
static ORDER_REQ g_last_req;
static const SESSION *g_sess;

static int total(void *p, int count)
{
    SESSION *s = (SESSION *)p;
    return s->open_count + MAX_ITEMS * count + sizeof(ORDER_ITEM);
}

static int process(ORDER_REQ *req, SESSION *sess)
{
    int i;
    double rate = 1.5e-3 + .25;

    if (req->item_count > MAX_ITEMS) {
        sess->last_error = ERR_TOO_MANY;
        return RC_FAIL;
    }

    for (i = 0; i < req->item_count; i++) {
        ORDER_ITEM *item = &req->items[i];

        if (item->qty <= 0 || item->price.amount < 0) {
            log_write(sess->logger, "bad item %d", i);   /* p->x in a comment */
            continue;
        }
        item->price.amount = item->price.amount * (1.0 - rate);
        sess->ops->send(sess, item, sizeof(*item));
    }

    while (sess->retry < RETRY_COUNT && !sess->connected) {
        sess->retry++;
        reconnect(sess);
    }

    if (req->hdr.flags & FLAG_URGENT) {
        notify(req->hdr.user_id, "urgent: a.b->c");
    }
    return sess->status.code == RC_OK ? 0 : -1;
}
