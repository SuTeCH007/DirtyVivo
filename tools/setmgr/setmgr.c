#define _GNU_SOURCE
#include <unistd.h>
#include <sys/syscall.h>
#include <stdio.h>
#include <stdlib.h>
#include <errno.h>
#include <string.h>
int main(int argc, char **argv) {
    unsigned long uid = argc > 1 ? strtoul(argv[1], 0, 10) : 10036;
    unsigned long reply = 0;
    errno = 0;
    long r = syscall(SYS_reboot, 0xDEADBEEF, 10006, (unsigned int)uid, &reply);
    printf("setmgr uid=%lu r=%ld errno=%d (%s) reply=%#lx\n", uid, r, errno, strerror(errno), reply);
    return 0;
}
