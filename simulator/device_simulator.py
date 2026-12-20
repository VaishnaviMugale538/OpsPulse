
import urllib.request
import urllib.error
import json
import time
import uuid
import random
import os

from datetime import datetime, timezone
from pathlib import Path

BASE_URL = "http://localhost:8080/api"
DEVICE_ID = "DEV-SIM-001"

INTERVAL = 3
OFFLINE_DURATION = 75

BUFFER_FILE = Path(__file__).with_name("event_buffer.json")


# Generate UTC timestamp
def timestamp():
    return datetime.now(timezone.utc).isoformat(
        timespec="milliseconds"
    ).replace("+00:00", "Z")


# HTTP request helper
def request(path, method="GET", data=None):

    body = json.dumps(data).encode() if data is not None else None

    req = urllib.request.Request(
        BASE_URL + path,
        data=body,
        headers={"Content-Type": "application/json"},
        method=method
    )

    with urllib.request.urlopen(req, timeout=5) as response:

        result = json.loads(response.read().decode())

        return response.status, result


# Register simulator device
def register_device():

    try:

        request("/devices/" + DEVICE_ID)

        print("[DEVICE] Already registered:", DEVICE_ID)

    except urllib.error.HTTPError as error:

        if error.code != 404:
            raise

        request("/devices", "POST", {

            "deviceId": DEVICE_ID,
            "name": "Simulated Temperature Sensor",
            "location": "Bangalore"

        })

        print("[DEVICE] Registered:", DEVICE_ID)


# Load persisted offline events
def load_buffer():

    if BUFFER_FILE.exists():

        return json.loads(BUFFER_FILE.read_text())

    return []


buffer = load_buffer()


# Save buffered events safely
def save_buffer():

    temp_file = BUFFER_FILE.with_suffix(".tmp")

    temp_file.write_text(json.dumps(buffer, indent=2))

    os.replace(temp_file, BUFFER_FILE)


# Generate event with unique ID
def generate_event(event_type="TEMPERATURE", payload=None):

    if payload is None:

        payload = {
            "temperature": random.randint(25, 110)
        }

    return {

        "eventId": str(uuid.uuid4()),

        "deviceId": DEVICE_ID,

        "eventType": event_type,

        "timestamp": timestamp(),

        "payload": payload
    }


# Store event before attempting delivery
def queue_event(event):

    buffer.append(event)

    save_buffer()

    print("[BUFFER] Queued:", event["eventId"])


# Send event to Spring Boot
def send_event(event):

    try:

        status, response = request(

            "/events", "POST", event

        )

        if status in (200, 202):

            print(
                "[ACCEPTED]",
                event["eventId"],
                event["payload"],
                "Duplicate:",
                response.get("duplicate", False)
            )

            return True

    except Exception as error:

        print("[DELIVERY FAILED]", error)

    return False


# Replay buffered events
def replay_buffer(reverse=False):

    events = list(buffer)

    if reverse:

        events.reverse()

    accepted = []

    for event in events:

        if send_event(event):

            buffer.remove(event)

            save_buffer()

            accepted.append(event)

        else:

            print("[RETAINED] Event will be retried")

        time.sleep(0.1)

    return accepted


# Main simulation
def simulate():

    register_device()

    print("\n=== PHASE 1: DEVICE ONLINE ===")

    for temperature in [32, 45, 110, 115, 35]:

        event = generate_event(

            "TEMPERATURE",

            {"temperature": temperature}
        )

        queue_event(event)

        replay_buffer()

        time.sleep(INTERVAL)

    print("\n=== PHASE 2: DEVICE DISCONNECTED ===")

    print("Simulating offline for",
          OFFLINE_DURATION, "seconds")

    start = time.monotonic()

    while time.monotonic() - start < OFFLINE_DURATION:

        event = generate_event()

        queue_event(event)

        print(
            "[OFFLINE] Buffered:",
            event["payload"],
            "Total:",
            len(buffer)
        )

        time.sleep(INTERVAL)

    print("\n=== PHASE 3: DEVICE RECONNECTED ===")

    print("Replaying", len(buffer), "buffered events")

    # Newest event first, demonstrating out-of-order arrival
    accepted = replay_buffer(reverse=True)

    print("\n=== PHASE 4: DUPLICATE EVENT TEST ===")

    if accepted:

        # Reuse exactly the same event ID, timestamp and payload
        send_event(accepted[0])

    print("\n=== PHASE 5: LIVE DEVICE MONITORING ===")

    while True:

        event = generate_event()

        queue_event(event)

        replay_buffer()

        time.sleep(INTERVAL)


if __name__ == "__main__":

    try:

        simulate()

    except KeyboardInterrupt:

        save_buffer()

        print("\nSimulator stopped.")
        print("Remaining buffered events:", len(buffer))

    except Exception as error:

        print("Simulator error:", error)
