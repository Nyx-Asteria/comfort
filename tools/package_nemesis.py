"""Build standalone Nemesis package + local USB wrap; no Store submission/signing."""
import argparse
import re
from pathlib import Path
import zipfile

PKG = "nyx.comfort.gen5w"

def numeric_version(version):
    # New package id: RC sequence starts at 2.0.99.1, final is 2.1.0.
    m = re.fullmatch(r"(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)\.([1-9]\d*))?", version)
    if not m:
        raise ValueError("Invalid version")
    a,b,c = map(int,m.groups()[:3])
    stage,n = m.groups()[3:]
    if not stage: return f"{a}.{b}.{c}"
    tag={"alpha":97,"beta":98,"rc":99}[stage]
    if c: return f"{a}.{b}.{c-1}.{tag}.{n}"
    if b: return f"{a}.{b-1}.{tag}.{n}"
    if a: return f"{a-1}.{tag}.{n}"
    raise ValueError("No prior version")

def add(z,name,content,executable=False):
    info=zipfile.ZipInfo(name,(2026,1,1,0,0,0))
    info.create_system=3
    info.external_attr=(0o100755 if executable else 0o100644)<<16
    info.compress_type=zipfile.ZIP_DEFLATED
    z.writestr(info,content)

def build(apk,icon,template,pkg,usb,version):
    apk,icon,template,pkg,usb=map(Path,(apk,icon,template,pkg,usb))
    if pkg.resolve()==usb.resolve(): raise ValueError("Output paths must differ")
    def render(path):
        return (template/path).read_text().replace("@VERSION@",version).replace("@PACKAGE_VERSION@",numeric_version(version)).encode()
    with zipfile.ZipFile(pkg,"w") as z:
        add(z,"NEMESIS.data",render("NEMESIS.data.in"))
        add(z,"app/Comfort.apk",apk.read_bytes())
        add(z,"icons/icon.png",icon.read_bytes())
        for path in ("bin/open.sh","bin/service.sh","scripts/preinstall.sh","scripts/postinstall.sh","scripts/preuninstall.sh"):
            add(z,path,(template/path).read_bytes(),True)
    member=f"packages/{PKG}.zip"
    with zipfile.ZipFile(usb,"w") as z:
        add(z,"NEMESIS.data",f"[nemesis]\nversion=1.1\ntype=install\npath={member}\n".encode())
        add(z,"README.txt",render("README.txt.in"))
        add(z,member,pkg.read_bytes())
    with zipfile.ZipFile(pkg) as z:
        assert z.testzip() is None
        assert z.read("app/Comfort.apk")==apk.read_bytes()
    with zipfile.ZipFile(usb) as z:
        assert z.testzip() is None
        assert z.read(member)==pkg.read_bytes()

if __name__=="__main__":
    p=argparse.ArgumentParser()
    for key in ("apk","icon","template","pkg","usb","version"): p.add_argument(key)
    build(**vars(p.parse_args()))
