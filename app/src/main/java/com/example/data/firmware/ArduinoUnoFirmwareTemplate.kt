package com.example.data.firmware

import com.example.data.model.JointConfig

object ArduinoUnoFirmwareTemplate {

    fun getArduinoSourceCode(
        joints: List<JointConfig>,
        hc05RxPin: Int = 2,
        hc05TxPin: Int = 4,
        baudRate: Int = 9600
    ): String {
        val j1 = joints.getOrNull(0)
        val j2 = joints.getOrNull(1)
        val j3 = joints.getOrNull(2)
        val j4 = joints.getOrNull(3)
        val j5 = joints.getOrNull(4)
        val j6 = joints.getOrNull(5)

        val pinsStr = listOf(
            j1?.arduinoPin ?: 3,
            j2?.arduinoPin ?: 5,
            j3?.arduinoPin ?: 6,
            j4?.arduinoPin ?: 9,
            j5?.arduinoPin ?: 10,
            j6?.arduinoPin ?: 11
        ).joinToString(", ")

        val minStr = listOf(
            j1?.minAngle ?: 0,
            j2?.minAngle ?: 15,
            j3?.minAngle ?: 10,
            j4?.minAngle ?: 0,
            j5?.minAngle ?: 0,
            j6?.minAngle ?: 10
        ).joinToString(", ")

        val maxStr = listOf(
            j1?.maxAngle ?: 180,
            j2?.maxAngle ?: 165,
            j3?.maxAngle ?: 170,
            j4?.maxAngle ?: 180,
            j5?.maxAngle ?: 180,
            j6?.maxAngle ?: 90
        ).joinToString(", ")

        val homeStr = listOf(
            j1?.homeAngle ?: 90,
            j2?.homeAngle ?: 90,
            j3?.homeAngle ?: 90,
            j4?.homeAngle ?: 90,
            j5?.homeAngle ?: 90,
            j6?.homeAngle ?: 30
        ).joinToString(", ")

        return """
/*
 * ==============================================================================
 * ARM CONTROL PRO - Arduino Uno 6-DOF Robotic Arm Firmware
 * Compatible 100% with ARM CONTROL PRO Android App (Bluetooth HC-05 SPP)
 * ==============================================================================
 * HARDWARE COMPONENTS:
 *  - Arduino Uno (ATmega328P) + Sensor Shield V5 / Breadboard
 *  - HC-05 Bluetooth Module (9600 bps default)
 *  - Voltage Divider on HC-05 RX: 1K Ohm (Arduino TX -> RX) & 2K Ohm (RX -> GND)
 *  - 3x MG996R Servos: J1 (Base), J2 (Shoulder), J3 (Elbow)
 *  - 3x SG90 Micro Servos: J4 (Wrist Pitch), J5 (Wrist Rotation), J6 (Gripper)
 *  - External 5V Power Supply / 2x 18650 Li-ion Batteries + Buck Regulator + Switch
 *
 * CRITICAL POWER & WIRING SAFETY:
 *  1. NEVER power MG996R or SG90 servos from the Arduino Uno 5V pin.
 *  2. Use an external 5V (min 5A) supply for all 6 servo +VCC rails.
 *  3. Connect External Power GND <-> Arduino Uno GND <-> HC-05 GND (Common Ground).
 *  4. Install an On/Off Switch on the main battery/servo +VCC line.
 * ==============================================================================
 */

#include <Servo.h>
#include <SoftwareSerial.h>

// --- Bluetooth HC-05 SoftwareSerial Pins ---
// Arduino D$hc05RxPin (RX) <--- HC-05 TX (Direct connection)
// Arduino D$hc05TxPin (TX) ---> [1K Ohm] ---> HC-05 RX ---> [2K Ohm] ---> GND
const int BT_RX_PIN = $hc05RxPin;
const int BT_TX_PIN = $hc05TxPin;
SoftwareSerial btSerial(BT_RX_PIN, BT_TX_PIN);

// --- 6 Servo Configuration ---
// J1: MG996R Base     | J2: MG996R Shoulder | J3: MG996R Elbow
// J4: SG90 Wrist      | J5: SG90 Wrist Rot  | J6: SG90 Gripper
const int NUM_JOINTS = 6;
const int SERVO_PINS[NUM_JOINTS]  = {$pinsStr};
int minAngles[NUM_JOINTS]         = {$minStr};
int maxAngles[NUM_JOINTS]         = {$maxStr};
int homeAngles[NUM_JOINTS]        = {$homeStr};

// Servo type flags (true = MG996R high-torque, false = SG90 micro servo)
const bool IS_MG996R[NUM_JOINTS]  = {true, true, true, false, false, false};

Servo servos[NUM_JOINTS];

// Current & Target Angles (initialized safely to Home Pose)
int currentAngles[NUM_JOINTS] = {$homeStr};
int targetAngles[NUM_JOINTS]  = {$homeStr};

// Motion Control & Safety State
bool isEmergencyStopped = false;
bool isAttached = false;
bool motionPendingDone = false;
int activeSequenceId = 0;
int motionSpeedPct = 60; // 10% to 100%

unsigned long lastStepTimeMs = 0;
unsigned long stepIntervalMs = 15;

// Non-blocking serial receive buffer (zero dynamic heap allocation)
const int RX_BUF_SIZE = 96;
char rxBuffer[RX_BUF_SIZE];
int rxIndex = 0;

void attachServosSafely() {
    if (isAttached) return;
    for (int i = 0; i < NUM_JOINTS; i++) {
        int safeAngle = constrain(currentAngles[i], minAngles[i], maxAngles[i]);
        currentAngles[i] = safeAngle;
        // Write angle BEFORE attach to prevent random startup twitching
        servos[i].write(safeAngle);
        // MG996R & SG90 safe pulse range (544us - 2400us)
        servos[i].attach(SERVO_PINS[i], 544, 2400);
        // Stagger attach to reduce battery inrush current spike
        delay(60);
    }
    isAttached = true;
}

void detachAllServos() {
    for (int i = 0; i < NUM_JOINTS; i++) {
        if (servos[i].attached()) {
            servos[i].detach();
        }
    }
    isAttached = false;
}

void sendAnglesSuffix() {
    for (int i = 0; i < NUM_JOINTS; i++) {
        btSerial.print(',');
        btSerial.print(currentAngles[i]);
    }
    btSerial.print('\n');
}

void sendStatusReply(const char* stateLabel) {
    btSerial.print("STATUS,");
    btSerial.print(stateLabel);
    btSerial.print(',');
    btSerial.print(isEmergencyStopped ? 1 : 0);
    sendAnglesSuffix();
}

void sendAckReply(const char* prefix, int seqId, const int* angles) {
    btSerial.print(prefix);
    btSerial.print(',');
    btSerial.print(seqId);
    for (int i = 0; i < NUM_JOINTS; i++) {
        btSerial.print(',');
        btSerial.print(angles[i]);
    }
    btSerial.print('\n');
}

void sendErrorReply(int seqId, const char* reason) {
    btSerial.print("ERR,");
    btSerial.print(seqId);
    btSerial.print(',');
    btSerial.print(reason);
    btSerial.print('\n');
}

void updateStepInterval(int speedPct) {
    motionSpeedPct = constrain(speedPct, 10, 100);
    // Map 100% -> 6ms/deg (fast), 10% -> 45ms/deg (slow & smooth)
    stepIntervalMs = map(motionSpeedPct, 10, 100, 45, 6);
}

void handleParsedLine(char* line) {
    if (strlen(line) == 0) return;

    char* cmd = strtok(line, ",");
    if (cmd == NULL) return;

    // 1. PING: Request current status and joint synchronization
    if (strcmp(cmd, "PING") == 0) {
        sendStatusReply(isEmergencyStopped ? "ESTOP" : "READY");
        return;
    }

    // 2. ESTOP: Immediate hardware PWM detach
    if (strcmp(cmd, "ESTOP") == 0) {
        isEmergencyStopped = true;
        motionPendingDone = false;
        for (int i = 0; i < NUM_JOINTS; i++) {
            targetAngles[i] = currentAngles[i];
        }
        detachAllServos();
        Serial.println(F("[ESTOP] All 6 servos detached!"));
        sendStatusReply("ESTOP");
        return;
    }

    // 3. RESUME: Clear emergency stop and re-attach servos at current position
    if (strcmp(cmd, "RESUME") == 0) {
        isEmergencyStopped = false;
        attachServosSafely();
        Serial.println(F("[RESUME] Servos re-attached safely."));
        sendStatusReply("READY");
        return;
    }

    // 4. LIMITS,<idx>,<min>,<max>: Update mechanical angle limits on Arduino
    if (strcmp(cmd, "LIMITS") == 0) {
        char* tokIdx = strtok(NULL, ",");
        char* tokMin = strtok(NULL, ",");
        char* tokMax = strtok(NULL, ",");
        if (tokIdx && tokMin && tokMax) {
            int idx = atoi(tokIdx);
            int minA = constrain(atoi(tokMin), 0, 180);
            int maxA = constrain(atoi(tokMax), 0, 180);
            if (idx >= 0 && idx < NUM_JOINTS && minA < maxA) {
                minAngles[idx] = minA;
                maxAngles[idx] = maxA;
                sendAckReply("ACK", 0, currentAngles);
                return;
            }
        }
        sendErrorReply(0, "INVALID_LIMITS");
        return;
    }

    // 5. SET,<seqId>,<speed>,<a1>,<a2>,<a3>,<a4>,<a5>,<a6>
    if (strcmp(cmd, "SET") == 0) {
        char* tokSeq = strtok(NULL, ",");
        char* tokSpd = strtok(NULL, ",");
        if (!tokSeq || !tokSpd) {
            sendErrorReply(0, "INVALID_ARGS");
            return;
        }
        int seqId = atoi(tokSeq);
        int speed = atoi(tokSpd);

        if (isEmergencyStopped) {
            sendErrorReply(seqId, "ESTOP_ACTIVE");
            return;
        }

        int parsed[NUM_JOINTS];
        for (int i = 0; i < NUM_JOINTS; i++) {
            char* tokA = strtok(NULL, ",");
            if (!tokA) {
                sendErrorReply(seqId, "INVALID_ARGS");
                return;
            }
            int val = atoi(tokA);
            if (val < 0 || val > 180) {
                sendErrorReply(seqId, "OUT_OF_RANGE");
                return;
            }
            parsed[i] = constrain(val, minAngles[i], maxAngles[i]);
        }

        if (!isAttached) {
            attachServosSafely();
        }

        updateStepInterval(speed);
        activeSequenceId = seqId;
        for (int i = 0; i < NUM_JOINTS; i++) {
            targetAngles[i] = parsed[i];
        }
        motionPendingDone = true;

        sendAckReply("ACK", seqId, targetAngles);
        return;
    }

    // 6. HOME,<speed>,<h1>,<h2>,<h3>,<h4>,<h5>,<h6>
    if (strcmp(cmd, "HOME") == 0) {
        char* tokSpd = strtok(NULL, ",");
        int speed = tokSpd ? atoi(tokSpd) : 50;

        if (isEmergencyStopped) {
            sendErrorReply(0, "ESTOP_ACTIVE");
            return;
        }

        int parsed[NUM_JOINTS];
        for (int i = 0; i < NUM_JOINTS; i++) {
            char* tokA = strtok(NULL, ",");
            int val = tokA ? atoi(tokA) : homeAngles[i];
            parsed[i] = constrain(val, minAngles[i], maxAngles[i]);
            homeAngles[i] = parsed[i];
            targetAngles[i] = parsed[i];
        }

        if (!isAttached) {
            attachServosSafely();
        }

        updateStepInterval(speed);
        activeSequenceId = 0;
        motionPendingDone = true;

        sendAckReply("ACK", 0, targetAngles);
        return;
    }

    sendErrorReply(0, "UNKNOWN_CMD");
}

void processBluetoothInput() {
    while (btSerial.available() > 0) {
        char c = (char)btSerial.read();
        if (c == '\r') continue;
        if (c == '\n') {
            rxBuffer[rxIndex] = '\0';
            handleParsedLine(rxBuffer);
            rxIndex = 0;
        } else if (rxIndex < RX_BUF_SIZE - 1) {
            rxBuffer[rxIndex++] = c;
        } else {
            // Buffer overflow protection: reset line
            rxIndex = 0;
            sendErrorReply(0, "LINE_OVERFLOW");
        }
    }
}

void processGradualServoMotion() {
    if (isEmergencyStopped || !isAttached) return;

    unsigned long now = millis();
    if (now - lastStepTimeMs < stepIntervalMs) return;
    lastStepTimeMs = now;

    bool allReached = true;
    for (int i = 0; i < NUM_JOINTS; i++) {
        if (currentAngles[i] != targetAngles[i]) {
            allReached = false;
            // MG996R moves 1 deg per tick for torque stability; SG90 can move 1-2 deg when fast
            int stepSize = (!IS_MG996R[i] && motionSpeedPct >= 85) ? 2 : 1;

            if (currentAngles[i] < targetAngles[i]) {
                currentAngles[i] = min(currentAngles[i] + stepSize, targetAngles[i]);
            } else {
                currentAngles[i] = max(currentAngles[i] - stepSize, targetAngles[i]);
            }
            servos[i].write(currentAngles[i]);
        }
    }

    if (allReached && motionPendingDone) {
        motionPendingDone = false;
        sendAckReply("DONE", activeSequenceId, currentAngles);
    }
}

void setup() {
    Serial.begin(115200);
    btSerial.begin($baudRate);

    Serial.println(F("=========================================="));
    Serial.println(F(" ARM CONTROL PRO - Arduino Uno 6-DOF Boot "));
    Serial.println(F("=========================================="));

    // Safely attach all 6 servos initialized to Home angles (no random jumps)
    attachServosSafely();

    Serial.println(F("Bluetooth HC-05 ready at $baudRate bps."));
    sendStatusReply("READY");
}

void loop() {
    processBluetoothInput();
    processGradualServoMotion();
}
""".trimIndent()
    }
}
