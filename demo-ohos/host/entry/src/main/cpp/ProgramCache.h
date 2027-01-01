#pragma once

#include <algorithm>
#include <cstdint>
#include <cstring>
#include <istream>
#include <memory>
#include <ostream>
#include <string>
#include <vector>

namespace demo {
// Only the driver knows what its keys mean. Keep the exact key and value, including embedded zeroes.
// Entries are immutable so the writer only needs a snapshot of references under the cache lock.
class ProgramCache {
    struct Blob {
        std::string key, data;
        bool restored;
        size_t size() const { return key.size() + data.size(); }
    };
    static constexpr size_t MaxKey = 4096, MaxBlob = 256 * 1024;
    static constexpr size_t Budget = 2 * 1024 * 1024, Limit = 128;
    std::vector<std::shared_ptr<const Blob>> entries;
    size_t bytes = 0;

    auto find(const void *key, size_t n) {
        return std::find_if(entries.begin(), entries.end(), [&](const auto &p) {
            return p->key.size() == n && std::memcmp(p->key.data(), key, n) == 0;
        });
    }

    // Detect truncated or damaged cache files before passing anything to a driver.
    static uint32_t checksum(const std::string &s, uint32_t h = 2166136261u) {
        for (unsigned char c : s) h = (h ^ c) * 16777619u;
        return h;
    }
public:
    size_t count() const { return entries.size(); }
    bool put(const void *key, size_t n, const void *value, size_t len, bool restored = false) {
        if (!key || !value || !n || n > MaxKey || !len || len > MaxBlob) return false;
        auto blob = std::make_shared<Blob>(Blob{
            std::string(static_cast<const char *>(key), n),
            std::string(static_cast<const char *>(value), len), restored
        });
        auto it = find(key, n);
        if (it != entries.end()) {
            bytes -= (*it)->size();
            entries.erase(it);
        }
        entries.push_back(std::move(blob));
        bytes += n + len;
        while (bytes > Budget || count() > Limit) {
            bytes -= entries.front()->size();
            entries.erase(entries.begin());
        }
        return true;
    }

    size_t get(const void *key, size_t n, void *value, size_t capacity, bool *copiedFromDisk = nullptr) {
        if (copiedFromDisk) *copiedFromDisk = false;
        if (!key || !n || n > MaxKey) return 0;
        auto it = find(key, n);
        if (it == entries.end()) return 0;
        const auto &data = (*it)->data;
        if (value && capacity >= data.size()) {
            std::memcpy(value, data.data(), data.size());
            if (copiedFromDisk) *copiedFromDisk = (*it)->restored;
        }
        // EGL also supports querying just the size. Never partially fill a short buffer.
        const size_t size = data.size();
        std::rotate(it, it + 1, entries.end());
        return size;
    }

    void write(std::ostream &out, const std::string &version) const {
        auto word = [&](uint32_t v) { out.write(reinterpret_cast<const char *>(&v), sizeof(v)); };
        word(checksum(version));
        word(static_cast<uint32_t>(count()));
        for (const auto &p : entries) {
            word(static_cast<uint32_t>(p->key.size()));
            word(static_cast<uint32_t>(p->data.size()));
            word(checksum(p->data, checksum(p->key)));
            out.write(p->key.data(), p->key.size());
            out.write(p->data.data(), p->data.size());
        }
    }

    bool load(std::istream &in, const std::string &version) {
        auto word = [&] {
            uint32_t v = 0;
            in.read(reinterpret_cast<char *>(&v), sizeof(v));
            return v;
        };
        if (word() != checksum(version)) return false;
        const auto total = word();
        if (!in || total > Limit) return false;
        ProgramCache tmp;
        for (size_t i = 0; i < total; ++i) {
            const auto n = word(), len = word(), expected = word();
            if (!in || !n || n > MaxKey || !len || len > MaxBlob || tmp.bytes + n + len > Budget) return false;
            std::string key(n, 0), data(len, 0);
            if (!in.read(key.data(), n) || !in.read(data.data(), len) ||
                checksum(data, checksum(key)) != expected || !tmp.put(key.data(), n, data.data(), len, true)) return false;
        }
        if (tmp.count() != total || in.peek() != std::istream::traits_type::eof() || in.bad()) return false;
        *this = std::move(tmp);
        return true;
    }
};
}
