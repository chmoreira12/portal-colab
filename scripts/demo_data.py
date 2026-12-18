"""Fictitious data for an isolated, newly created Portal Colab database."""
import json
import secrets
import uuid
from datetime import date, timedelta
from urllib.request import Request, urlopen

URL = "http://127.0.0.1:4200"
ACCOUNTS = {"ADMIN": "admin@example.test", "MANAGER": "gerente@example.test",
            "COLLABORATOR": "colaborador@example.test"}


def api(path, token=None, body=None, method=None):
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode()
    request = Request(URL + "/api/" + path, data=data, headers=headers, method=method)
    with urlopen(request, timeout=20) as response:
        return json.load(response)


def login(role, password, initial=None):
    session = api("auth/login", body={"email": ACCOUNTS[role], "password": initial or password})
    if initial:
        if not session["passwordChangeRequired"]:
            raise RuntimeError("Expected a new account")
        session = api("auth/change-password", session["accessToken"],
                      {"currentPassword": initial, "newPassword": password})
    token = session["accessToken"]
    if api("auth/me", token)["role"] != role:
        raise RuntimeError("Unexpected role")
    return token


def seed(config):
    admin = login("ADMIN", config["DEMO_ADMIN"], config["PORTAL_ADMIN_PASSWORD"])
    department = api("admin/departments", admin, {"name": "Tecnologia"})["id"]
    api("admin/departments", admin, {"name": "Operações"})

    def professional(role, name, job, number):
        position = api("admin/positions", admin, {"name": job})["id"]
        temporary = secrets.token_hex(16)
        api("admin/employees", admin, {
            "id": str(uuid.uuid4()), "role": role, "fullName": name,
            "email": ACCOUNTS[role], "cpf": str(number) * 11,
            "registration": f"DEMO-00{number}", "password": temporary,
            "departmentId": department, "positionId": position
        })
        return login(role, config["DEMO_" + role], temporary)

    manager = professional("MANAGER", "Marina Duarte", "Gerente de tecnologia", 1)
    member = professional("COLLABORATOR", "Rafael Lima", "Analista de sistemas", 2)
    api("admin/announcements", admin, {
        "title": "Boas-vindas ao Portal Colab",
        "body": "Consulte seu calendário e acompanhe os pareceres em Requerimentos. Use somente dados fictícios."
    })

    def vacation(token, offset):
        start = (date.today() + timedelta(days=offset)).isoformat()
        return api("requests", token, {"type": "VACATION",
                   "vacationPeriods": [{"startDate": start, "days": 30}]})["id"]

    approved = vacation(member, 3)
    api(f"requests/{approved}/review", manager,
        {"decision": "APPROVED", "opinion": "Período confirmado com a equipe."}, "PUT")
    rejected = vacation(member, 60)
    api(f"requests/{rejected}/review", manager,
        {"decision": "REJECTED", "opinion": "Envie outra data para evitar conflito com a escala."}, "PUT")
    vacation(member, 110)
    vacation(manager, 45)


def verify(config):
    users = {role: login(role, config["DEMO_" + role]) for role in ACCOUNTS}
    history = api("requests/mine", users["COLLABORATOR"])
    if sorted(item["status"] for item in history) != ["APPROVED", "REJECTED", "SUBMITTED"]:
        raise RuntimeError("Unexpected demo history")
    for role in ("ADMIN", "MANAGER"):
        if len(api("requests/received", users[role])) != 1:
            raise RuntimeError("Unexpected queue for " + role)
    print("Demo verified: three profiles, two review queues and personal history.")
