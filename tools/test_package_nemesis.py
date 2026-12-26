import configparser
import pathlib
import tempfile
import unittest
import zipfile
from package_nemesis import build,numeric_version,PKG

class NemesisTest(unittest.TestCase):
    def test_archive(self):
        template=pathlib.Path(__file__).resolve().parents[1]/"nemesis"
        with tempfile.TemporaryDirectory() as d:
            d=pathlib.Path(d)
            apk,icon,pkg,usb=(d/x for x in ("apk","icon","pkg.zip","usb.zip"))
            apk.write_bytes(b"apk")
            icon.write_bytes(b"icon")
            build(apk,icon,template,pkg,usb,"2.1.0-rc.1")
            with zipfile.ZipFile(pkg) as z:
                c=configparser.ConfigParser()
                c.read_string(z.read("NEMESIS.data").decode())
                self.assertEqual(c["nemesis"]["id"],PKG)
                self.assertEqual(c["nemesis"]["package-version"],"2.0.99.1")
                self.assertEqual(c["service.0"]["uid"],"system")
                self.assertEqual(c["service.0"]["mode"],"restart")
                self.assertIn("!comfort.gen5w",c["nemesis"]["depends"])
                self.assertEqual(z.read("app/Comfort.apk"),b"apk")
                self.assertNotIn("mod/package.zip",z.namelist())
                for p in z.namelist():
                    if p.endswith(".sh"): self.assertEqual(z.getinfo(p).external_attr>>16 & 0o777,0o755)
            with zipfile.ZipFile(usb) as z:
                self.assertEqual(z.read(f"packages/{PKG}.zip"),pkg.read_bytes())
        self.assertEqual(numeric_version("2.1.0"),"2.1.0")
        with self.assertRaises(ValueError): numeric_version("invalid")
if __name__=="__main__": unittest.main()
