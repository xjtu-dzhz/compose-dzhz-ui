// c++ -std=c++17 test-program-cache.cpp -o test-cache && ./test-cache
#include "../host/entry/src/main/cpp/ProgramCache.h"
#include <cassert>
#include <sstream>

int main() {
    demo::ProgramCache cache;
    const char data[] = {'x', 0, 'y'};
    assert(!cache.put(nullptr, 1, data, 3));
    assert(!cache.put("k", 4097, data, 3));
    assert(!cache.put("k", 1, data, 262145));
    assert(cache.put("k\0a", 3, data, sizeof(data)));
    assert(cache.get("k\0b", 3, nullptr, 0) == 0);
    assert(cache.get("k\0a", 3, nullptr, 0) == 3);
    char out[3] = {};
    assert(cache.get("k\0a", 3, out, 2) == 3 && out[0] == 0);

    std::ostringstream file;
    cache.write(file, "v1");
    const auto bytes = file.str();
    demo::ProgramCache restored;
    std::istringstream reader(bytes);
    assert(restored.load(reader, "v1"));
    bool fromDisk = true;
    assert(restored.get("k\0a", 3, nullptr, 0, &fromDisk) == 3 && !fromDisk);
    assert(restored.get("k\0a", 3, out, 2, &fromDisk) == 3 && !fromDisk && out[0] == 0);
    assert(restored.get("k\0a", 3, out, 3, &fromDisk) == 3 && fromDisk && std::memcmp(data, out, 3) == 0);
    assert(restored.get("k\0b", 3, out, 3, &fromDisk) == 0 && !fromDisk);
    std::istringstream stale(bytes);
    assert(!restored.load(stale, "v2"));
    for (size_t i = 0; i < bytes.size(); ++i) {
        std::istringstream truncated(bytes.substr(0, i));
        assert(!restored.load(truncated, "v1"));
        std::string damaged(bytes);
        damaged[i] ^= 1;
        std::istringstream bad(damaged);
        assert(!restored.load(bad, "v1"));
    }
    assert(restored.count() == 1);
    assert(restored.put("k\0a", 3, "q", 1) && restored.count() == 1);
    assert(restored.get("k\0a", 3, out, 3, &fromDisk) == 1 && out[0] == 'q' && !fromDisk);

    for (int i = 0; i < 128; ++i) assert(cache.put(&i, sizeof(i), data, sizeof(data)));
    assert(cache.count() == 128);
    int key = 0;
    assert(cache.get(&key, sizeof(key), nullptr, 0) == 3);
    assert(cache.put("k", 1, data, 3));
    assert(cache.get(&key, sizeof(key), nullptr, 0) == 3);
    ++key;
    assert(cache.get(&key, sizeof(key), nullptr, 0) == 0);
    const std::string big(256 * 1024, 'z');
    for (int i = 0; i < 9; ++i) assert(cache.put(&i, sizeof(i), big.data(), big.size()));
    assert(cache.count() == 7);
}
