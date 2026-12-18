"""Small loopback-only read test against the demo. No production capacity claim."""
from concurrent.futures import ThreadPoolExecutor
from math import ceil
from statistics import median
from time import perf_counter

from demo import ENV, credentials
from demo_data import api, login


def main():
    if not ENV.exists():
        raise SystemExit("Inicie a demonstração primeiro.")
    token = login("COLLABORATOR", credentials()["DEMO_COLLABORATOR"])
    paths = ["employees/me", "requests/mine", "notifications", "announcements"]

    def read(path):
        start = perf_counter()
        api(path, token)
        return (perf_counter() - start) * 1000

    for path in paths:
        read(path)
    with ThreadPoolExecutor(max_workers=4) as pool:
        start = perf_counter()
        times = sorted(pool.map(read, paths * 15))
        elapsed = perf_counter() - start
    p95 = times[ceil(len(times) * .95) - 1]
    print(f"{len(times)} reads, 4 workers, {len(times)/elapsed:.1f} req/s, "
          f"median {median(times):.1f} ms, p95 {p95:.1f} ms, max {max(times):.1f} ms")


if __name__ == "__main__":
    main()
