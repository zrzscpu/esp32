#include <Arduino.h>
#include <cassert>
#include <iostream>
#include <map>
#include <string>

// Exercise the real BLE state machine without a radio or serial-port reset.
static uint32_t clockMs = 100;
static int bootLevel = 1;
uint32_t millis() { return clockMs; }
int digitalRead(int) { return bootLevel; }
#define LOW 0
class Stream {
public:
  int available() { return 0; }
  int read() { return 0; }
  void write(const uint8_t *, size_t) {}
};
class BLECharacteristic;
class BLEServer;
class BLECharacteristicCallbacks {
public:
  virtual void onRead(BLECharacteristic *) {}
  virtual void onWrite(BLECharacteristic *) {}
};
class BLEServerCallbacks {
public:
  virtual void onConnect(BLEServer *) {}
  virtual void onDisconnect(BLEServer *) {}
};
class BLE2902 {};
class BLEUUID {
public:
  std::string value;
  BLEUUID(const char *v) : value(v) {}
};
class BLECharacteristic {
public:
  enum { PROPERTY_WRITE = 1, PROPERTY_READ = 2, PROPERTY_NOTIFY = 4, PROPERTY_WRITE_NR = 8 };
  std::string value;
  void setCallbacks(BLECharacteristicCallbacks *) {}
  void addDescriptor(BLE2902 *) {}
  void setValue(const uint8_t *p, size_t n) { value.assign(reinterpret_cast<const char *>(p), n); }
  std::string getValue() { return value; }
  void notify() {}
};
static std::map<std::string, BLECharacteristic> characteristics;
class BLEService {
public:
  BLECharacteristic *createCharacteristic(const char *id, int) { return &characteristics[id]; }
  void start() {}
};
class BLEServer {
public:
  int count = 0;
  void setCallbacks(BLEServerCallbacks *) {}
  BLEService *createService(const char *) { static BLEService s; return &s; }
  int getConnectedCount() { return count; }
  uint16_t getConnId() { return 1; }
  void disconnect(uint16_t) { count = 0; }
};
class BLEAdvertisementData {
public:
  std::string uuid;
  void setFlags(int) {}
  void setCompleteServices(BLEUUID id) { uuid = id.value; }
};
class FakeAdvertising {
public:
  int starts = 0;
  std::string uuid;
  void setAdvertisementData(BLEAdvertisementData data) { uuid = data.uuid; }
  void start() { ++starts; }
};
static BLEServer fakeServer;
static FakeAdvertising advertising;
class BLEDevice {
public:
  static void init(const char *) {}
  static bool getInitialized() { return true; }
  static BLEServer *createServer() { return &fakeServer; }
  static FakeAdvertising *getAdvertising() { return &advertising; }
  static void stopAdvertising() {}
};
#define ESP_BLE_ADV_FLAG_GEN_DISC 1
#define ESP_BLE_ADV_FLAG_BREDR_NOT_SPT 2
#include "ConfigBluetooth.h"

int main() {
  auto &ble = configBluetooth;
  auto save = +[](const uint8_t *, size_t) { return true; };
  auto connect = [&] { fakeServer.count = 1; ble.onConnect(&fakeServer); };
  auto disconnect = [&] { fakeServer.count = 0; ble.onDisconnect(&fakeServer); };
  auto screen = [&] {
    auto &c = characteristics["3a1d0092-a002-4e58-b127-41811ba67308"];
    const uint8_t bytes[] = {1, 1, 0, 10, 64, 6};
    c.setValue(bytes, sizeof(bytes)); ble.onWrite(&c);
  };
  assert(ble.openCursor());
  connect(); screen();
  assert(ble.cursorScreen().width == 2560);
  clockMs += 1999;
  assert(ble.cursorScreen().width == 2560);
  ++clockMs;
  assert(ble.cursorScreen().width == 0);
  screen();
  for (int i = 0; i < 5; ++i) {
    const int before = advertising.starts;
    disconnect();
    assert(ble.cursorScreen().width == 0);
    ble.tick(save);
    assert(advertising.starts == before + 1);
    assert(advertising.uuid == "3a1d0090-a002-4e58-b127-41811ba67308");
    ble.tick(save);
    assert(advertising.starts == before + 1); // No advertising restart loop.
    connect(); screen();
    assert(ble.cursorScreen().width == 2560);
  }
  const int beforeClose = advertising.starts;
  ble.closeCursor(); disconnect(); ble.tick(save);
  assert(advertising.starts == beforeClose); // Explicit exit stays closed.
  bootLevel = LOW; ble.tick(save); clockMs += 2001; ble.tick(save);
  assert(advertising.uuid == "3a1d0080-a002-4e58-b127-41811ba67308");
  bootLevel = 1; ble.tick(save);
  connect(); disconnect(); ble.tick(save);
  assert(advertising.uuid == "3a1d0080-a002-4e58-b127-41811ba67308");
  std::cout << "PASS: repeated reconnect, heartbeat expiry/recovery, explicit close, config reconnect\n";
}
