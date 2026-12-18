"""Render local support tools in the disposable end-to-end stack."""
import os
from pathlib import Path

from playwright.sync_api import expect, sync_playwright


def capture(page, url, name, expected):
    page.on("pageerror", lambda error: print(name, "JavaScript:", error))
    page.on("requestfailed", lambda request: print(name, request.url.split("?")[0], request.failure))
    page.on("response", lambda response: print(name, response.status, response.url.split("?")[0])
            if response.status >= 400 else None)
    page.goto(url)
    try:
        for label in expected:
            expect(page.locator("body")).to_contain_text(label, ignore_case=True, timeout=20000)
    except AssertionError:
        print(f"{name}: inspect {page.url} in portal-review")
        print(page.locator("body").inner_text()[:500])
        raise
    finally:
        page.evaluate("async () => { await document.fonts.ready }")
        page.screenshot(path=f"review/{name}.png", full_page=True)
        page.close()


def review(browser):
    page = browser.new_page(viewport={"width": 1600, "height": 1450})
    page.goto("http://127.0.0.1:8085/")
    expect(page.locator(".swagger-ui .opblock")).to_have_count(37)
    page.locator(".opblock-summary").first.click()
    expect(page.locator(".opblock.is-open .responses-table")).to_be_visible()
    expect(page.locator(".try-out")).to_have_count(0)
    page.screenshot(path="review/swagger.png")
    page.close()

    page = browser.new_page(viewport={"width": 1600, "height": 1450})
    login = page.request.post("http://localhost:3000/login", data={
        "user": "admin", "password": os.environ["GRAFANA_ADMIN_PASSWORD"]
    })
    assert login.ok, login.status
    dashboard = page.request.get("http://localhost:3000/api/dashboards/uid/portal-services")
    assert dashboard.ok, dashboard.status
    path = dashboard.json()["meta"]["url"]
    capture(page, "http://localhost:3000" + path + "?from=now-5m&to=now",
            "grafana", ["Coleta por serviço", "Threads ativas da JVM"])

    page = browser.new_page(viewport={"width": 1500, "height": 950})
    trace = Path("review/http-trace.txt").read_text().strip()
    capture(page, "http://127.0.0.1:9411/zipkin/traces/" + trace,
            "zipkin", ["api-gateway", "request-service"])


if __name__ == "__main__":
    with sync_playwright() as playwright:
        expect.set_options(timeout=30000)
        # Grafana needs a recent browser. Use the stable Chrome on the Ubuntu runner.
        browser = playwright.chromium.launch(channel="chrome")
        print("Chrome", browser.version)
        try:
            review(browser)
        finally:
            browser.close()
