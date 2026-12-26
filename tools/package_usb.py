"""Wrap an already signed HMG-API package without changing its bytes."""
import argparse
import pathlib
import re
import zipfile

def package_usb(source, target, mod, version):
    if not re.fullmatch(r"[a-z0-9][a-z0-9_.-]*", mod):
        raise ValueError("Invalid mod ID")
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:-(?:alpha|beta|rc)\.[1-9][0-9]*)?", version):
        raise ValueError("Expected release or prerelease version")
    source, target = pathlib.Path(source), pathlib.Path(target)
    if source.resolve() == target.resolve():
        raise ValueError("Source and destination must differ")
    if source.name != f"{mod}-v{version}.zip" or not zipfile.is_zipfile(source):
        raise ValueError("Invalid source package")
    member = f"HMGAPI/updates/{mod}-v{version}.zip"
    data = source.read_bytes()
    with zipfile.ZipFile(target, "w", zipfile.ZIP_STORED) as archive:
        info = zipfile.ZipInfo(member, (2026, 1, 1, 0, 0, 0))
        info.compress_type = zipfile.ZIP_STORED
        info.external_attr = 0o644 << 16
        archive.writestr(info, data)
    with zipfile.ZipFile(target) as archive:
        if archive.namelist() != [member] or archive.read(member) != data:
            raise ValueError("USB wrapper failed byte-for-byte verification")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    for arg in ("source", "target", "mod", "version"):
        parser.add_argument(arg)
    args = parser.parse_args()
    package_usb(args.source, args.target, args.mod, args.version)
