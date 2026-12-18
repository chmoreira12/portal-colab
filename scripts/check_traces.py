"""Check a completed API flow against the disposable Zipkin instance."""
import json
import os
from pathlib import Path
import re
import sys
import time
from collections import defaultdict
from urllib.error import HTTPError
from urllib.request import urlopen

STAGED = "Outbox event staged"
ACK = "Kafka send acknowledged"
PROCESSED = "Notification event processed"


def read_events(lines):
    events = defaultdict(dict)
    for line in lines:
        if not line.startswith("{"):
            continue
        entry = json.loads(line)
        message = entry.get("message")
        if message not in (STAGED, ACK, PROCESSED):
            continue
        if not re.fullmatch(r"[0-9a-f]{32}|[0-9a-f]{16}", entry.get("traceId", "")):
            raise AssertionError("Missing trace ID: " + message)
        if not re.fullmatch(r"[0-9a-f]{16}", entry.get("spanId", "")):
            raise AssertionError("Missing span ID: " + message)
        if {"authorization", "password", "justification", "opinion", "cpf", "payload"} & entry.keys():
            raise AssertionError("Unexpected event log field")
        events[entry["eventId"]][message] = entry
    return events


def spans(trace_id):
    try:
        with urlopen("http://127.0.0.1:9411/api/v2/trace/" + trace_id, timeout=5) as response:
            return json.load(response)
    except HTTPError as error:
        if error.code != 404:
            raise
        return []


def services(trace, kind):
    return {span["localEndpoint"]["serviceName"] for span in trace if span.get("kind") == kind}


def main():
    events = read_events(sys.stdin)
    completed = [steps for steps in events.values()
                 if {STAGED, ACK, PROCESSED} <= steps.keys()]
    types = {steps[STAGED]["eventType"] for steps in completed}
    if "REQUEST_CREATED" not in types or not types.intersection({"REQUEST_APPROVED", "REQUEST_REJECTED"}):
        raise AssertionError("Incomplete log correlation: " + str(types))
    steps = next(item for item in completed if item[STAGED]["eventType"] == "REQUEST_CREATED")
    expected = {"api-gateway", "request-service", "identity-service", "employee-service"}
    deadline = time.monotonic() + 60
    while True:
        http = spans(steps[STAGED]["traceId"])
        kafka = spans(steps[PROCESSED]["traceId"])
        servers = services(http, "SERVER")
        producers = services(kafka, "PRODUCER")
        consumers = services(kafka, "CONSUMER")
        if (expected <= servers and "request-service" in producers
                and "notification-service" in consumers):
            if output := os.environ.get("REVIEW_TRACE_FILE"):
                Path(output).write_text(steps[STAGED]["traceId"])
            print("Zipkin verified HTTP propagation, Kafka spans and event correlation.")
            return
        if time.monotonic() >= deadline:
            raise AssertionError(f"Unexpected trace services: {servers=} {producers=} {consumers=}")
        time.sleep(3)


if __name__ == "__main__":
    main()
