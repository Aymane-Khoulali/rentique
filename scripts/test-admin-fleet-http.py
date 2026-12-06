#!/usr/bin/env python3
"""Run against a disposable Rentique deployment with active ADMIN, AGENT and CUSTOMER fixtures.

Pass the application URL and the three fixture emails in that order.
Set RENTIQUE_TEST_PASSWORD to the password shared by the fixtures.
"""
import html
import os
import re
import sys
import uuid
from http.cookiejar import CookieJar
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import HTTPRedirectHandler, HTTPCookieProcessor, Request, build_opener


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, request, response, code, message, headers, new_url):
        return None


def browser():
    return build_opener(NoRedirect(), HTTPCookieProcessor(CookieJar()))


def check(client, path, status, data=None):
    payload = None if data is None else urlencode(data).encode()
    try:
        response = client.open(Request(BASE + path, data=payload), timeout=15)
    except HTTPError as error:
        response = error
    with response:
        body = response.read().decode("utf-8")
        assert response.code == status, (path, response.code, status, body[:500])
        return body


def token(body):
    return re.search(r'name="_csrf"\s+value="([^"]+)"', body).group(1)


def login(email):
    client = browser()
    check(client, "/login", 302, {
        "_csrf": token(check(client, "/login", 200)),
        "email": email,
        "password": os.environ["RENTIQUE_TEST_PASSWORD"],
    })
    return client


def exercise(admin, agent, customer, anonymous, module, fields, updated, invalid):
    route = "/admin/" + module
    for client, denied in ((agent, 403), (customer, 403), (anonymous, 302)):
        check(client, route, denied)
        check(client, route, denied, {"action": "create", **fields})
    for alias in ("/" + module, route + "/", "/WEB-INF/views" + route + "/list.jsp"):
        check(admin, alias, 404)
        check(admin, alias, 404, {"action": "create", **fields})

    csrf = token(check(admin, route + "?action=new", 200))
    check(admin, route, 403, {"action": "create", **fields})
    check(admin, route, 403, {"action": "create", "_csrf": "wrong", **fields})

    def post(status, action, **parameters):
        return check(admin, route, status, {
            "_csrf": csrf, "action": action, **parameters,
        })

    assert 'role="alert"' in post(400, "create", **{**fields, **invalid})
    post(302, "create", **fields)
    listing = check(admin, route, 200)
    escaped_name = html.escape(fields["name"])
    row = re.search(r"<tr>\s*<td>" + re.escape(escaped_name) + r"</td>.*?</tr>", listing, re.S)
    assert row, escaped_name
    item_id = re.search(r'action=edit&amp;id=(\d+)', row.group()).group(1)
    assert html.escape(fields["name"]) in check(admin, route + "?action=edit&id=" + item_id, 200)
    assert 'role="alert"' in post(400, "create", **fields)

    for bad_id, status in (("bad", 400), ("-1", 400), ("9223372036854775807", 404)):
        check(admin, route + "?action=edit&id=" + bad_id, status)
        post(status, "update", id=bad_id, **updated)
        post(status, "deactivate", id=bad_id)

    post(302, "update", id=item_id, **updated)
    listing = check(admin, route + "?action=deactivate&id=" + item_id, 200)
    assert '<button type="submit" name="action" value="deactivate">' in listing
    post(302, "deactivate", id=item_id)
    listing = check(admin, route, 200)
    row = re.search(r"<tr>\s*<td>" + re.escape(updated["name"]) + r"</td>.*?</tr>", listing, re.S)
    assert row and "<td>Inactive</td>" in row.group()
    post(302, "activate", id=item_id)
    listing = check(admin, route, 200)
    row = re.search(r"<tr>\s*<td>" + re.escape(updated["name"]) + r"</td>.*?</tr>", listing, re.S)
    assert row and "<td>Active</td>" in row.group()
    for key in updated.keys() & {"kind", "dailyPrice", "description"}:
        assert html.escape(updated[key]) in row.group()
    print(module + ": HTTP checks passed")


if __name__ == "__main__":
    base, admin_email, agent_email, customer_email = sys.argv[1:]
    BASE = base.rstrip("/")
    admin, agent, customer = map(login, (admin_email, agent_email, customer_email))
    suffix = uuid.uuid4().hex[:12]
    exercise(admin, agent, customer, browser(), "categories",
             {"name": "Category <test> " + suffix, "description": "Initial"},
             {"name": "Updated category " + suffix, "description": "Updated description"},
             {"name": ""})
    exercise(admin, agent, customer, browser(), "equipment",
             {"name": "Equipment <test> " + suffix, "dailyPrice": "10.50", "kind": "PHYSICAL"},
             {"name": "Updated equipment " + suffix, "dailyPrice": "12.75", "kind": "SERVICE"},
             {"dailyPrice": "10.999"})
