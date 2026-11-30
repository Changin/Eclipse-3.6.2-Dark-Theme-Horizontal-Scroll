/*
 * sdk_io.h - stands in for a header of an external SDK (as stdio.h would be): the test copies
 * it next to the test project, outside every project of the workspace, so CDT treats
 * sdk_print and sdk_flush as "external SDK" functions.
 */
#ifndef SDK_IO_H
#define SDK_IO_H
void sdk_print(const char *text);
void sdk_flush(void);
#endif
