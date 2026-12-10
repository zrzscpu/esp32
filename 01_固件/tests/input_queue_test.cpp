#include "Arduino.h"
#include "MouseInput.h"
#include "KeyboardState.h"
#include <cstdio>
#include <stdexcept>
#include <vector>

static void check(bool condition, const char *message) {
  if (!condition) throw std::runtime_error(message);
}

// A three-button, signed 8-bit relative mouse; the actual HID parser is used.
static constexpr uint8_t descriptor[] = {
  0x05,0x01,0x09,0x02,0xa1,0x01,0x09,0x01,0xa1,0x00,
  0x05,0x09,0x19,0x01,0x29,0x03,0x15,0x00,0x25,0x01,
  0x95,0x03,0x75,0x01,0x81,0x02,0x95,0x01,0x75,0x05,0x81,0x01,
  0x05,0x01,0x09,0x30,0x09,0x31,0x15,0x81,0x25,0x7f,
  0x75,0x08,0x95,0x02,0x81,0x06,0xc0,0xc0
};

struct Fixture {
  MouseInput mouse;
  std::vector<pm::MouseReport> events;
  bool replenish = false;
  size_t callbackLimit = 20000;
  Fixture() {
    check(mouse.claim(1, 0, 2, descriptor, sizeof(descriptor)), "mouse claim failed");
    mouse.setReportCallback([](int16_t x, int16_t y, uint8_t b, int8_t w, void *arg) {
      auto &f = *static_cast<Fixture *>(arg);
      check(f.events.size() < f.callbackLimit, "dispatch repeated events or failed to yield");
      f.events.push_back({x, y, b, w});
      if (f.replenish) f.feed(b, 1, -1);
    }, this);
  }
  void feed(uint8_t buttons, int8_t x = 0, int8_t y = 0) {
    const uint8_t report[] = {buttons, uint8_t(x), uint8_t(y)};
    mouse.onReport(1, 0, report, sizeof(report));
  }
  void drain() {
    // Bounded outer loop also detects a queue that never empties.
    for (unsigned i = 0; i < 128; ++i) {
      const auto before = events.size();
      mouse.dispatchReportCallback();
      if (events.size() == before) return;
    }
    throw std::runtime_error("queue never drained");
  }
};

static void sequentialWraps() {
  Fixture f;
  for (unsigned i = 0; i < 10000; ++i) {
    // Even one report at a time used to wedge on the 32nd insertion.
    const auto before = f.events.size();
    f.callbackLimit = before + 1;
    f.feed(uint8_t(i % 4), int8_t(i % 100), -1);
    f.mouse.dispatchReportCallback();
    check(f.events.size() == before + 1, "lost a sequential report");
    check(f.events.back().buttons == i % 4 && f.events.back().x == int16_t(i % 100) &&
          f.events.back().y == -1, "corrupted report across queue wrap");
  }
}

static void burstWrapsAndButtons() {
  Fixture f;
  for (unsigned round = 0; round < 30; ++round) {
    f.events.clear();
    for (unsigned i = 0; i < 100; ++i) f.feed(uint8_t(i % 4), 1, -2);
    f.drain();
    check(f.events.size() == 100, "lost button transition in burst");
    for (unsigned i = 0; i < 100; ++i)
      check(f.events[i].buttons == i % 4 && f.events[i].x == 1 && f.events[i].y == -2,
            "reordered button transition in burst");
  }
}

static void coalescing() {
  Fixture f;
  for (unsigned i = 0; i < 1000; ++i) f.feed(0, 1, -2);
  f.feed(1, 3, 4);
  f.feed(1, 5, 6);
  f.feed(0);
  f.drain();
  check(f.events.size() == 3, "motion did not coalesce across matching button states");
  check(f.events[0].x == 1000 && f.events[0].y == -2000, "lost coalesced motion");
  check(f.events[1].buttons == 1 && f.events[1].x == 8 && f.events[1].y == 10,
        "drag motion corrupted");
  check(f.events[2].buttons == 0, "button release lost");
}

static void overflowKeepsLatestState() {
  for (uint8_t finalButtons : {uint8_t(0), uint8_t(1), uint8_t(4)}) {
    Fixture f;
    // Fill the queue with distinct states, then change/release only one button.
    for (unsigned i = 0; i < 127; ++i) f.feed(i % 2 ? 2 : 3);
    f.feed(finalButtons, 11, -12);
    f.drain();
    check(!f.events.empty() && f.events.back().buttons == finalButtons,
          "overflow lost latest button state (including partial release)");
    check(f.events.back().x == 11 && f.events.back().y == -12,
          "overflow lost latest event motion");
  }
}

static void continuousProducerYields() {
  Fixture f;
  f.replenish = true;
  f.callbackLimit = 16;
  f.feed(0, 1, -1);
  f.mouse.dispatchReportCallback();
  check(!f.events.empty() && f.events.size() <= 16, "mouse monopolized loop");
  const auto before = f.events.size();
  f.replenish = false;
  f.callbackLimit = 100;
  f.drain();
  check(f.events.size() == before + 1, "yield discarded pending report");
}

static void unmountClearsBacklog() {
  Fixture f;
  for (unsigned i = 0; i < 100; ++i) f.feed(uint8_t(i % 4), 5);
  f.mouse.onUnmount(1, 0);
  f.drain();
  check(f.events.empty(), "unmount replayed old input");
  check(f.mouse.claim(1, 0, 2, descriptor, sizeof(descriptor)), "reclaim failed");
  f.feed(0, -7);
  f.drain();
  check(f.events.size() == 1 && f.events[0].x == -7, "replug retained stale input");
}

static void keyboardInterfacesRemainIndependent() {
  pm::KeyboardReport reports[4] = {};
  reports[0] = {1, {4, 5}};
  reports[1] = {2, {5, 6}};
  auto merged = pm::mergeKeyboardReports(reports);
  check(merged.modifiers == 3 && merged.codes[0] == 4 && merged.codes[1] == 5 &&
        merged.codes[2] == 6 && merged.codes[3] == 0, "keyboard merge corrupted");
  reports[1] = {};
  merged = pm::mergeKeyboardReports(reports);
  check(merged.modifiers == 1 && merged.codes[0] == 4 && merged.codes[1] == 5 &&
        merged.codes[2] == 0, "other keyboard's release cleared held keys");
}

int main() {
  const struct { const char *name; void (*run)(); } tests[] = {
    {"sequential reports across 10000 insertions", sequentialWraps},
    {"bursts across queue wrap preserve button edges", burstWrapsAndButtons},
    {"relative motion coalescing", coalescing},
    {"overflow retains latest full/partial release and press", overflowKeepsLatestState},
    {"continuous producer yields to keyboard and heartbeat", continuousProducerYields},
    {"unmount/reclaim discards old input", unmountClearsBacklog},
    {"keyboard interfaces remain independent", keyboardInterfacesRemainIndependent},
  };
  for (const auto &test : tests) {
    try { test.run(); }
    catch (const std::exception &e) {
      std::fprintf(stderr, "FAIL: %s: %s\n", test.name, e.what());
      return 1;
    }
    std::printf("PASS: %s\n", test.name);
  }
}
