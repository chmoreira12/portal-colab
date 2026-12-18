"""Verify the local Compose monitoring overlay."""
import json
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import urlopen

EXPECTED = {"identity-service", "employee-service", "request-service",
            "notification-service", "api-gateway"}


def services(expression):
    query = urlencode({"query": expression})
    with urlopen("http://127.0.0.1:9090/api/v1/query?" + query, timeout=5) as response:
        return {row["metric"]["service"] for row in json.load(response)["data"]["result"]}


def main():
    try:
        with urlopen("http://127.0.0.1:8080/actuator/prometheus", timeout=5):
            raise AssertionError("Public gateway must not expose metrics")
    except HTTPError as error:
        if error.code != 404:
            raise

    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        try:
            healthy = services('up{job="portal"} == 1')
            jvm = services('jvm_memory_used_bytes{job="portal"}')
            if healthy == EXPECTED and jvm == EXPECTED:
                print("Prometheus collected JVM metrics from all five services.")
                return
            print("Missing targets:", sorted(EXPECTED - (healthy & jvm)))
        except URLError as error:
            print("Waiting for Prometheus:", error.reason)
        time.sleep(5)
    raise AssertionError("Incomplete Prometheus scrape")


if __name__ == "__main__":
    main()
