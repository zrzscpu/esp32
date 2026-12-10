#include <Arduino.h>
#include <USBHost.h>
#include <USBHostHIDKeyboard.h>
#include <USBHostHIDMouse.h>
#include <USBHostHID.h>
#include <tusb.h>
#include <host/hcd.h>
#include "KeyboardState.h"
#include "MouseInput.h"
#include "WireLink.h"

constexpr size_t KeyboardSlots = 4;
constexpr uint32_t UsbHostRetryMs = 1000;
USBHostHIDKeyboard keyboards[KeyboardSlots];
pm::KeyboardReport keyboardStates[KeyboardSlots] = {};
MouseInput mouse;
pm::Reader pcReader, boardReader;
HardwareSerial &boardUart = Serial1;
uint8_t keys[7] = {}, mouseButtons = 0;
uint32_t lastPc = 0, lastMode = 0, lastSnapshot = 0;
uint32_t nextHostRetry = 0, hostBeginAttempts = 0;
bool pcMode = false, hostReady = false;
bool hadKeyboard[KeyboardSlots] = {};
bool hadAnyKeyboard = false, hadMouse = false;
uint32_t keyboardReports = 0, mouseReports = 0;
uint32_t loopCount = 0, lastLoopStart = 0, maxLoopGap = 0;
uint32_t keyboardSlotReports[KeyboardSlots] = {};
uint32_t boardTxFrames = 0, boardTxKeyboard = 0, boardTxMouse = 0, boardTxControl = 0;
uint32_t mouseMotionReports = 0, mouseButtonChanges = 0;
int16_t lastMouseDx = 0, lastMouseDy = 0;
uint8_t lastMouseButtons = 0;

struct UsbProbe {
  uint16_t vid, pid;
  uint8_t deviceClass, configsSeen, interfaces, upstreamHub, upstreamPort;
  bool seen;
};
// TinyUSB assigns hub addresses above the normal device address range.
UsbProbe usbProbes[CFG_TUH_DEVICE_MAX + CFG_TUH_HUB + 1] = {};
uint32_t hidMounts = 0, hidUnmounts = 0;

extern "C" void tuh_enum_descriptor_device_cb(uint8_t address, const tusb_desc_device_t *desc) {
  if (address >= sizeof(usbProbes) / sizeof(usbProbes[0])) return;
  tuh_bus_info_t bus = {};
  tuh_bus_info_get(address, &bus);
  usbProbes[address] = {desc->idVendor, desc->idProduct, desc->bDeviceClass,
                        0, 0, bus.hub_addr, bus.hub_port, true};
}

extern "C" bool tuh_enum_descriptor_configuration_cb(uint8_t address, uint8_t,
                                                     const tusb_desc_configuration_t *desc) {
  if (address < sizeof(usbProbes) / sizeof(usbProbes[0])) {
    ++usbProbes[address].configsSeen;
    usbProbes[address].interfaces = desc->bNumInterfaces;
  }
  return true;
}

void reportStatus() {
  Serial.printf("PM1 HEALTH uptime_ms=%lu loops=%lu max_loop_gap_ms=%lu host_attempts=%lu\n",
                static_cast<unsigned long>(millis()), static_cast<unsigned long>(loopCount),
                static_cast<unsigned long>(maxLoopGap), static_cast<unsigned long>(hostBeginAttempts));
  mouse.printProbe();
  Serial.printf("PM1 mode=%s host=%s keyboard=%u mouse=%u key_reports=%lu mouse_reports=%lu\n",
                pcMode ? "PC" : "LOCAL", hostReady ? "OK" : "FAIL",
                unsigned(hadAnyKeyboard), unsigned(hadMouse),
                static_cast<unsigned long>(keyboardReports), static_cast<unsigned long>(mouseReports));
  Serial.printf("PM1 USB hid_mounts=%lu hid_unmounts=%lu\n",
                static_cast<unsigned long>(hidMounts), static_cast<unsigned long>(hidUnmounts));
  const auto rx = boardReader.stats();
  Serial.printf("PM1 LINK tx_frames=%lu tx_k=%lu tx_m=%lu tx_control=%lu rx_bytes=%lu rx_frames=%lu rx_crc_errors=%lu rx_malformed=%lu rx_overflows=%lu rx_age=%lu rx_type=%02x rx_len=%u\n",
                static_cast<unsigned long>(boardTxFrames), static_cast<unsigned long>(boardTxKeyboard),
                static_cast<unsigned long>(boardTxMouse), static_cast<unsigned long>(boardTxControl),
                static_cast<unsigned long>(rx.bytes), static_cast<unsigned long>(rx.frames),
                static_cast<unsigned long>(rx.crcErrors), static_cast<unsigned long>(rx.malformed),
                static_cast<unsigned long>(rx.overflows), static_cast<unsigned long>(millis() - rx.lastFrameAt),
                unsigned(rx.lastType), unsigned(rx.lastLength));
  Serial.printf("PM1 POINTER motion_reports=%lu button_changes=%lu last_dx=%d last_dy=%d buttons=%02x\n",
                static_cast<unsigned long>(mouseMotionReports), static_cast<unsigned long>(mouseButtonChanges),
                int(lastMouseDx), int(lastMouseDy), unsigned(lastMouseButtons));
  for (size_t i = 0; i < KeyboardSlots; ++i) {
    Serial.printf("PM1 KBD slot=%u mounted=%u addr=%u index=%u reports=%lu modifiers=%02x keys=%02x,%02x,%02x,%02x,%02x,%02x\n",
                  unsigned(i), unsigned(keyboards[i].mounted()), unsigned(keyboards[i].devAddr()),
                  unsigned(keyboards[i].interfaceIndex()), static_cast<unsigned long>(keyboardSlotReports[i]),
                  unsigned(keyboardStates[i].modifiers), unsigned(keyboardStates[i].codes[0]),
                  unsigned(keyboardStates[i].codes[1]), unsigned(keyboardStates[i].codes[2]),
                  unsigned(keyboardStates[i].codes[3]), unsigned(keyboardStates[i].codes[4]),
                  unsigned(keyboardStates[i].codes[5]));
  }
  for (uint8_t address = 1; address < sizeof(usbProbes) / sizeof(usbProbes[0]); ++address) {
    const UsbProbe &probe = usbProbes[address];
    if (!probe.seen && !probe.configsSeen) continue;
    const bool mounted = tuh_mounted(address);
    const unsigned hidCount = mounted && address <= CFG_TUH_DEVICE_MAX ? tuh_hid_itf_get_count(address) : 0;
    Serial.printf("PM1 USB addr=%u parent=%u port=%u descriptor=%u vid=%04x pid=%04x class=%02x cfg=%u ifaces=%u mounted=%u hid=%u\n",
                  unsigned(address), unsigned(probe.upstreamHub), unsigned(probe.upstreamPort),
                  unsigned(probe.seen), unsigned(probe.vid), unsigned(probe.pid), unsigned(probe.deviceClass),
                  unsigned(probe.configsSeen), unsigned(probe.interfaces), unsigned(mounted), hidCount);
    for (uint8_t i = 0; i < hidCount; ++i) {
      Serial.printf("PM1 USB HID addr=%u index=%u protocol=%u\n",
                    unsigned(address), unsigned(i), unsigned(tuh_hid_interface_protocol(address, i)));
    }
  }
}

void sendBoard(uint8_t type, const uint8_t *data = nullptr, size_t n = 0) {
  pm::send(boardUart, type, data, n);
  ++boardTxFrames;
  if (type == pm::Keyboard) ++boardTxKeyboard;
  else if (type == pm::Mouse) ++boardTxMouse;
  else ++boardTxControl;
}
void sendKeyboard() { sendBoard(pm::Keyboard, keys, sizeof(keys)); }
void sendMouse(int16_t x, int16_t y) {
  uint8_t msg[5] = {mouseButtons};
  pm::put16(msg + 1, x); pm::put16(msg + 3, y);
  sendBoard(pm::Mouse, msg, sizeof(msg));
}

void onKeys(uint8_t modifiers, const uint8_t codes[6], void *arg) {
  ++keyboardReports;
  auto *state = static_cast<pm::KeyboardReport *>(arg);
  const uint8_t slot = static_cast<uint8_t>(state - keyboardStates);
  const bool changed = state->modifiers != modifiers || memcmp(state->codes, codes, sizeof(state->codes));
  ++keyboardSlotReports[state - keyboardStates];
  state->modifiers = modifiers;
  memcpy(state->codes, codes, sizeof(state->codes));
  const pm::KeyboardReport merged = pm::mergeKeyboardReports(keyboardStates);
  keys[0] = merged.modifiers;
  memcpy(keys + 1, merged.codes, sizeof(merged.codes));
  if (!pcMode) sendKeyboard();
  if (changed) Serial.printf("PM1 EVENT key slot=%u mod=%02x keys=%02x,%02x,%02x,%02x,%02x,%02x merged=%02x,%02x,%02x,%02x,%02x,%02x\n",
                             unsigned(slot), unsigned(modifiers), unsigned(codes[0]), unsigned(codes[1]),
                             unsigned(codes[2]), unsigned(codes[3]), unsigned(codes[4]), unsigned(codes[5]),
                             unsigned(keys[1]), unsigned(keys[2]), unsigned(keys[3]), unsigned(keys[4]),
                             unsigned(keys[5]), unsigned(keys[6]));
}

void onMouse(int16_t x, int16_t y, uint8_t buttons, int8_t wheel, void *) {
  ++mouseReports;
  bool changed = mouseButtons != buttons;
  mouseButtons = buttons;
  if (x || y) { ++mouseMotionReports; lastMouseDx = x; lastMouseDy = y; }
  if (changed) {
    ++mouseButtonChanges;
    lastMouseButtons = buttons;
    Serial.printf("PM1 EVENT mouse buttons=%02x dx=%d dy=%d wheel=%d\n", unsigned(buttons), int(x), int(y), int(wheel));
  }
  if (!pcMode && (changed || x || y)) sendMouse(x, y);
  mouse.clear();
}

void setup() {
  Serial.setRxBufferSize(2048);
  Serial.begin(pm::PcBaud);
  boardUart.setRxBufferSize(2048);
  boardUart.begin(pm::LinkBaud, SERIAL_8N1, pm::Rx, pm::Tx);
  for (size_t i = 0; i < KeyboardSlots; ++i) {
    USBHostHID.addDevice(&keyboards[i]);
    // Some keyboards/hubs freeze when the host writes Caps/Num/Scroll LED state.
    // Keep lock-key input reports enabled, but never send automatic LED output reports.
    keyboards[i].setLockHandling(false);
    keyboards[i].setNotifyOnChangeOnly(true);
    keyboards[i].setReportCallback(onKeys, &keyboardStates[i]);
  }
  mouse.registerWithHost();
  mouse.setReportCallback(onMouse, nullptr);
  hostReady = USBHost.begin();
  ++hostBeginAttempts;
  nextHostRetry = millis() + UsbHostRetryMs;
}

void loop() {
  const uint32_t loopStart = millis();
  if (loopCount && loopStart - lastLoopStart > maxLoopGap) maxLoopGap = loopStart - lastLoopStart;
  lastLoopStart = loopStart;
  ++loopCount;
  pcReader.read(Serial, [](uint8_t type, const uint8_t *data, size_t n) {
    if (type == pm::PC && n == 0) {
      lastPc = millis();
      if (!pcMode) sendBoard(pm::PC);
      pcMode = true;
    } else if (type == 'D' && n == 0 && !pcMode) {
      reportStatus();
    } else if (pcMode && ((type == pm::Touch && n == 6) || (type == pm::Clear && n == 0) ||
                         (type == pm::Config && n <= pm::Max))) {
      sendBoard(type, data, n);
    }
  });
  boardReader.read(boardUart, [](uint8_t type, const uint8_t *data, size_t n) {
    if (pcMode && type == pm::Ack && n == 1) pm::send(Serial, type, data, n);
  });
  const uint32_t now = millis();
  if (pcMode && now - lastPc >= pm::Timeout) {
    pcMode = false;
    sendBoard(pm::Local);
    sendKeyboard();
    sendMouse(0, 0);
  }
  if (now - lastMode >= pm::Heartbeat) {
    lastMode = now;
    sendBoard(pcMode ? pm::PC : pm::Local);
  }
  // USBHost.begin() can fail transiently during power-up (for example while
  // an externally powered hub is still coming online). Retry without needing
  // a serial-port reconnect, which otherwise may reset the ESP32.
  if (!hostReady && static_cast<int32_t>(now - nextHostRetry) >= 0) {
    hostReady = USBHost.begin();
    ++hostBeginAttempts;
    nextHostRetry = millis() + UsbHostRetryMs;
  }
  if (hostReady) {
    USBHost.task();
    bool anyKeyboard = false;
    for (size_t i = 0; i < KeyboardSlots; ++i) {
      const bool mounted = keyboards[i].mounted();
      if (mounted && !hadKeyboard[i]) {
        ++hidMounts;
        Serial.printf("PM1 EVENT hid_mount type=keyboard slot=%u addr=%u iface=%u\n",
                      unsigned(i), unsigned(keyboards[i].devAddr()), unsigned(keyboards[i].interfaceIndex()));
      }
      if (!mounted && hadKeyboard[i]) {
        ++hidUnmounts;
        Serial.printf("PM1 EVENT hid_unmount type=keyboard slot=%u\n", unsigned(i));
        keyboardStates[i] = {};
        const pm::KeyboardReport merged = pm::mergeKeyboardReports(keyboardStates);
        keys[0] = merged.modifiers;
        memcpy(keys + 1, merged.codes, sizeof(merged.codes));
        if (!pcMode) sendKeyboard();
      }
      hadKeyboard[i] = mounted;
      anyKeyboard |= mounted;
    }
    hadAnyKeyboard = anyKeyboard;
    bool m = mouse.mounted();
    if (m && !hadMouse) { ++hidMounts; Serial.println("PM1 EVENT hid_mount type=mouse"); }
    if (!m && hadMouse) {
      ++hidUnmounts;
      Serial.println("PM1 EVENT hid_unmount type=mouse");
      mouseButtons = 0;
      if (!pcMode) sendMouse(0, 0);
    }
    hadMouse = m;
  }
  if (!pcMode && now - lastSnapshot >= 100) {
    lastSnapshot = now;
    sendKeyboard();
    sendMouse(0, 0);
  }
  delay(1);
}
