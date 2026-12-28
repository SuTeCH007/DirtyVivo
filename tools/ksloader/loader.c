#define _GNU_SOURCE
#include <stdio.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <fcntl.h>
#include <unistd.h>
#include <errno.h>
#include <sys/syscall.h>
#include <sys/stat.h>
#ifdef X300_BUILD
#include "ksyms_x300.h"
#elif defined(X500_BUILD)
#include "ksyms_x500.h"
#else
#include "ksyms_gen.h"
#endif

typedef struct { unsigned char e_ident[16]; uint16_t e_type, e_machine; uint32_t e_version; uint64_t e_entry, e_phoff, e_shoff; uint32_t e_flags; uint16_t e_ehsize, e_phentsize, e_phnum, e_shentsize, e_shnum, e_shstrndx; } Ehdr;
typedef struct { uint32_t sh_name, sh_type; uint64_t sh_flags, sh_addr, sh_offset, sh_size; uint32_t sh_link, sh_info; uint64_t sh_addralign, sh_entsize; } Shdr;
typedef struct { uint32_t st_name; unsigned char st_info, st_other; uint16_t st_shndx; uint64_t st_value, st_size; } Sym;

static const struct ksym_ent *g_tab;
static size_t g_tab_len;

static int detect_old_profile(void) {
  FILE *f = fopen("/proc/sys/kernel/osrelease", "r");
  if (!f) return 0;
  char rel[256] = "";
  if (fgets(rel, sizeof(rel), f)) {}
  fclose(f);
  return strstr(rel, "g94150e51ff28") != NULL;
}

static void select_profile(void) {
  const char *l = getenv("KSU_LKM");
  int ksu = l && *l && (!strcmp(l, "ksu") || !strcmp(l, "official") || !strcmp(l, "kernelsu"));
#ifdef X300_BUILD
  if (ksu) {
    g_tab = g_ksyms_ksu_x300;
    g_tab_len = G_KSYMS_KSU_X300_LEN;
  } else {
    g_tab = g_ksyms_next_x300;
    g_tab_len = G_KSYMS_NEXT_X300_LEN;
  }
  printf("[loader] lkm=%s profile=x300pro symbols=%zu\n", ksu ? "ksu" : "next", g_tab_len);
#elif defined(X500_BUILD)
  if (ksu) {
    g_tab = g_ksyms_ksu_x500;
    g_tab_len = G_KSYMS_KSU_X500_LEN;
  } else {
    g_tab = g_ksyms_next_x500;
    g_tab_len = G_KSYMS_NEXT_X500_LEN;
  }
  printf("[loader] lkm=%s profile=x500promax symbols=%zu\n", ksu ? "ksu" : "next", g_tab_len);
#else
  const char *p = getenv("KPROFILE");
  int old = 0;
  if (p && *p) old = (!strcmp(p, "old") || !strcmp(p, "17.2.11.3") || !strcmp(p, "16.1.18.6"));
  else old = detect_old_profile();
  if (ksu) {
    g_tab = old ? g_ksyms_ksu_old : g_ksyms_ksu_new;
    g_tab_len = old ? G_KSYMS_KSU_OLD_LEN : G_KSYMS_KSU_NEW_LEN;
  } else {
    g_tab = old ? g_ksyms_next_old : g_ksyms_next_new;
    g_tab_len = old ? G_KSYMS_NEXT_OLD_LEN : G_KSYMS_NEXT_NEW_LEN;
  }
  printf("[loader] lkm=%s profile=%s symbols=%zu\n", ksu ? "ksu" : "next", old ? "old" : "new", g_tab_len);
#endif
}

static unsigned long long lookup(const char *n) {
  for (size_t i = 0; i < g_tab_len; i++)
    if (!strcmp(g_tab[i].name, n)) return g_tab[i].addr;
  return 0;
}

static int patch_vermagic(unsigned char *buf, size_t sz) {
  const char *vm = getenv("VERMAGIC");
  if (!vm || !*vm) return 0;
  const char *tag = "vermagic=";
  size_t taglen = strlen(tag);
  size_t want = strlen(vm);
  int patched = 0;
  /* kernelsu.ko keeps the original .modinfo bytes too; the section header points to the
   * patched copy appended at EOF. Replace every occurrence whose length matches the target
   * release string (both supported releases are 47 bytes). */
  for (size_t i = 0; i + taglen < sz; i++) {
    if (memcmp(buf + i, tag, taglen)) continue;
    char *dst = (char *)buf + i + taglen;
    size_t oldlen = strnlen(dst, sz - (i + taglen));
    static const char suffix[] = " SMP preempt mod_unload modversions aarch64";
    size_t suflen = sizeof(suffix) - 1;
    if (oldlen == want || (oldlen == want + suflen && !memcmp(dst + want, suffix, suflen))) {
      memcpy(dst, vm, want);
      patched++;
      i += taglen + oldlen - 1;
    } else {
      i += taglen - 1;
    }
  }
  if (!patched) {
    fprintf(stderr, "[loader] no vermagic entry of length %zu found\n", want);
    return -1;
  }
  printf("[loader] vermagic=%s (patched %d)\n", vm, patched);
  return 0;
}

int main(int argc, char **argv) {
  if (argc < 2) { fprintf(stderr, "usage: %s <ko> [params]\n", argv[0]); return 1; }
  unsigned long long slide = 0;
  const char *envslide = getenv("KSSLIDE");
  if (envslide && *envslide) {
    slide = strtoull(envslide, NULL, 16);
  } else {
    FILE *sf = fopen("/data/local/tmp/kslide", "r");
    if (!sf) { perror("open kslide"); return 1; }
    if (fscanf(sf, "%llx", &slide) != 1) { fprintf(stderr, "bad kslide\n"); return 1; }
    fclose(sf);
  }
  printf("[loader] slide=%#llx\n", slide);

  int fd = open(argv[1], O_RDONLY);
  if (fd < 0) { perror("open ko"); return 1; }
  struct stat st; fstat(fd, &st);
  size_t sz = st.st_size;
  unsigned char *buf = NULL;
  if (posix_memalign((void **)&buf, 4096, sz + 4096)) return 1;
  ssize_t rd = read(fd, buf, sz);
  close(fd);
  if (rd != (ssize_t)sz) { fprintf(stderr, "short read %zd\n", rd); return 1; }
  select_profile();
  if (patch_vermagic(buf, sz) != 0) return 1;

  Ehdr *eh = (Ehdr *)buf;
  if (memcmp(eh->e_ident, "\x7f""ELF", 4) || eh->e_ident[4] != 2 || eh->e_ident[5] != 1 || eh->e_machine != 183) {
    fprintf(stderr, "not arm64 ELF64 LE\n"); return 1;
  }
  Shdr *sh = (Shdr *)(buf + eh->e_shoff);
  int resolved = 0, unresolved = 0;
  for (int i = 0; i < eh->e_shnum; i++) {
    if (sh[i].sh_type != 2 /* SHT_SYMTAB */) continue;
    Sym *sym = (Sym *)(buf + sh[i].sh_offset);
    size_t cnt = sh[i].sh_size / sizeof(Sym);
    char *str = (char *)(buf + sh[sh[i].sh_link].sh_offset);
    for (size_t k = 0; k < cnt; k++) {
      if (sym[k].st_shndx != 0) continue;
      const char *n = str + sym[k].st_name;
      if (!n[0]) continue;
      unsigned long long a = lookup(n);
      if (a) {
        sym[k].st_value = a + slide;
        sym[k].st_shndx = 0xfff1; /* SHN_ABS */
        resolved++;
      } else {
        unresolved++;
      }
    }
  }
  printf("[loader] resolved=%d left-for-kernel=%d\n", resolved, unresolved);

  const char *params = argc > 2 ? argv[2] : "allow_shell=1";
  errno = 0;
  long r = syscall(SYS_init_module, buf, sz, params);
  printf("[loader] init_module=%ld errno=%d (%s)\n", r, errno, strerror(errno));
  if (r == 0) {
    char ctx[128] = "";
    FILE *cf = fopen("/proc/self/attr/current", "r");
    if (cf) { if (fgets(ctx, sizeof(ctx), cf)) {} fclose(cf); }
    for (char *p = ctx; *p; p++) if (*p == '\n') *p = 0;
    printf("[loader] SUCCESS uid=%d euid=%d context=%s\n", getuid(), geteuid(), ctx);
  }
  return r == 0 ? 0 : 1;
}
