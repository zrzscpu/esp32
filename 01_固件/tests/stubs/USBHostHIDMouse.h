#pragma once
#include <cstdint>
using USBHostHIDMouseReportCb = void (*)(int16_t, int16_t, uint8_t, int8_t, void *);
// Only the hardware-facing base class is stubbed; tests compile the real
// descriptor parser, queue and dispatch implementation from MouseInput.h.
class USBHostHIDMouse {
public:
  virtual ~USBHostHIDMouse() = default;
  virtual bool claim(uint8_t, uint8_t, uint8_t, const uint8_t *, uint16_t) { return true; }
  virtual void onReport(uint8_t, uint8_t, const uint8_t *, uint16_t) {}
  virtual void onUnmount(uint8_t, uint8_t) {}
  virtual void dispatchReportCallback() {}
};
