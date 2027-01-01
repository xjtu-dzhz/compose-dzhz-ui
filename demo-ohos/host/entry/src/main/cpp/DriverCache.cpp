#include "ProgramCache.h"
#include <EGL/egl.h>
#include <EGL/eglext.h>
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
    std::atomic<unsigned> queries{0}, hits{0}, stores{0};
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
        const auto size = cache.programs.get(key, n, value, len);
        if (size) ++cache.hits;
        return static_cast<EGLsizeiANDROID>(size);
    } catch (...) { return 0; }
}

bool attach(const std::string &file, std::string &version) {
    const auto display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (display == EGL_NO_DISPLAY) return false;
    const char *extensions = nullptr;
    // The window can appear before the first Compose surface. No retries on the UI thread.
    for (int attempt = 0; attempt < 8; ++attempt) {
        extensions = eglQueryString(display, EGL_EXTENSIONS);
        if (extensions) break;
        std::unique_lock lock(cache.mutex);
        if (cache.wake.wait_for(lock, 50ms, [] { return cache.stopped; })) return false;
    }
    if (!extensions || (" " + std::string(extensions) + " ").find(" EGL_ANDROID_blob_cache ") == std::string::npos)
        return false;
    auto install = reinterpret_cast<PFNEGLSETBLOBCACHEFUNCSANDROIDPROC>(
        eglGetProcAddress("eglSetBlobCacheFuncsANDROID"));
    const char *vendor = eglQueryString(display, EGL_VENDOR);
    const char *api = eglQueryString(display, EGL_VERSION);
    if (!install || !api || !vendor) return false;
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
    return eglGetError() == EGL_SUCCESS;
}

void run(const std::string &file, std::string version) noexcept {
    try {
        if (!attach(file, version)) {
            std::lock_guard lock(cache.mutex);
            cache.programs = {};
            OH_LOG_INFO(LOG_APP, "EGL blob cache unavailable or already managed");
            return;
        }
        std::unique_lock lock(cache.mutex);
        OH_LOG_INFO(LOG_APP, "EGL blob cache registered, loaded=%{public}u", unsigned(cache.programs.count()));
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
    OH_LOG_INFO(LOG_APP, "EGL blob queries=%{public}u hits=%{public}u stores=%{public}u",
                cache.queries.load(), cache.hits.load(), cache.stores.load());
}
