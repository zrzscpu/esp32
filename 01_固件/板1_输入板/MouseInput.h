#pragma once
#include <USBHostHIDMouse.h>
#include "MouseReport.h"

// Copy in the USB worker. Printing is deferred to the diagnostic command.
class MouseInput : public USBHostHIDMouse {
  static constexpr uint8_t QueueSize = 128;
  // USBHost.task() runs on loop(): always yield so keyboard dispatch, UART
  // heartbeat and diagnostics keep running even under continuous mouse input.
  static constexpr uint8_t DispatchBudget = 16;
  static constexpr uint8_t nextIndex(uint8_t index) { return (index + 1) % QueueSize; }
  struct Sample { uint8_t length; uint8_t bytes[24]; };
  Sample samples[8] = {};
  uint8_t descriptor[512] = {};
  uint16_t descriptorSize = 0;
  uint32_t captured = 0;
  uint32_t decodedReports = 0, queueOverflows = 0;
  uint8_t queueHighWater = 0;
  pm::MouseReportMap reportMap;
  pm::MouseReport queue[QueueSize] = {};
  uint8_t head = 0, tail = 0;
  USBHostHIDMouseReportCb callback = nullptr;
  void *callbackArg = nullptr;
  portMUX_TYPE mux = portMUX_INITIALIZER_UNLOCKED;
public:
  bool claim(uint8_t address, uint8_t index, uint8_t protocol, const uint8_t *desc, uint16_t length) override {
    pm::MouseReportMap candidate;
    if (!candidate.parse(desc, length)) return false;
    if (!USBHostHIDMouse::claim(address, index, protocol, desc, length)) return false;
    portENTER_CRITICAL(&mux);
    descriptorSize = min(length, uint16_t(sizeof(descriptor)));
    if (descriptorSize) memcpy(descriptor, desc, descriptorSize);
    captured = decodedReports = queueOverflows = 0;
    queueHighWater = 0;
    head = tail = 0;
    reportMap = candidate;
    portEXIT_CRITICAL(&mux);
    return true;
  }
  void onReport(uint8_t address, uint8_t index, const uint8_t *data, uint16_t length) override {
    if (!data || !length) return;
    pm::MouseReport decoded;
    const bool valid = reportMap.decode(data, length, decoded);
    portENTER_CRITICAL(&mux);
    Sample &sample = samples[captured % 8];
    sample.length = min(length, uint16_t(sizeof(sample.bytes)));
    memcpy(sample.bytes, data, sample.length);
    ++captured;
    if (valid) {
      ++decodedReports;
      // Consecutive reports with the same button state are relative motion.
      // Combine them so a burst of 1 kHz reports cannot fill the dispatch queue.
      if (head != tail) {
        const uint8_t last = (head + QueueSize - 1) % QueueSize;
        if (queue[last].buttons == decoded.buttons) {
          queue[last].x = clampDelta(int32_t(queue[last].x) + decoded.x);
          queue[last].y = clampDelta(int32_t(queue[last].y) + decoded.y);
          queue[last].wheel = clampWheel(int32_t(queue[last].wheel) + decoded.wheel);
          portEXIT_CRITICAL(&mux);
          return;
        }
      }
      const uint8_t next = nextIndex(head);
      if (next == tail) {
        // Prefer the newest state to stale input when overloaded. This also
        // preserves a partial release (e.g. left released, right still held),
        // not just the all-buttons-up report.
        ++queueOverflows;
        tail = nextIndex(tail);
      }
      queue[head] = decoded;
      head = next;
      const uint8_t depth = (head + QueueSize - tail) % QueueSize;
      if (depth > queueHighWater) queueHighWater = depth;
    }
    portEXIT_CRITICAL(&mux);
  }
  void onUnmount(uint8_t address, uint8_t index) override {
    USBHostHIDMouse::onUnmount(address, index);
    portENTER_CRITICAL(&mux);
    head = tail = 0;
    portEXIT_CRITICAL(&mux);
  }
  void setReportCallback(USBHostHIDMouseReportCb cb, void *arg = nullptr) {
    callback = cb; callbackArg = arg;
  }
  void dispatchReportCallback() override {
    for (uint8_t dispatched = 0; dispatched < DispatchBudget; ++dispatched) {
      pm::MouseReport event;
      portENTER_CRITICAL(&mux);
      const bool available = tail != head;
      if (available) { event = queue[tail]; tail = nextIndex(tail); }
      portEXIT_CRITICAL(&mux);
      if (!available) return;
      if (callback) callback(event.x, event.y, event.buttons, event.wheel, callbackArg);
    }
  }
  static int16_t clampDelta(int32_t value) {
    return int16_t(value < -32768 ? -32768 : value > 32767 ? 32767 : value);
  }
  static int8_t clampWheel(int32_t value) {
    return int8_t(value < -128 ? -128 : value > 127 ? 127 : value);
  }
  void printProbe() {
    Sample snapshot[8];
    uint8_t desc[512];
    uint16_t size;
    uint32_t total, decoded, drops;
    uint8_t depth, highWater;
    portENTER_CRITICAL(&mux);
    memcpy(snapshot, samples, sizeof(snapshot));
    memcpy(desc, descriptor, sizeof(desc));
    size = descriptorSize; total = captured; decoded = decodedReports;
    drops = queueOverflows; depth = (head + QueueSize - tail) % QueueSize;
    highWater = queueHighWater;
    portEXIT_CRITICAL(&mux);
    Serial.printf("PM1 MOUSE raw_reports=%lu decoded=%lu queue_depth=%u queue_high=%u queue_drops=%lu descriptor=",
                  static_cast<unsigned long>(total), static_cast<unsigned long>(decoded),
                  unsigned(depth), unsigned(highWater), static_cast<unsigned long>(drops));
    for (uint16_t i = 0; i < size; ++i) Serial.printf("%02x", unsigned(desc[i]));
    Serial.println();
    for (uint32_t n = total > 8 ? total - 8 : 0; n < total; ++n) {
      const Sample &sample = snapshot[n % 8];
      Serial.printf("PM1 RAW ");
      for (uint8_t i = 0; i < sample.length; ++i) Serial.printf("%02x", unsigned(sample.bytes[i]));
      Serial.println();
    }
  }
};
