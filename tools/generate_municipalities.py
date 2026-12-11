"""Generate the offline catalogue from the reviewed ISTAT workbook and MIMIT registries."""

import argparse
from collections import Counter, defaultdict
from hashlib import sha256
import json
from pathlib import Path
import re
import unicodedata
from xml.etree import ElementTree
from zipfile import ZipFile


ISTAT_SHA256 = "83842076860450f7e482daecea6b7a769f5f93d0bf5b0d48802b44896d7a26d5"
REGISTRY_SHA256 = "8f0ab309fcdfa66003f182e2ada372df5236c8834652f184119545e0d2da2f46"
# Verbatim town IDs for all thirteen exceptions in docs/DATA_SOURCES.md.
EXCEPTIONS = {
    "005077": ["Montemagno"],
    "006113": ["Murisengo"],
    "013256": ["Ronago", "Uggiate-Trevano"],
    "017158": ["Puegnago sul Garda"],
    "018026": ["Albaredo Arnaboldi", "Campospinoso"],
    "021053": ["Montagna"],
    "024129": ["Castegnero", "Nanto"],
    "025075": ["Alano di Piave", "Quero Vas"],
    "028108": ["Carceri", "Vighizzolo d'Este"],
    "068033": ["Popoli"],
    "080053": ["Montebello Ionico"],
    "083100": ["Tripi"],
    "102017": ["Ionadi"],
}


def compact(value):
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"), sort_keys=True)


def normalized(name):
    folded = unicodedata.normalize("NFKD", name.casefold())
    return "".join(char for char in folded if char.isalnum())


def municipalities(workbook):
    if sha256(workbook.read_bytes()).hexdigest() != ISTAT_SHA256:
        raise ValueError("Unexpected ISTAT workbook edition")
    ns = {"s": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}
    with ZipFile(workbook) as archive:
        strings = ["".join(item.itertext()) for item in
                   ElementTree.fromstring(archive.read("xl/sharedStrings.xml"))]
        sheet = ElementTree.fromstring(archive.read("xl/worksheets/sheet1.xml"))
    for row in sheet.findall("s:sheetData/s:row", ns)[1:]:
        fields = {}
        for cell in row.findall("s:c", ns):
            column = cell.get("r").rstrip("0123456789")
            value = cell.findtext("s:v", namespaces=ns)
            if value is not None:
                fields[column] = strings[int(value)] if cell.get("t") == "s" else value
        if fields:
            yield (fields["E"], fields["F"], fields["G"], fields.get("H"),
                   fields["O"], fields["K"])


def registry(directory, name):
    return json.loads((directory / f"{name}.json").read_bytes())["results"]


def read_registries(directory):
    regions = {}
    routes = set()
    for region in registry(directory, "region"):
        region_id = int(region["id"])
        regions[normalized(region["description"])] = region_id
        for province in registry(directory, f"region-{region_id}"):
            code = province["id"]
            if not re.fullmatch("[A-Z]{2}", code):
                raise ValueError("Invalid province code")
            for row in registry(directory, code):
                route = (region_id, code, row["id"])
                if row["description"] != row["id"] or route in routes:
                    raise ValueError(f"Unexpected town record in {code}")
                routes.add(route)
    digest = sha256(compact([regions, sorted(routes)]).encode()).hexdigest()
    if digest != REGISTRY_SHA256:
        raise ValueError(f"Unreviewed MIMIT registry snapshot: {digest}")
    return regions, routes


def generate(directory):
    regions, routes = read_registries(directory)
    by_name = defaultdict(set)
    for region, province, town in routes:
        # Sardinia uses a different province division in the two sources.
        scope = None if region == 10 else province
        by_name[region, scope, normalized(town)].add((province, town))

    entries = {}
    assigned = set()
    labels = {}
    for code, official, italian, other, province, region_name in municipalities(directory / "istat.xlsx"):
        region = regions[normalized(region_name.split("/")[0])]
        labels[region] = region_name
        if code in EXCEPTIONS:
            keys = [(province, town) for town in EXCEPTIONS[code]]
        else:
            scope = None if region == 10 else province
            candidates = set()
            for name in (official, italian, other):
                if name:
                    candidates.update(by_name[region, scope, normalized(name)])
            if len(candidates) != 1:
                raise ValueError(f"Missing or ambiguous town for {code}")
            keys = list(candidates)
        for request_province, town in keys:
            route = (region, request_province, town)
            if route not in routes or route in assigned:
                raise ValueError(f"Missing or reused MIMIT tuple for {code}")
            assigned.add(route)
        if not re.fullmatch("[0-9]{6}", code) or code in entries:
            raise ValueError(f"Invalid or duplicate ISTAT code {code}")
        entries[code] = [code, official, italian, other, province, region, keys]

    if Counter(len(row[-1]) for row in entries.values()) != {1: 7889, 2: 5}:
        raise ValueError("Unexpected municipality counts")
    rows = ",\n".join(compact(entries[code]) for code in sorted(entries))
    return '{"version":1,"regions":' + compact(labels) + ',"places":[\n' + rows + '\n]}\n'


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("sources", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    args.output.write_bytes(generate(args.sources).encode("utf-8"))
