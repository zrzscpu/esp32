#pragma once
#include <algorithm>
#include <cstdint>
#include <cstring>
#include <mutex>
using std::min;
using portMUX_TYPE = std::mutex;
#define portMUX_INITIALIZER_UNLOCKED {}
#define portENTER_CRITICAL(m) ((m)->lock())
#define portEXIT_CRITICAL(m) ((m)->unlock())
struct SerialMock {
  template<class... Args> int printf(const char *, Args...) { return 0; }
  void println() {}
};
inline SerialMock Serial;
