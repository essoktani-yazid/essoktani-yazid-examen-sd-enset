#!/usr/bin/env python3
"""Exercise the public API on a running Compose deployment with synthetic fixtures."""
import argparse
import json
import time
from concurrent.futures import ThreadPoolExecutor
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
from uuid import uuid4


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:8090")
    args = parser.parse_args()
    base = args.base_url.rstrip("/")
    marker = uuid4().hex[:8]

    def request(path, method="GET", body=None):
        req = Request(base + path, method=method)
        if body is not None:
            req.data = json.dumps(body).encode("utf-8")
            req.add_header("Content-Type", "application/json")
        try:
            response = urlopen(req, timeout=42)
        except HTTPError as error:
            response = error
        with response:
            raw = response.read()
            if response.headers.get_content_type() in ("application/json", "application/problem+json"):
                return response.status, json.loads(raw)
            return response.status, raw.decode("utf-8")

    def expect(path, status, method="GET", body=None, code=None):
        actual, result = request(path, method, body)
        assert actual == status, f"{method} {path}: attendu {status}, reçu {actual} {result}"
        if code:
            assert result["code"] == code, result
        return result

    def eventually(path, predicate, seconds=25):
        deadline = time.monotonic() + seconds
        last = None
        while time.monotonic() < deadline:
            try:
                status, last = request(path)
                if status == 200 and predicate(last):
                    return last
            except (TimeoutError, URLError) as error:
                last = str(error)
            time.sleep(0.4)
        raise AssertionError(f"Projection ou service indisponible pour {path}: {last}")

    def step(message):
        print(f"PASS  {message}", flush=True)

    assert "Rivage Banque" in expect("/", 200)
    eventually("/api/beneficiaries", lambda value: isinstance(value, list), seconds=60)
    eventually("/api/transfers", lambda value: isinstance(value, list), seconds=60)
    step("Frontend Nginx, Gateway et découverte Eureka")

    person = dict(lastName=f"Smoke-{marker}", firstName="Lina", personType="INDIVIDUAL")
    expect("/api/beneficiaries", 422, "POST", dict(person, rib="123456789012345678901235"), "INVALID_RIB")
    expect("/api/beneficiaries", 400, "POST", dict(person, rib=""))
    beneficiary_id = expect("/api/beneficiaries", 202, "POST", dict(person, rib="123456789012345678901234"))["id"]
    beneficiary = eventually(f"/api/beneficiaries/{beneficiary_id}", lambda item: item["id"] == beneficiary_id)
    assert beneficiary["lastName"] == person["lastName"]
    assert beneficiary["rib"] == "123456789012345678901234"
    step("RIB invalide refusé, événement accepté et bénéficiaire projeté")

    transfer = dict(beneficiaryId=beneficiary_id, sourceRib="123456789012345678901428",
                    description=f"Test {marker}", type="NORMAL")
    expect("/api/transfers", 422, "POST", dict(transfer, amount="100.00"), "INVALID_AMOUNT")
    expect("/api/transfers", 422, "POST", dict(transfer, amount="5000.01"), "INSUFFICIENT_BALANCE")
    expect("/api/transfers", 422, "POST", dict(transfer, amount="275.00", beneficiaryId=str(uuid4())))
    step("Seuil de 100 DH, solde insuffisant et bénéficiaire absent refusés")

    def create_transfer(amount, kind, description):
        response = expect("/api/transfers", 202, "POST",
                          dict(transfer, amount=amount, type=kind, description=f"{description} {marker}"))
        path = f"/api/transfers/{response['id']}"
        record = eventually(path, lambda item: item["status"] == "PENDING")
        assert record["amount"] == float(amount) and record["type"] == kind
        return path

    executed = create_transfer("275.00", "NORMAL", "Exécution")
    canceled = create_transfer("310.00", "INSTANT", "Annulation")
    rejected = create_transfer("5000.00", "NORMAL", "Rejet")
    pending = create_transfer("100.01", "INSTANT", "En attente")
    for path, status in ((executed, "EXECUTED"), (canceled, "CANCELED"), (rejected, "REJECTED")):
        expect(path + "/status", 202, "PATCH", dict(status=status))
        eventually(path, lambda item: item["status"] == status)
        expect(path + "/status", 409, "PATCH", dict(status="PENDING"), "INVALID_TRANSITION")
    step("Types normal et instantané, trois états terminaux et réouverture interdite")

    racing = create_transfer("240.00", "NORMAL", "Concurrence")
    with ThreadPoolExecutor(max_workers=2) as workers:
        results = list(workers.map(lambda status: request(racing + "/status", "PATCH", dict(status=status)),
                                   ("EXECUTED", "CANCELED")))
    assert sorted(status for status, _ in results) == [202, 409], results
    eventually(racing, lambda item: item["status"] in {"EXECUTED", "CANCELED"})
    step("Deux commandes concurrentes, une seule transition acceptée")

    expect(f"/api/transfers/{uuid4()}/status", 404, "PATCH", dict(status="EXECUTED"))
    assert expect(pending, 200)["status"] == "PENDING"
    chat = expect("/api/chat", 200, "POST", dict(message="Fais un récapitulatif"))
    assert chat["sources"] == ["list_beneficiaries", "list_transfers"] and chat["mode"] == "MCP", chat
    assert "bénéficiaire" in chat["answer"] and "virement" in chat["answer"], chat
    assert transfer["sourceRib"] not in chat["answer"] and "123456789012345678901234" not in chat["answer"]
    chat = expect("/api/chat", 200, "POST", dict(message="Quels sont les virements en attente ?"))
    assert chat["sources"] == ["list_transfers"] and "en attente" in chat["answer"], chat
    step("Assistant intégré aux deux serveurs MCP, filtrage par état et absence des RIB")

    step(f"Parcours de bout en bout réussi ({marker})")


if __name__ == "__main__":
    main()
