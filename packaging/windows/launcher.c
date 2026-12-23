/*
 * Starts Simple PDF Merger with the Java runtime in the folder "runtime" next to this program.
 * The virtual machine runs inside this process, so Windows shows the name and icon of the app, not of Java.
 * The manifest selects UTF-8 as the code page of the process: Java reads its own location with the code page,
 * and without UTF-8 it would not start from a folder such as C:/Users/Мария on a computer set to another script.
 */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <shellapi.h>
#include <jni.h>
#include <stdlib.h>
#include <wchar.h>

#define PATH_CHARS 32768
static const wchar_t *TITLE = L"Simple PDF Merger";

typedef jint(JNICALL *CreateJavaVM)(JavaVM **, void **, void *);

static int fail(const wchar_t *text) {
    MessageBoxW(NULL, text, TITLE, MB_OK | MB_ICONERROR);
    return 1;
}

int WINAPI wWinMain(HINSTANCE instance, HINSTANCE previous, PWSTR command, int show) {
    (void)instance; (void)previous; (void)command; (void)show;
    static wchar_t folder[PATH_CHARS], path[PATH_CHARS + 64];
    DWORD length = GetModuleFileNameW(NULL, folder, PATH_CHARS);
    if (length == 0 || length >= PATH_CHARS) return fail(L"The program folder could not be determined.");
    *wcsrchr(folder, L'\\') = 0;

    /* Relative paths of the arguments refer to the current folder, so they are resolved before it changes. */
    int count = 0;
    wchar_t **arguments = CommandLineToArgvW(GetCommandLineW(), &count);
    for (int i = 1; arguments && i < count; i++) {
        if (arguments[i][0] == 0 || arguments[i][0] == L'-') continue;
        wchar_t *full = malloc(PATH_CHARS * sizeof(wchar_t));
        DWORD n = full ? GetFullPathNameW(arguments[i], PATH_CHARS, full, NULL) : 0;
        if (n > 0 && n < PATH_CHARS) arguments[i] = full;
    }

    /* The class path below is relative to this folder. */
    if (!SetCurrentDirectoryW(folder)) return fail(L"The program folder is not accessible.");
    SetEnvironmentVariableW(L"SIMPLE_PDF_MERGER_DIR", folder);
    swprintf(path, PATH_CHARS + 64, L"%ls\\runtime\\bin", folder);
    SetDllDirectoryW(path);
    swprintf(path, PATH_CHARS + 64, L"%ls\\runtime\\bin\\server\\jvm.dll", folder);
    HMODULE jvm = LoadLibraryExW(path, NULL, LOAD_WITH_ALTERED_SEARCH_PATH);
    if (!jvm) return fail(L"The folder \"runtime\" next to the program is missing or damaged. Please install Simple PDF Merger again.");
    CreateJavaVM create = (CreateJavaVM)(void *)GetProcAddress(jvm, "JNI_CreateJavaVM");

    JavaVMOption options[] = {
        {"-Djava.class.path=app\\simple-pdf-merger.jar", NULL},
        {"--enable-native-access=ALL-UNNAMED", NULL},
        {"-XX:+UseSerialGC", NULL},
        {"-XX:MaxRAMPercentage=50", NULL},
    };
    JavaVMInitArgs init = {JNI_VERSION_10, sizeof(options) / sizeof(options[0]), options, JNI_FALSE};
    JavaVM *vm;
    JNIEnv *env;
    if (!create || create(&vm, (void **)&env, &init) != JNI_OK) return fail(L"The Java runtime could not be started. There may not be enough free memory.");

    jclass type = (*env)->FindClass(env, "app/simplepdfmerger/Main");
    jmethodID start = type ? (*env)->GetStaticMethodID(env, type, "main", "([Ljava/lang/String;)V") : NULL;
    jclass string = (*env)->FindClass(env, "java/lang/String");
    if (!start || !string) return fail(L"The folder \"app\" next to the program is missing or damaged. Please install Simple PDF Merger again.");
    int files = arguments && count > 1 ? count - 1 : 0;
    jobjectArray array = (*env)->NewObjectArray(env, files, string, NULL);
    for (int i = 0; i < files; i++) {
        jstring value = (*env)->NewString(env, (const jchar *)arguments[i + 1], (jsize)wcslen(arguments[i + 1]));
        (*env)->SetObjectArrayElement(env, array, i, value);
        (*env)->DeleteLocalRef(env, value);
    }
    (*env)->CallStaticVoidMethod(env, type, start, array);
    int code = 0;
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionDescribe(env);
        code = fail(L"Simple PDF Merger could not be started.");
    }
    (*vm)->DetachCurrentThread(vm);
    (*vm)->DestroyJavaVM(vm); /* waits until all windows are closed */
    return code;
}
