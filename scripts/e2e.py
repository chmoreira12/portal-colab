#!/usr/bin/env python3
"""Run only against an isolated development stack with disposable credentials."""
import concurrent.futures
import datetime
import json
import os
import threading
import time
import urllib.error
import urllib.request
import uuid

BASE = os.getenv("PORTAL_E2E_URL", "http://127.0.0.1:4200").rstrip("/")
ADMIN_EMAIL = os.environ["PORTAL_ADMIN_EMAIL"]
ADMIN_PASSWORD = os.environ["PORTAL_ADMIN_PASSWORD"]
RUN = uuid.uuid4().hex[:12]
TEMP = "Temporary-" + RUN
FINAL = "Changed-" + RUN


def call(method, path, token=None, body=None, expected=200, key=None):
    headers = {"Accept": "application/json"}
    if key is not None:
        headers["Idempotency-Key"] = key
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    request = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=25) as response:
            status, raw = response.status, response.read()
    except urllib.error.HTTPError as response:
        status, raw = response.code, response.read()
    allowed = (expected,) if isinstance(expected, int) else expected
    assert status in allowed, f"{method} {path}: HTTP {status}, expected {allowed}"
    return status, json.loads(raw) if raw and status < 400 else None


def api(method, path, token=None, body=None, expected=200):
    return call(method, path, token, body, expected)[1]


def login(email, password, require_change=True):
    response = api("POST", "/api/auth/login", body={"email": email, "password": password})
    token = response["accessToken"]
    if require_change:
        assert response["passwordChangeRequired"]
    if response["passwordChangeRequired"]:
        api("GET", "/api/auth/me", token, expected=(401, 403))
        token = api("POST", "/api/auth/change-password", token, {
            "currentPassword": password, "newPassword": FINAL
        })["accessToken"]
    return token


def eventually_notification(token, request_id, event_type):
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        matches = [n for n in api("GET", "/api/notifications", token)
                   if n["requestId"] == request_id and n["eventType"] == event_type]
        if matches:
            assert len(matches) == 1, "Duplicate notification"
            return matches[0]
        time.sleep(1)
    raise AssertionError(f"Timed out waiting for {event_type}")


def employee_email(label):
    return f"{label}-{RUN}@example.test"


def main(*, prepare_browser=False):
    with urllib.request.urlopen(BASE + "/", timeout=10) as response:
        assert response.status == 200
    admin = login(ADMIN_EMAIL, ADMIN_PASSWORD)
    api("GET", "/api/admin/employees", expected=401)
    api("GET", "/api/internal/accounts/" + str(uuid.uuid4()), admin, expected=404)

    def catalog(kind, name):
        return api("POST", "/api/admin/" + kind, admin, {"name": name + "-" + RUN}, 201)["id"]

    origin = catalog("departments", "Origin")
    destination = catalog("departments", "Destination")
    position = catalog("positions", "Analyst")

    def employee(label, role, department):
        identifier = str(uuid.uuid4())
        data = {"id": identifier, "email": employee_email(label),
                "fullName": "Test " + label, "cpf": str(uuid.uuid4().int % 10**11).zfill(11),
                "registration": label + "-" + RUN, "role": role,
                "departmentId": department, "positionId": position, "password": TEMP}
        profile = api("POST", "/api/admin/employees", admin, data)
        assert profile["id"] == identifier and profile["provisioned"]
        repeated = api("POST", "/api/admin/employees", admin, data)
        assert repeated["id"] == identifier and repeated["provisioned"]
        return identifier, login(data["email"], TEMP)

    _, first = employee("first", "MANAGER", origin)
    _, second = employee("second", "MANAGER", destination)
    member_id, member = employee("member", "COLLABORATOR", origin)
    for token in (first, member):
        for resource in ("audit", "employees", "employees/summary", "departments",
                         "positions", "announcements", "documents"):
            api("GET", "/api/admin/" + resource, token, expected=403)
    api("GET", "/api/employees/team", member, expected=403)
    api("GET", "/api/employees/request-context", member, expected=404)
    api("GET", f"/api/admin/employees/{member_id}/link", admin, expected=404)
    assert any(e["id"] == member_id for e in api("GET", "/api/employees/team", first))
    assert not any(e["id"] == member_id for e in api("GET", "/api/employees/team", second))

    start = (datetime.date.today() + datetime.timedelta(days=90)).isoformat()
    payload = {"type": "VACATION", "vacationPeriods": [{"startDate": start, "days": 30}]}
    key = str(uuid.uuid4())
    invalid = {"type": "VACATION", "vacationPeriods": [{"startDate": start, "days": 10}]}
    call("POST", "/api/requests", member, payload, 400, "invalid-key")
    call("POST", "/api/requests", member, invalid, 400, key)
    ready = threading.Barrier(2)

    def submit():
        ready.wait(timeout=10)
        return call("POST", "/api/requests", member, payload, 201, key)[1]["id"]

    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        attempts = [pool.submit(submit) for _ in range(2)]
        rid, replay_id = [attempt.result() for attempt in attempts]
    assert rid == replay_id
    assert [r["id"] for r in api("GET", "/api/requests/mine", member)] == [rid]
    changed = dict(payload, justification="Different content")
    call("POST", "/api/requests", member, changed, 409, key)
    event = eventually_notification(first, rid, "REQUEST_CREATED")
    api("PUT", "/api/notifications/" + event["eventId"] + "/read", first, expected=204)
    assert any(n["eventId"] == event["eventId"] and n["readAt"] is not None
               for n in api("GET", "/api/notifications", first))
    assert not any(n["requestId"] == rid for n in api("GET", "/api/notifications", second))

    review_path = "/api/requests/" + rid + "/review"
    review = {"decision": "APPROVED", "opinion": "Test approval"}
    api("PUT", review_path, second, review, 403)
    api("PUT", review_path, admin, review, 403)

    api("PUT", "/api/admin/employees/" + member_id + "/assignment", admin, {
        "departmentId": destination, "positionId": position,
        "previousDepartmentId": origin, "previousPositionId": position
    })
    assert not any(r["id"] == rid for r in api("GET", "/api/requests/received", first))
    assert any(r["id"] == rid for r in api("GET", "/api/requests/received", second))
    api("PUT", review_path, first, review, 403)
    assert api("GET", "/api/employees/me", member)["departmentId"] == destination

    barrier = threading.Barrier(2)

    def decide(decision):
        barrier.wait(timeout=10)
        return call("PUT", review_path, second, {"decision": decision, "opinion": "Test decision"}, (200, 409))

    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        one = pool.submit(decide, "APPROVED")
        two = pool.submit(decide, "REJECTED")
        outcomes = [one.result(), two.result()]
    assert sorted(status for status, _ in outcomes) == [200, 409]
    winner = next(body for status, body in outcomes if status == 200)
    request = next(r for r in api("GET", "/api/requests/mine", member) if r["id"] == rid)
    assert request["status"] == winner["status"]
    replay = call("POST", "/api/requests", member, payload, 201, key)[1]
    assert replay["id"] == rid and replay["status"] == winner["status"]
    notification = eventually_notification(member, rid, "REQUEST_" + winner["status"])
    assert [n["eventId"] for n in api("GET", "/api/notifications", member) if n["requestId"] == rid] == [notification["eventId"]]
    api("PUT", "/api/admin/employees/" + member_id + "/deactivate", admin)
    api("GET", "/api/requests/mine", member, expected=401)
    if prepare_browser:
        employee("browser", "COLLABORATOR", origin)
    print("E2E passed: real services, transfer, forbidden reviews, concurrent review, Kafka notification and deactivation.")


if __name__ == "__main__":
    main()
