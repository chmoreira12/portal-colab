"""Run the API suite and reuse its disposable account in a real browser."""
from playwright.sync_api import expect, sync_playwright

from datetime import date, timedelta

import e2e


def sign_in(page, base, email=e2e.ADMIN_EMAIL):
    page.goto(base + "/audit")
    expect(page.get_by_role("heading", name="Bem-vindo")).to_be_visible()
    page.locator('input[autocomplete="username"]').fill(email)
    page.locator('input[autocomplete="current-password"]').fill(e2e.FINAL)
    with page.expect_response(lambda response: response.url.endswith("/api/auth/login")) as login:
        page.get_by_role("button", name="Entrar").click()
    assert login.value.status == 200, f"Login returned HTTP {login.value.status}"
    menu = page.get_by_role("navigation", name="Menu principal")
    expect(menu).to_be_visible()
    return menu


def browser_flow(page):
    menu = sign_in(page, e2e.BASE)
    expect(menu.get_by_role("link", name="Minha equipe")).to_have_count(0)
    menu.get_by_role("link", name="Setores").click()
    name = "Browser-" + e2e.RUN
    field = page.get_by_label("Nome", exact=True)
    field.fill(name)
    page.get_by_role("button", name="Cadastrar").click()
    row = page.get_by_role("row").filter(has_text=name)
    row.get_by_role("button", name="Renomear").click()
    field.fill(name + "-edited")
    page.get_by_role("button", name="Salvar alteração").click()
    expect(page.get_by_role("cell", name=name + "-edited", exact=True)).to_be_visible()
    menu.get_by_role("link", name="Auditoria").click()
    expect(page.locator("tbody tr").first).to_contain_text("Setor renomeado")
    expect(page.get_by_role("cell", name="Vínculo alterado")).to_be_visible()
    menu.get_by_role("link", name="Documentos").click()
    page.get_by_label("Título", exact=True).fill(name)
    blank = page.context.new_page()
    blank.set_content("<p>Portal Colab test document</p>")
    pdf = blank.pdf()
    blank.close()
    page.locator('input[type="file"]').set_input_files({
        "name": "sample.pdf", "mimeType": "application/pdf", "buffer": pdf
    })
    page.get_by_role("button", name="Publicar", exact=True).click()
    document = page.get_by_role("row").filter(has_text=name)
    with page.expect_download() as download:
        document.get_by_role("button", name="Baixar PDF").click()
    assert download.value.path().read_bytes() == pdf
    page.once("dialog", lambda dialog: dialog.accept())
    document.get_by_role("button", name="Desativar").click()
    expect(document).to_contain_text("Desativado")
    page.get_by_role("button", name="Sair").click()
    expect(page.get_by_role("heading", name="Bem-vindo")).to_be_visible()
    page.go_back()
    expect(page.get_by_role("navigation")).to_have_count(0)
    expect(page.get_by_role("heading", name="Bem-vindo")).to_be_visible()
    if e2e.BASE == "http://127.0.0.1:4200":
        sign_in(page, "http://localhost:4200")
        page.reload()
        expect(page.get_by_role("heading", name="Bem-vindo")).to_be_visible()


def request_flow(member, manager):
    member_menu = sign_in(member, e2e.BASE, e2e.employee_email("browser"))
    expect(member_menu.locator('a[href="/received"]')).to_have_count(0)
    expect(member_menu.locator('a[href="/users"]')).to_have_count(0)
    member_menu.get_by_role("link", name="Requerimentos", exact=True).click()
    member.locator('select[formControlName="split"]').select_option("20+10")
    dates = member.locator('input[type="date"]')
    start = date.today() + timedelta(days=90)
    dates.nth(0).fill(start.isoformat())
    dates.nth(1).fill((start + timedelta(days=30)).isoformat())
    # Let the server commit, then simulate losing only the response.
    committed = {}

    def lose_response(route):
        response = route.fetch()
        committed["status"] = response.status
        committed["id"] = response.json().get("id")
        committed["key"] = route.request.header_value("Idempotency-Key")
        route.abort("failed")

    member.route("**/api/requests", lose_response, times=1)
    send = member.get_by_role("button", name="Enviar requerimento")
    send.click()
    expect(member.get_by_role("alert")).to_be_visible()
    assert committed["status"] == 201 and committed["id"] and committed["key"]
    with member.expect_response(lambda r: r.url.endswith("/api/requests")) as retry:
        send.click()
    assert retry.value.request.header_value("Idempotency-Key") == committed["key"]
    assert retry.value.status == 201 and retry.value.json()["id"] == committed["id"]
    expect(member.get_by_text("Requerimento enviado.", exact=True)).to_be_visible()
    details = member.locator("app-request-details")
    expect(details).to_have_count(1)
    expect(details).to_contain_text("Pendente")

    manager_menu = sign_in(manager, e2e.BASE, e2e.employee_email("first"))
    expect(manager_menu.locator('a[href="/users"]')).to_have_count(0)
    manager_menu.locator('a[href="/received"]').click()
    expect(manager.get_by_text("Solicitante: Test browser", exact=True)).to_be_visible()
    manager.get_by_role("button", name="Analisar", exact=True).click()
    manager.locator('select[formControlName="decision"]').select_option("APPROVED")
    confirm = manager.get_by_role("button", name="Confirmar decisão")
    expect(confirm).to_be_disabled()
    opinion = "Approved " + e2e.RUN
    manager.locator('textarea[formControlName="opinion"]').fill(opinion)
    manager.once("dialog", lambda dialog: dialog.accept())
    confirm.click()
    expect(manager.get_by_text("Decisão registrada.", exact=True)).to_be_visible()
    manager.locator("select").select_option("APPROVED")
    expect(manager.locator("app-request-details")).to_contain_text(opinion)
    expect(manager.get_by_role("button", name="Analisar", exact=True)).to_have_count(0)

    member.get_by_role("button", name="Atualizar", exact=True).click()
    expect(details).to_contain_text("Aprovado")
    expect(details).to_contain_text(opinion)
    reject_leave(member, manager, start + timedelta(days=60), opinion)


def reject_leave(member, manager, start, previous_opinion):
    reason = "Test leave " + e2e.RUN
    member.locator('select[formControlName="type"]').select_option("PATERNITY_LEAVE")
    member.locator('input[formControlName="startDate"]').fill(start.isoformat())
    member.locator('input[formControlName="endDate"]').fill((start + timedelta(days=4)).isoformat())
    member.locator('textarea[formControlName="justification"]').fill(reason)
    member.get_by_role("button", name="Enviar requerimento").click()
    details = member.locator("app-request-details")
    leave = details.filter(has_text=reason)
    expect(leave).to_contain_text("Pendente")
    expect(details).to_have_count(2)

    manager.locator("select").select_option("SUBMITTED")
    expect(manager.locator("app-request-details")).to_contain_text(reason)
    manager.get_by_role("button", name="Analisar", exact=True).click()
    manager.locator('select[formControlName="decision"]').select_option("REJECTED")
    opinion = "Rejected " + e2e.RUN
    manager.locator('textarea[formControlName="opinion"]').fill(opinion)
    confirm = manager.get_by_role("button", name="Confirmar decisão")
    manager.once("dialog", lambda dialog: dialog.dismiss())
    confirm.click()
    expect(confirm).to_be_enabled()
    manager.once("dialog", lambda dialog: dialog.accept())
    confirm.click()
    expect(manager.get_by_text("Decisão registrada.", exact=True)).to_be_visible()
    manager.locator("select").select_option("REJECTED")
    expect(manager.locator("app-request-details").filter(has_text=reason)).to_contain_text(opinion)
    expect(manager.get_by_role("button", name="Analisar", exact=True)).to_have_count(0)

    member.get_by_role("button", name="Atualizar", exact=True).click()
    expect(leave).to_contain_text("Rejeitado")
    expect(leave).to_contain_text(opinion)
    expect(details.filter(has_text=previous_opinion)).to_contain_text("Aprovado")
    expect(details).to_have_count(2)


def mobile_navigation(browser, role, email):
    page = browser.new_page(viewport={"width": 1440, "height": 960})
    menu = sign_in(page, e2e.BASE, email)
    expect(page.locator(".metrics").first).to_be_visible()
    page.screenshot(path=f"review/{role}-desktop.png", full_page=True)
    links = menu.locator("a").evaluate_all("links => links.map(link => link.pathname)")
    page.set_viewport_size({"width": 360, "height": 800})
    toggle = page.locator(".mobile-menu")
    toggle.click()
    expect(menu).to_be_visible()
    page.keyboard.press("Escape")
    expect(menu).to_be_hidden()
    expect(toggle).to_be_focused()
    for path in links:
        toggle.click()
        menu.locator(f'a[href="{path}"]').click()
        expect(menu).to_be_hidden()
        expect(page).to_have_url(e2e.BASE + path)
        expect(page.locator("main h1").first).to_be_visible()
        expect(page.get_by_text("Carregando", exact=False)).to_have_count(0)
        if path == "/calendar":
            expect(page.get_by_text("Períodos do mês", exact=True)).to_be_visible()
        expect(page.get_by_role("alert")).to_have_count(0)
        assert page.evaluate("document.documentElement.scrollWidth <= innerWidth + 1"), (role, path)
        if path in ("/", "/calendar", "/received", "/users"):
            page.screenshot(path=f"review/{role}-{path[1:] or 'home'}.png", full_page=True)
    page.close()


if __name__ == "__main__":
    e2e.main(prepare_browser=True)
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch()
        try:
            expect.set_options(timeout=15000)
            context = browser.new_context(viewport={"width": 1440, "height": 960})
            browser_flow(context.new_page())
            context.close()
            request_flow(browser.new_page(), browser.new_page())
            mobile_navigation(browser, "admin", e2e.ADMIN_EMAIL)
            mobile_navigation(browser, "manager", e2e.employee_email("first"))
            mobile_navigation(browser, "member", e2e.employee_email("browser"))
            print("Chromium passed: administration, employee submissions, approval and rejection.")
        finally:
            browser.close()
