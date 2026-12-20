
import unittest
import urllib.request
import urllib.error
import json
import uuid
import time

from datetime import datetime, timezone, timedelta

BASE_URL = "http://localhost:8080/api"


# HTTP request helper
def api(path, method="GET", data=None):

    request = urllib.request.Request(

        BASE_URL + path,

        data=json.dumps(data).encode()
        if data is not None else None,

        headers={"Content-Type": "application/json"},

        method=method
    )

    try:

        with urllib.request.urlopen(
                request, timeout=10) as response:

            return response.status, json.loads(
                response.read().decode()
            )

    except urllib.error.HTTPError as error:

        return error.code, json.loads(
            error.read().decode()
        )


# Generate event
def create_event(device_id, temperature, seconds_ago=0):

    timestamp = (
        datetime.now(timezone.utc)
        - timedelta(seconds=seconds_ago)
    ).isoformat(timespec="milliseconds").replace("+00:00", "Z")

    return {

        "eventId": str(uuid.uuid4()),

        "deviceId": device_id,

        "eventType": "TEMPERATURE",

        "timestamp": timestamp,

        "payload": {
            "temperature": temperature
        }
    }


class TestOpsPulse(unittest.TestCase):

    # Register a separate device for each test
    def setUp(self):

        self.device_id = "TEST-" + uuid.uuid4().hex[:10]

        status, response = api("/devices", "POST", {

            "deviceId": self.device_id,

            "name": "Automated Test Device",

            "location": "Test Location"
        })

        self.assertEqual(status, 201)


    # Test 1: Device registration
    def test_device_registration(self):

        status, device = api(
            "/devices/" + self.device_id
        )

        self.assertEqual(status, 200)

        self.assertEqual(
            device["deviceId"], self.device_id
        )

        self.assertEqual(
            device["status"], "OFFLINE"
        )


    # Test 2: Successful event ingestion
    def test_event_ingestion(self):

        event = create_event(self.device_id, 35)

        status, response = api(
            "/events", "POST", event
        )

        self.assertEqual(status, 202)

        status, device = api(
            "/devices/" + self.device_id
        )

        self.assertEqual(status, 200)

        self.assertEqual(device["status"], "ONLINE")


    # Test 3: Duplicate event prevention
    def test_duplicate_event(self):

        event = create_event(self.device_id, 45)

        status, response = api(
            "/events", "POST", event
        )

        self.assertEqual(status, 202)

        status, response = api(
            "/events", "POST", event
        )

        self.assertEqual(status, 200)

        self.assertTrue(response["duplicate"])


    # Test 4: Out-of-order event handling
    def test_out_of_order_event(self):

        newer = create_event(
            self.device_id, 90
        )

        older = create_event(
            self.device_id, 30, seconds_ago=60
        )

        status, _ = api("/events", "POST", newer)

        self.assertEqual(status, 202)

        status, _ = api("/events", "POST", older)

        self.assertEqual(status, 202)

        status, device = api(
            "/devices/" + self.device_id
        )

        self.assertEqual(status, 200)

        # Older event must not overwrite newer temperature
        self.assertEqual(
            device["latestTemperature"], 90
        )


    # Test 5: Invalid payload
    def test_invalid_payload(self):

        event = create_event(
            self.device_id, "invalid"
        )

        status, response = api(
            "/events", "POST", event
        )

        self.assertEqual(status, 400)


    # Test 6: Unknown device
    def test_unknown_device(self):

        event = create_event(
            "UNKNOWN-" + uuid.uuid4().hex[:10],
            50
        )

        status, response = api(
            "/events", "POST", event
        )

        self.assertEqual(status, 404)


    # Test 7: Duplicate device registration
    def test_duplicate_device(self):

        status, response = api("/devices", "POST", {

            "deviceId": self.device_id,

            "name": "Duplicate Device",

            "location": "Bangalore"
        })

        self.assertEqual(status, 409)


    # Test 8: Rule matching and incident lifecycle
    def test_incident_lifecycle(self):

        status, rule = api("/rules", "POST", {

            "name": "Automated Test Rule",

            "ruleType": "TEMPERATURE_THRESHOLD",

            "threshold": 70,

            "enabled": True
        })

        self.assertEqual(status, 201)

        rule_id = rule["id"]

        # Disable test rule when test finishes
        self.addCleanup(

            api,

            "/rules/" + str(rule_id) +
            "/status?enabled=false",

            "PATCH"
        )

        event = create_event(self.device_id, 100)

        status, _ = api("/events", "POST", event)

        self.assertEqual(status, 202)

        incident = None

        # Allow background scheduler time to process event
        deadline = time.monotonic() + 30

        while time.monotonic() < deadline:

            status, incidents = api(
                "/incidents/device/" + self.device_id
            )

            self.assertEqual(status, 200)

            incident = next(

                (i for i in incidents
                 if i["ruleId"] == rule_id),

                None
            )

            if incident:
                break

            time.sleep(1)

        self.assertIsNotNone(
            incident, "Incident was not created"
        )

        incident_id = str(incident["id"])

        self.assertEqual(
            incident["status"], "OPEN"
        )

        # Direct resolution must fail
        status, _ = api(
            "/incidents/" + incident_id + "/resolve",
            "PATCH"
        )

        self.assertEqual(status, 409)

        # Acknowledge
        status, updated = api(

            "/incidents/" + incident_id + "/acknowledge",

            "PATCH"
        )

        self.assertEqual(status, 200)

        self.assertEqual(
            updated["status"], "ACKNOWLEDGED"
        )

        # Resolve
        status, updated = api(

            "/incidents/" + incident_id + "/resolve",

            "PATCH"
        )

        self.assertEqual(status, 200)

        self.assertEqual(
            updated["status"], "RESOLVED"
        )


if __name__ == "__main__":

    unittest.main(verbosity=2)
