// PTY 辅助：在 Android 上打开真正的伪终端，不依赖 script / busybox。
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <fcntl.h>
#include <unistd.h>
#include <errno.h>
#include <termios.h>
#include <sys/ioctl.h>

// 打开一对 ptmx/pts，返回主端 fd，从端路径写进 ptsName。
static int openPty(char *ptsName, size_t nameLen) {
    int master = open("/dev/ptmx", O_RDWR | O_NOCTTY);
    if (master < 0) return -1;
    if (grantpt(master) != 0) { close(master); return -1; }
    if (unlockpt(master) != 0) { close(master); return -1; }
    const char *name = ptsname(master);
    if (name == NULL) { close(master); return -1; }
    strncpy(ptsName, name, nameLen - 1);
    ptsName[nameLen - 1] = '\0';
    return master;
}

JNIEXPORT jint JNICALL
Java_com_chengji_rootsuite_core_shell_PtyNative_openPty(JNIEnv *env, jobject thiz, jbyteArray outName) {
    char name[256];
    int master = openPty(name, sizeof(name));
    if (master < 0) return -1;
    jsize len = (jsize) strlen(name);
    (*env)->SetByteArrayRegion(env, outName, 0, len, (const jbyte *) name);
    return master;
}

JNIEXPORT jint JNICALL
Java_com_chengji_rootsuite_core_shell_PtyNative_setWindowSize(JNIEnv *env, jobject thiz, jint fd, jint cols, jint rows) {
    struct winsize ws;
    ws.ws_col = (unsigned short) cols;
    ws.ws_row = (unsigned short) rows;
    ws.ws_xpixel = 0;
    ws.ws_ypixel = 0;
    return ioctl(fd, TIOCSWINSZ, &ws);
}

JNIEXPORT jint JNICALL
Java_com_chengji_rootsuite_core_shell_PtyNative_setRawMode(JNIEnv *env, jobject thiz, jint fd) {
    struct termios tio;
    if (tcgetattr(fd, &tio) != 0) return -1;
    cfmakeraw(&tio);
    return tcsetattr(fd, TCSANOW, &tio);
}

JNIEXPORT jint JNICALL
Java_com_chengji_rootsuite_core_shell_PtyNative_closeFd(JNIEnv *env, jobject thiz, jint fd) {
    return close(fd);
}
