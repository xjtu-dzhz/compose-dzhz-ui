#include "ProgramCache.h"
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#define LOG_DOMAIN 0x0000
#define LOG_TAG "UiPrograms"
#include <hilog/log.h>
#include <atomic>
#include <chrono>
#include <condition_variable>
#include <cstdio>
#include <fstream>
#include <mutex>
#include <thread>

using namespace std::chrono_literals;

namespace {
// An EGL display has a single registration for its lifetime. Only the standalone demo
// owns this policy. Never initialize, make current, or terminate Compose's display here.
struct DriverCache {
    std::mutex mutex;
    std::condition_variable wake;
    demo::ProgramCache programs;
    bool stopped = false, dirty = false, low = false;
    std::atomic<unsigned> queries{0}, copies{0}, restoredCopies{0}, stores{0};
    std::thread worker;
    ~DriverCache() {
        {
            std::lock_guard lock(mutex);
            stopped = true;
        }
        wake.notify_one();
        if (worker.joinable()) worker.join();
    }
};
DriverCache cache;

void store(const void *key, EGLsizeiANDROID n, const void *value, EGLsizeiANDROID len) noexcept {
    try {
        std::unique_lock lock(cache.mutex, std::try_to_lock);
        if (!lock || cache.low || cache.stopped || n <= 0 || len <= 0) return;
        if (cache.programs.put(key, n, value, len)) {
            ++cache.stores;
            cache.dirty = true;
            cache.wake.notify_one();
        }
    } catch (...) { /* Optional cache. Never propagate an allocation failure through EGL. */ }
}

EGLsizeiANDROID lookup(const void *key, EGLsizeiANDROID n, void *value, EGLsizeiANDROID len) noexcept {
    try {
        if (n <= 0 || len < 0) return 0;
        ++cache.queries;
        std::unique_lock lock(cache.mutex, std::try_to_lock);
        if (!lock || cache.low || cache.stopped) return 0;
        bool restored = false;
        const auto size = cache.programs.get(key, n, value, len, &restored);
        // Count bytes delivered to the driver separately from size queries and short buffers.
        if (size && value && size <= static_cast<size_t>(len)) ++cache.copies;
        if (restored) ++cache.restoredCopies;
        return static_cast<EGLsizeiANDROID>(size);
    } catch (...) { return 0; }
}

bool attach(const std::string &file, std::string &version) {
    const auto start = std::chrono::steady_clock::now();
    const auto elapsed = [&] {
        return static_cast<unsigned>(std::chrono::duration_cast<std::chrono::milliseconds>(
            std::chrono::steady_clock::now() - start).count());
    };
    auto skip = [&](const char *reason, EGLint error) {
        OH_LOG_INFO(LOG_APP, "EGL blob skipped: %{public}s error=%{public}x elapsedMs=%{public}u",
                    reason, static_cast<unsigned>(error), elapsed());
        return false;
    };
    const auto display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (display == EGL_NO_DISPLAY) return skip("no-display", eglGetError());
    const char *extensions = nullptr;
    // Probe on the worker while Compose initializes its display. Never initialize it ourselves.
    for (int attempt = 0; ; ++attempt) {
        extensions = eglQueryString(display, EGL_EXTENSIONS);
        if (extensions) break;
        const EGLint error = eglGetError();
        if (error != EGL_NOT_INITIALIZED) return skip("query-extensions", error);
        if (attempt >= 12) return skip("display-not-ready", error);
        std::unique_lock lock(cache.mutex);
        const auto delay = std::min(128ms, 8ms * (1 << std::min(attempt, 4)));
        if (cache.wake.wait_for(lock, delay, [] { return cache.stopped; })) return false;
    }
    if ((" " + std::string(extensions) + " ").find(" EGL_ANDROID_blob_cache ") == std::string::npos) {
        const char *vendor = eglQueryString(display, EGL_VENDOR);
        const char *api = eglQueryString(display, EGL_VERSION);
        const std::string padded = " " + std::string(extensions) + " ";
        const bool fence = padded.find(" EGL_KHR_fence_sync ") != std::string::npos;
        const bool presTime = padded.find(" EGL_ANDROID_presentation_time ") != std::string::npos;
        const bool frameTs = padded.find(" EGL_ANDROID_get_frame_timestamps ") != std::string::npos;
        OH_LOG_INFO(LOG_APP,
                    "EGL caps vendor=%{public}s version=%{public}s fence=%{public}d presTime=%{public}d frameTs=%{public}d",
                    vendor ? vendor : "null", api ? api : "null", fence ? 1 : 0, presTime ? 1 : 0, frameTs ? 1 : 0);
        return skip("extension-missing", EGL_SUCCESS);
    }
    auto install = reinterpret_cast<PFNEGLSETBLOBCACHEFUNCSANDROIDPROC>(
        eglGetProcAddress("eglSetBlobCacheFuncsANDROID"));
    const char *vendor = eglQueryString(display, EGL_VENDOR);
    const char *api = eglQueryString(display, EGL_VERSION);
    if (!install) return skip("entry-point-missing", eglGetError());
    if (!api || !vendor) return skip("display-info", eglGetError());
    version += std::string("|") + vendor + "|" + api;
    demo::ProgramCache saved;
    std::ifstream input(file, std::ios::binary);
    if (input) saved.load(input, version);
    {
        std::lock_guard lock(cache.mutex);
        if (cache.stopped) return false;
        if (!cache.low) cache.programs = std::move(saved);
    }
    // This worker owns its EGL error state. An existing platform registration wins.
    eglGetError();
    install(display, store, lookup);
    const EGLint error = eglGetError();
    // Both callbacks are non-null. A prior registration rejects another pair with BAD_PARAMETER.
    if (error == EGL_BAD_PARAMETER) return skip("already-registered", error);
    if (error != EGL_SUCCESS) return skip("registration", error);
    OH_LOG_INFO(LOG_APP, "EGL blob registered elapsedMs=%{public}u", elapsed());
    return true;
}

void run(const std::string &file, std::string version) noexcept {
    try {
        if (!attach(file, version)) {
            std::lock_guard lock(cache.mutex);
            cache.programs = {};
            return;
        }
        std::unique_lock lock(cache.mutex);
        OH_LOG_INFO(LOG_APP, "EGL blob loaded=%{public}u", unsigned(cache.programs.count()));
        while (!cache.stopped) {
            cache.wake.wait(lock, [] { return cache.stopped || cache.dirty; });
            if (cache.stopped) break;
            // Batch writes. The driver callbacks never read, write or wait for files.
            cache.wake.wait_for(lock, 1500ms, [] { return cache.stopped || cache.low; });
            if (cache.stopped || cache.low || !cache.dirty) continue;
            auto snapshot = cache.programs;
            cache.dirty = false;
            lock.unlock();
            const auto temp = file + ".tmp";
            std::ofstream output(temp, std::ios::binary | std::ios::trunc);
            if (output) snapshot.write(output, version);
            output.close();
            if (!output || std::rename(temp.c_str(), file.c_str()) != 0) std::remove(temp.c_str());
            lock.lock();
        }
    } catch (...) { /* An unavailable disk cache must never prevent drawing. */ }
}
}

void StartDriverCache(std::string dir, std::string version) noexcept {
    if (dir.empty() || dir.front() != '/' || version.empty() || cache.worker.joinable()) return;
    try {
        cache.worker = std::thread(run, dir + "/dzhz-egl.bin", "v1-skiko-0.150.1|" + version);
    } catch (...) { /* Leave caching to the platform. */ }
}

void TrimDriverCache(bool low) {
    std::lock_guard lock(cache.mutex);
    cache.low = low;
    if (low) {
        cache.programs = {};
        cache.dirty = false;
        cache.wake.notify_one();
    }
}

void ReportDriverCache() {
    OH_LOG_INFO(LOG_APP, "EGL blob queries=%{public}u copies=%{public}u restoredCopies=%{public}u stores=%{public}u",
                cache.queries.load(), cache.copies.load(), cache.restoredCopies.load(), cache.stores.load());
}

void ProbeGlesCapabilities() noexcept {
    static std::atomic<bool> probed{false};
    if (probed.load(std::memory_order_relaxed)) return;
    if (eglGetCurrentContext() == EGL_NO_CONTEXT) return;
    bool expected = false;
    if (!probed.compare_exchange_strong(expected, true)) return;
    try {
        const char *renderer = reinterpret_cast<const char *>(glGetString(GL_RENDERER));
        const char *version = reinterpret_cast<const char *>(glGetString(GL_VERSION));
        const char *exts = reinterpret_cast<const char *>(glGetString(GL_EXTENSIONS));
        GLint numFormats = 0;
        glGetIntegerv(GL_NUM_PROGRAM_BINARY_FORMATS, &numFormats);
        const bool hasProgBin = exts && (" " + std::string(exts) + " ").find(" GL_OES_get_program_binary ") != std::string::npos;
        OH_LOG_INFO(LOG_APP,
                    "GLES caps renderer=%{public}s version=%{public}s progBinFormats=%{public}d oesProgBin=%{public}d",
                    renderer ? renderer : "null", version ? version : "null", int(numFormats), hasProgBin ? 1 : 0);
    } catch (...) { /* Diagnostic read-only probe. Never disrupt rendering. */ }
}
