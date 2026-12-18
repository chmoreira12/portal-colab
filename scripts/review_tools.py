"""Render local support tools in the disposable end-to-end stack."""
import os
from pathlib import Path

from playwright.sync_api import expect, sync_playwright


def review(browser):
    page = browser.new_page(viewport={"width": 1600, "height": 1450})
    page.goto("http://127.0.0.1:8085/")
    expect(page.locator(".swagger-ui .opblock")).to_have_count(37)
    page.locator(".opblock-summary").first.click()
    expect(page.locator(".try-out")).to_have_count(0)
    page.screenshot(path="review/swagger.png")
    page.close()

    page = browser.new_page(viewport={"width": 1600, "height": 1450})
    login = page.request.post("http://127.0.0.1:3000/login", data={
        "user": "admin", "password": os.environ["GRAFANA_ADMIN_PASSWORD"]
    })
    assert login.ok, login.status
    page.goto("http://127.0.0.1:3000/d/portal-services/portal-services?from=now-5m&to=now&kiosk")
    for title in ("Coleta por serviço", "Threads ativas da JVM"):
        expect(page.get_by_text(title, exact=True).first).to_be_visible()
    page.wait_for_load_state("networkidle")
    page.screenshot(path="review/grafana.png", full_page=True)
    page.close()

    page = browser.new_page(viewport={"width": 1500, "height": 950})
    trace = Path("review/http-trace.txt").read_text().strip()
    page.goto("http://127.0.0.1:9411/zipkin/traces/" + trace)
    for service in ("api-gateway", "request-service"):
        expect(page.get_by_text(service, exact=False).first).to_be_visible()
    page.screenshot(path="review/zipkin.png", full_page=True)
    page.close()


if __name__ == "__main__":
    with sync_playwright() as playwright:
        expect.set_options(timeout=30000)
        browser = playwright.chromium.launch()
        try:
            review(browser)
        finally:
            browser.close()
