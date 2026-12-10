"""Exercise the actual Board 2 camera, button and profile functions on a host.

Extract complete production functions, replacing only hardware I/O with fakes.
No separate copy of the camera algorithm is maintained in this test.
"""
from pathlib import Path
import argparse
import shutil
import subprocess
import tempfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--compiler', default=shutil.which('g++'))
args = parser.parse_args()
if not args.compiler:
    parser.error('pass --compiler with the path to g++')
tests = Path(__file__).resolve().parent
source = (tests.parent / '板2_触摸板' / 'touch_board.ino').read_text(encoding='utf-8')


def function(signature):
    start = source.index(signature)
    opening = source.index('{', start)
    depth = 1
    end = opening + 1
    while depth:
        depth += (source[end] == '{') - (source[end] == '}')
        end += 1
    return source[start:end] + '\n'


types = source[source.index('struct Point'):source.index('Profile profile;')]
prelude = r'''
#include <algorithm>
#include <cassert>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <iostream>
#include <vector>
using std::min;
using std::max;
template<typename T> T constrain(T v, T lo, T hi) { return min(hi, max(lo, v)); }
namespace pm {
constexpr size_t Max = 384, CameraStartBytes = 8;
uint16_t u16(const uint8_t *p) { return p[0] | uint16_t(p[1]) << 8; }
}
constexpr uint16_t axisMax = 32767;
constexpr uint32_t cameraIdleMs = 80;
constexpr uint8_t MaxFreeLookKeys = 8, CursorToggleEscape = 0x29;
constexpr uint8_t headerSize = 27, maxActions = (pm::Max - headerSize) / 7;
'''
hardware = r'''
Profile profile{};
bool camera = false, medicineWheelActive = false;
int8_t activeFreeLook = -1;
Point pending{}, viewPoint{};
uint32_t now = 100, lastCameraMotion = 100, cameraIdleReleases = 0;
uint32_t millis() { return now; }
uint32_t randomState = 7;
long random(long limit) { randomState = 1664525 * randomState + 1013904223; return randomState % limit; }
bool held[256] = {}, keyArmed = true, mouseArmed = true;
uint8_t mouseButtons = 0, states[maxActions] = {}, tapCount = 0, tapQueue[maxActions] = {};
bool duplicateHeld[maxActions] = {};
bool keyDown(uint8_t key) { return held[key]; }
bool cursorToggleKey(uint8_t key) { return key == CursorToggleEscape; }
bool duplicateAction(uint8_t i) {
    for (uint8_t j = 0; j < profile.count; ++j)
        if (j != i && profile.actions[j].key == profile.actions[i].key) return true;
    return false;
}
Point actionPoint(const Binding &b) { return {float(b.x), float(b.y)}; }
struct Event { uint8_t type, id; Point point; };
std::vector<Event> events;
bool allowEmit = true, allowRelease = true;
bool emit(uint8_t type, uint8_t id, Point point) {
    if (!allowEmit) return false;
    events.push_back({type, id, point}); return true;
}
struct FakeTouch {
    bool tryReleaseContact(uint8_t id) {
        if (!allowRelease) return false;
        events.push_back({1, id, {}}); return true;
    }
} touch;
'''
checks = r'''
bool near(float a, float b) { return fabsf(a - b) < .1f; }
void reset() {
    profile = {};
    profile.width = 2560; profile.height = 1600;
    profile.low = {10000, 10000}; profile.high = {30000, 30000};
    profile.cameraStartLow = {15000, 16000}; profile.cameraStartHigh = {20000, 21000};
    profile.count = 3; profile.freeLookCount = 2;
    profile.freeLookKeys[0] = 9; profile.freeLookKeys[1] = 10;
    profile.actions[0] = {9, 2000, 3000, 3277};
    profile.actions[1] = {10, 27000, 4000, 6553};
    profile.actions[2] = {11, 5000, 22000, 0};
    camera = false; activeFreeLook = -1; medicineWheelActive = false;
    pending = {}; viewPoint = {}; now = lastCameraMotion = 100;
    mouseButtons = 0; keyArmed = mouseArmed = true;
    memset(held, 0, sizeof(held)); memset(states, 0, sizeof(states));
    memset(duplicateHeld, 0, sizeof(duplicateHeld)); tapCount = 0;
    events.clear(); allowEmit = allowRelease = true;
}
void randomStart() {
    reset();
    Point first{}; bool varied = false;
    for (int i = 0; i < 30; ++i) {
        pending = {200, -100}; lastCameraMotion = now;
        updateCamera();
        assert(camera && activeFreeLook == -1 && events.back().type == 0);
        assert(viewPoint.x >= 15000 && viewPoint.x <= 20000);
        assert(viewPoint.y >= 16000 && viewPoint.y <= 21000);
        if (!i) first = viewPoint;
        else varied |= !near(first.x, viewPoint.x) || !near(first.y, viewPoint.y);
        now += 81; updateCamera(); assert(!camera && events.back().type == 1);
    }
    assert(varied);
    // Ordinary view lifts at the edge and restarts while retaining motion.
    camera = true; viewPoint = profile.high; pending = {1000, 1000}; lastCameraMotion = now;
    updateCamera(); assert(!camera && near(pending.x, 1000));
    updateCamera(); assert(camera && viewPoint.x < profile.high.x);
}
void independentDrag() {
    reset(); held[9] = true;
    updateButtons(); assert(events.empty() && states[0] == 0 && tapCount == 0);
    updateCamera();
    assert(camera && activeFreeLook == 0 && events.size() == 1);
    assert(near(viewPoint.x, 2000) && near(viewPoint.y, 3000));
    // This anchor is outside the ordinary camera region; it must stay there.
    now += 30000; updateCamera(); assert(events.size() == 1 && camera);
    pending = {200, 300}; updateCamera();
    assert(near(viewPoint.x, 2200) && near(viewPoint.y, 3300));
    pending = {30000, 30000}; updateCamera();
    float dx = (viewPoint.x - 2000) * profile.width / axisMax;
    float dy = (viewPoint.y - 3000) * profile.height / axisMax;
    assert(near(sqrtf(dx*dx + dy*dy), 3277.f / axisMax * 1600));
    assert(camera && events.back().type == 2);
    // Returning mouse motion moves immediately away from the clamped boundary.
    float oldX = viewPoint.x; pending = {-50, 0}; updateCamera(); assert(viewPoint.x < oldX);
    held[9] = false; updateCamera(); assert(!camera && events.back().type == 1);
    pending = {100, 200}; lastCameraMotion = now; updateCamera();
    assert(camera && activeFreeLook == -1 && viewPoint.x >= 15000);
}
void keySwitchAndFailures() {
    reset(); held[10] = true; updateCamera();
    assert(activeFreeLook == 1 && near(viewPoint.x, 27000));
    held[9] = true; updateCamera(); assert(activeFreeLook == 1);
    held[10] = false; allowRelease = false; updateCamera();
    assert(camera && activeFreeLook == 1 && events.size() == 1);
    allowRelease = true; updateCamera(); assert(!camera && events.back().type == 1);
    updateCamera(); assert(activeFreeLook == 0 && near(viewPoint.x, 2000));
    held[11] = true; updateButtons();
    assert(events.back().id == 6 && states[2] == 1 && states[0] == 0);
    // Failed touch-down retries; a missing legacy anchor does not disable normal view.
    reset(); held[9] = true; allowEmit = false; updateCamera(); assert(!camera);
    allowEmit = true; updateCamera(); assert(camera && activeFreeLook == 0);
    reset(); profile.count = 0; held[9] = true; pending = {200, 100};
    updateCamera(); assert(camera && activeFreeLook == -1 && viewPoint.x >= 15000);
    // Release then repress always starts at the original configured center.
    reset(); held[9] = true; updateCamera(); pending = {100, 200}; updateCamera();
    held[9] = false; updateCamera(); held[9] = true; updateCamera();
    assert(near(viewPoint.x, 2000) && near(viewPoint.y, 3000));
}
void middleButtonMapping() {
    reset(); profile.count = 1; profile.freeLookCount = 0;
    profile.actions[0] = {0xB2, 8000, 9000, 0};
    // Left/right/side buttons must not activate the middle-button action.
    mouseButtons = 0x1B; updateButtons(); assert(events.empty());
    mouseButtons |= 4; updateButtons();
    assert(states[0] == 1 && events.size() == 1 && events.back().type == 0);
    updateButtons(); assert(events.size() == 1); // held, no repeat down
    mouseButtons &= ~4; updateButtons();
    assert(states[0] == 0 && events.back().type == 1);
    // The same key can instead act as a hold-to-drag free-look button.
    profile.freeLookCount = 1; profile.freeLookKeys[0] = 0xB2;
    events.clear(); mouseButtons = 4; updateButtons(); assert(events.empty());
    updateCamera(); assert(camera && activeFreeLook == 0 && near(viewPoint.x, 8000));
    pending = {100, 200}; updateCamera(); assert(near(viewPoint.x, 8100));
    mouseButtons = 0; updateCamera(); assert(!camera && events.back().type == 1);
}
void decodeChecks() {
    // Wire v15: ordinary random rectangle AND two free-look action centers.
    std::vector<uint8_t> bytes{15, 1};
    auto u16 = [&](uint16_t v) { bytes.push_back(v & 255); bytes.push_back(v >> 8); };
    u16(2560); u16(1600);
    for (uint8_t k : {26, 22, 4, 7}) bytes.push_back(k);
    for (uint16_t v : {6000, 22000, 3000, 10000, 10000, 30000, 30000, 1300}) u16(v);
    bytes.push_back(161); u16(16000);
    for (uint16_t v : {6000, 6000, 15000, 15000}) u16(v);
    bytes.push_back(2); bytes.push_back(9); bytes.push_back(10); bytes.push_back(2);
    bytes.push_back(9); u16(2000); u16(3000); u16(3277);
    bytes.push_back(10); u16(27000); u16(4000); u16(6553);
    Profile decoded{};
    assert(decodeProfile(bytes.data(), bytes.size(), decoded));
    assert(decoded.freeLookCount == 2 && decoded.count == 2);
    assert(decoded.actions[0].x == 2000 && decoded.actions[1].x == 27000);
    assert(decoded.actions[1].radius == 6553 && decoded.cameraStartLow.x > 10000);
    for (size_t size = 0; size < bytes.size(); ++size)
        assert(!decodeProfile(bytes.data(), size, decoded));
    auto invalid = bytes; invalid[48] = 9; // second action duplicates first anchor
    assert(!decodeProfile(invalid.data(), invalid.size(), decoded));
    invalid = bytes; invalid[38] = 26; // free-look key conflicts with joystick
    assert(!decodeProfile(invalid.data(), invalid.size(), decoded));
}
int main() {
    randomStart(); independentDrag(); keySwitchAndFailures(); middleButtonMapping(); decodeChecks();
    std::cout << "PASS: random camera starts, independent anchors, hold/drag/release, circular bounds, key switching, retries, normal actions, middle-button click/free-look, wire validation\n";
}
'''
functions = ''.join(function(signature) for signature in (
    'bool decodeProfile(', 'bool inputDown(', 'bool freeLookBinding(', 'int8_t requestedFreeLookAction(',
    'void updateButtons()', 'void updateCamera()'))
with tempfile.TemporaryDirectory(prefix='camera-tests-') as directory:
    temp = Path(directory)
    cpp, binary = temp / 'camera.cpp', temp / 'camera.exe'
    cpp.write_text(prelude + types + hardware + functions + checks, encoding='utf-8')
    subprocess.run([args.compiler, '-std=c++17', '-Wall', '-Wextra', '-Werror', '-static',
                    str(cpp), '-o', str(binary)], check=True, timeout=60)
    subprocess.run([str(binary)], check=True, timeout=10)
