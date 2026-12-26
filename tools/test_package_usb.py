import pathlib
import tempfile
import unittest
import zipfile
from package_usb import package_usb

class UsbPackageTest(unittest.TestCase):
    def test_exact_inner_archive_and_name(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            src = root / "hmgapi-comfort-v2.0.0.zip"
            dst = root / "usb.zip"
            with zipfile.ZipFile(src, "w") as z:
                z.writestr("fixture", b"test signed-package bytes")
            package_usb(src, dst, "hmgapi-comfort", "2.0.0")
            with zipfile.ZipFile(dst) as z:
                self.assertEqual(z.namelist(), ["HMGAPI/updates/" + src.name])
                self.assertEqual(z.read(z.namelist()[0]), src.read_bytes())
            for mod, version in (("../bad", "2.0.0"), ("hmgapi-comfort", "2.0.1"), ("hmgapi-comfort","2.0.0-rc.bad")):
                with self.assertRaises(ValueError):
                    package_usb(src, dst, mod, version)
            with self.assertRaises(ValueError):
                package_usb(src, src, "hmgapi-comfort", "2.0.0")

if __name__ == "__main__":
    unittest.main()
