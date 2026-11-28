"""Quickstart example for the ZonelyG Reseller Python SDK.

Run:
    ZONELYG_API_KEY=zlg_live_... python examples/quickstart.py
"""
import os
import sys

from zonelyg_reseller import ZonelyGApiError, ZonelyGClient


def main() -> None:
    api_key = os.environ.get("ZONELYG_API_KEY", "").strip()
    if not api_key:
        print("Set ZONELYG_API_KEY first.", file=sys.stderr)
        sys.exit(1)

    with ZonelyGClient(api_key=api_key) as client:
        me = client.account.get()
        print(f"Account: {me['username']} | Tier: {me['tier']} | Balance: ${me['balance_usd']}")

        services = client.services.list(limit=5)
        print(f"Available services ({services['total']} total):")
        for svc in services["items"]:
            print(f"  - {svc['slug']}: {svc['name']} (uid_check={svc['supports_uid_check']})")


if __name__ == "__main__":
    try:
        main()
    except ZonelyGApiError as err:
        print(f"ZonelyG API error [{err.code}] HTTP {err.http_status}: {err.api_message}", file=sys.stderr)
        sys.exit(1)
