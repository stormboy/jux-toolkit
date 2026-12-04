/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 *
 * Jux Toolkit is dual-licensed:
 *   - AGPL-3.0 for open-source use (see LICENSE)
 *   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
 *
 * Unless you have a commercial license, you must comply with the AGPL-3.0.
 */

/**
 * Jux Native Launcher
 *
 * Solves a critical WebView2 issue on Windows: the JVM's main thread is the OS
 * process main thread, and WebView2's async COM initialization deadlocks when
 * called from that thread. By spawning the JVM on a separate thread, WebView2
 * creation works correctly.
 *
 * On macOS this also solves the AppKit requirement that UI operations run on
 * the OS process main thread — a future version will run the event loop here.
 *
 * Strategy:
 *   - OS main thread: waits for the JVM thread to finish
 *   - Spawned thread: creates the JVM, calls the user's main() which triggers
 *     Application.launch(). All window/webview creation happens here safely.
 *
 * Usage:
 *   jux-launcher <classpath> <main-class> [args...]
 *
 * Example:
 *   jux-launcher "lib/demo.jar;lib/jux-ui.jar;..." "xss.it.demo.DashboardApp"
 */

#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#ifdef _WIN32
#include <windows.h>
#else
#include <pthread.h>
#endif

/**
 * Arguments passed to the JVM thread.
 */
typedef struct {
    int    argc;
    char** argv;
    char*  main_class;
    char*  classpath;
} LaunchArgs;

/**
 * JVM thread entry point.
 *
 * Creates the JVM, locates the user's main class, and invokes its main(String[]).
 * This runs on a spawned thread — NOT the OS main thread — so WebView2 async
 * COM initialization completes correctly.
 */
static
#ifdef _WIN32
DWORD WINAPI
#else
void*
#endif
java_main(void* arg) {
    LaunchArgs* args = (LaunchArgs*)arg;

    JavaVMInitArgs vm_args;
    JavaVMOption options[4];
    int opt_count = 0;

    /* Classpath */
    char cp_opt[8192];
    snprintf(cp_opt, sizeof(cp_opt), "-Djava.class.path=%s", args->classpath);
    options[opt_count++].optionString = cp_opt;

    /* Enable native access for all unnamed modules (classpath JARs) */
    options[opt_count++].optionString = "--enable-native-access=ALL-UNNAMED";

    /* Enable preview features (Java 25) */
    options[opt_count++].optionString = "--enable-preview";

    /* Mark that we are running under the native launcher */
    options[opt_count++].optionString = "-Djux.launched=true";

    vm_args.version = JNI_VERSION_21;
    vm_args.nOptions = opt_count;
    vm_args.options = options;
    vm_args.ignoreUnrecognized = JNI_FALSE;

    JavaVM* jvm;
    JNIEnv* env;
    jint rc = JNI_CreateJavaVM(&jvm, (void**)&env, &vm_args);
    if (rc != JNI_OK) {
        fprintf(stderr, "[jux-launcher] JNI_CreateJavaVM failed: %d\n", rc);
#ifdef _WIN32
        return 1;
#else
        return (void*)1;
#endif
    }

    /* Convert com.example.App to com/example/App for JNI */
    char jni_class[1024];
    strncpy(jni_class, args->main_class, sizeof(jni_class) - 1);
    jni_class[sizeof(jni_class) - 1] = '\0';
    for (char* p = jni_class; *p; p++) {
        if (*p == '.') *p = '/';
    }

    jclass cls = (*env)->FindClass(env, jni_class);
    if (cls == NULL) {
        fprintf(stderr, "[jux-launcher] Class not found: %s\n", args->main_class);
        (*env)->ExceptionDescribe(env);
        (*jvm)->DestroyJavaVM(jvm);
#ifdef _WIN32
        return 1;
#else
        return (void*)1;
#endif
    }

    jmethodID main_method = (*env)->GetStaticMethodID(env, cls, "main", "([Ljava/lang/String;)V");
    if (main_method == NULL) {
        fprintf(stderr, "[jux-launcher] main(String[]) not found in %s\n", args->main_class);
        (*env)->ExceptionDescribe(env);
        (*jvm)->DestroyJavaVM(jvm);
#ifdef _WIN32
        return 1;
#else
        return (void*)1;
#endif
    }

    /* Build String[] args (pass remaining argv after classpath and main-class) */
    int extra_args = args->argc - 3;
    if (extra_args < 0) extra_args = 0;
    jclass string_class = (*env)->FindClass(env, "java/lang/String");
    jobjectArray java_args = (*env)->NewObjectArray(env, extra_args, string_class, NULL);
    for (int i = 0; i < extra_args; i++) {
        jstring s = (*env)->NewStringUTF(env, args->argv[3 + i]);
        (*env)->SetObjectArrayElement(env, java_args, i, s);
    }

    /* Invoke user's main() — this eventually calls Application.launch() */
    (*env)->CallStaticVoidMethod(env, cls, main_method, java_args);

    int failed = 0;
    if ((*env)->ExceptionOccurred(env)) {
        (*env)->ExceptionDescribe(env);
        failed = 1;
    }

    (*jvm)->DestroyJavaVM(jvm);
#ifdef _WIN32
    return failed;
#else
    return failed ? (void*)1 : NULL;
#endif
}

int main(int argc, char** argv) {
    if (argc < 3) {
        fprintf(stderr, "Usage: jux-launcher <classpath> <main-class> [args...]\n");
        return 1;
    }

    LaunchArgs args;
    args.argc = argc;
    args.argv = argv;
    args.classpath = argv[1];
    args.main_class = argv[2];

#ifdef _WIN32
    HANDLE thread = CreateThread(NULL, 0, java_main, &args, 0, NULL);
    if (thread == NULL) {
        fprintf(stderr, "[jux-launcher] CreateThread failed\n");
        return 1;
    }
    WaitForSingleObject(thread, INFINITE);
    DWORD exit_code = 0;
    GetExitCodeThread(thread, &exit_code);
    CloseHandle(thread);
    return (int)exit_code;
#else
    pthread_t jt;
    if (pthread_create(&jt, NULL, java_main, &args) != 0) {
        fprintf(stderr, "[jux-launcher] pthread_create failed\n");
        return 1;
    }
    void* retval = NULL;
    pthread_join(jt, &retval);
    return retval ? 1 : 0;
#endif
}
