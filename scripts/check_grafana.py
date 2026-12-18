"""Check the optional local Grafana overlay after the API smoke test."""
import base64
import json
import os
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

from check_metrics import EXPECTED

BASE = "http://127.0.0.1:3000"
DASHBOARD = "/api/dashboards/uid/portal-services"
SOURCE = "portal-prometheus"


def get(path, authenticated=True):
    request = Request(BASE + path)
    if authenticated:
        credentials = "admin:" + os.environ["GRAFANA_ADMIN_PASSWORD"]
        token = base64.b64encode(credentials.encode()).decode()
        request.add_header("Authorization", "Basic " + token)
    with urlopen(request, timeout=8) as response:
        return json.load(response)


def verify():
    dashboard = get(DASHBOARD)["dashboard"]
    try:
        get(DASHBOARD, authenticated=False)
    except HTTPError as error:
        if error.code != 401:
            raise
    else:
        raise AssertionError("Dashboard allowed anonymous access")

    panels = dashboard["panels"]
    if {panel["id"] for panel in panels} != set(range(1, 9)):
        raise AssertionError("Unexpected dashboard panels")
    for panel in panels:
        target = panel["targets"][0]
        if target["datasource"]["uid"] != SOURCE:
            raise AssertionError("Unexpected Prometheus data source")
        query = urlencode({"query": target["expr"]})
        response = get(f"/api/datasources/proxy/uid/{SOURCE}/api/v1/query?{query}")
        if response["status"] != "success":
            raise AssertionError("Query failed: " + panel["title"])
        rows = response["data"]["result"]
        services = {row["metric"]["service"] for row in rows}
        if panel["id"] in (1, 2, 6, 7, 8) and services != EXPECTED:
            return False
        if panel["id"] == 1 and any(float(row["value"][1]) != 1 for row in rows):
            return False
        if panel["id"] in (3, 4, 5) and "api-gateway" not in services:
            return False
    return True


if __name__ == "__main__":
    deadline = time.monotonic() + 90
    while True:
        try:
            # Keep an HTTP series active even when the API smoke test was short.
            try:
                with urlopen("http://127.0.0.1:8080/api/admin/employees", timeout=5):
                    raise AssertionError("Anonymous employee access")
            except HTTPError as error:
                if error.code != 401:
                    raise
            if verify():
                print("Grafana verified: authentication, five targets and eight queries.")
                break
        except URLError as error:
            print("Waiting for Grafana:", error.reason)
        if time.monotonic() >= deadline:
            raise AssertionError("Grafana did not return the expected series")
        time.sleep(5)
