/*
 * roprotect - mark boot-critical block partitions read-only for the current
 * boot (BLKROSET). Inspired by DFRoot's bootstrap.c set_partitions_ro().
 * Resets on reboot; safe to run on every root.
 */
#include <dirent.h>
#include <fcntl.h>
#include <linux/fs.h>
#include <stdio.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/stat.h>
#include <unistd.h>

static int should_ro(const char *name) {
    size_t len = strlen(name);
    if (!strcmp(name, "super") || !strcmp(name, "misc") || !strcmp(name, "steady"))
        return 1;
    if (len >= 2 && name[len - 2] == '_' &&
        (name[len - 1] == 'a' || name[len - 1] == 'b'))
        return 1;
    return 0;
}

int main(void) {
    DIR *dir = opendir("/dev/block/by-name");
    if (!dir) {
        printf("RO: /dev/block/by-name not found\n");
        return 1;
    }
    int ok = 0, failed = 0;
    struct dirent *ent;
    while ((ent = readdir(dir))) {
        if (!should_ro(ent->d_name))
            continue;
        char path[128];
        snprintf(path, sizeof(path), "/dev/block/by-name/%s", ent->d_name);
        int fd = open(path, O_RDONLY | O_CLOEXEC);
        if (fd < 0) {
            failed++;
            continue;
        }
        struct stat st;
        if (fstat(fd, &st) == 0 && S_ISBLK(st.st_mode)) {
            int on = 1;
            if (ioctl(fd, BLKROSET, &on) == 0)
                ok++;
            else
                failed++;
        }
        close(fd);
    }
    closedir(dir);
    printf("RO: protected=%d failed=%d\n", ok, failed);
    return 0;
}
