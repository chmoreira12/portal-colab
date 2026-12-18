"""Run the API suite and reuse its disposable account in a real browser."""
from playwright.sync_api import expect, sync_playwright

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


if __name__ == "__main__":
    e2e.main()
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch()
        try:
            expect.set_options(timeout=15000)
            context = browser.new_context(viewport={"width": 1440, "height": 960})
            browser_flow(context.new_page())
            context.close()
            print("Chromium passed: guards, login, catalog, audit and logout.")
        finally:
            browser.close()
