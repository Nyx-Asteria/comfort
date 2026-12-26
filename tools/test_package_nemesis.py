import configparser
import os
import subprocess
import time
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
            build(apk,icon,template,pkg,usb,"2.1.0-rc.3")
            with zipfile.ZipFile(pkg) as z:
                c=configparser.ConfigParser()
                c.read_string(z.read("NEMESIS.data").decode())
                self.assertEqual(c["nemesis"]["id"],PKG)
                self.assertEqual(c["nemesis"]["package-version"],"2.0.99.3")
                self.assertEqual(c["app.0"]["kind"],"apk")
                self.assertEqual(c["app.0"]["path"],"app/Comfort.apk")
                self.assertEqual(c["app.0"]["package"],"dev.lemoyne.comfort")
                self.assertEqual(c["app.0"]["component"],"dev.lemoyne.comfort/dev.lemoyne.comfort.MainActivity")
                self.assertNotIn("bin/open.sh",z.namelist())
                for h in ("preinstall","postinstall","preuninstall"):
                    hook=z.read(c["nemesis"][h]).decode()
                    self.assertNotRegex(hook,r"\bpm\s+(install|uninstall)\b")
                    self.assertNotRegex(hook,r"\bsetprop\b")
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
    def test_install_preflight(self):
        template=pathlib.Path(__file__).resolve().parents[1]/"nemesis"
        with tempfile.TemporaryDirectory() as d:
            d=pathlib.Path(d)
            (d/"app").mkdir()
            (d/"app/Comfort.apk").touch()
            (d/"getprop").write_text('#!/bin/sh\necho "$BOOTED"\n')
            (d/"pm").write_text('#!/bin/sh\n[ "$*" = "list packages dev.lemoyne.comfort" ] || exit 99\nprintf "%s" "$PM_OUTPUT"\nexit "$PM_STATUS"\n')
            for n in ("getprop","pm"): (d/n).chmod(0o755)
            env=dict(os.environ,PATH=str(d)+":"+os.environ["PATH"],ROOT="",BOOTED="1",PM_OUTPUT="",PM_STATUS="0")
            def run(**overrides):
                return subprocess.run(["sh",str(template/"scripts/preinstall.sh")],cwd=d,env=dict(env,**overrides),capture_output=True,text=True)
            self.assertEqual(run().returncode,0)
            self.assertNotEqual(run(BOOTED="0").returncode,0)
            existing=run(PM_OUTPUT="package:dev.lemoyne.comfort")
            self.assertNotEqual(existing.returncode,0)
            self.assertIn("remove it explicitly",existing.stdout)
            self.assertNotEqual(run(PM_OUTPUT="Error: package manager unavailable").returncode,0)
            self.assertNotEqual(run(PM_STATUS="1").returncode,0)

    def test_update_settings_handoff(self):
        template=pathlib.Path(__file__).resolve().parents[1]/"nemesis"
        with tempfile.TemporaryDirectory() as d:
            d=pathlib.Path(d)
            root=d/"root"
            old=d/"old"; new=d/"new"
            old.mkdir(); new.mkdir()
            (old/"standalone").mkdir()
            (old/"standalone/enabled").touch()
            (old/"state").mkdir()
            settings=b'{"watchdog_enabled":true,"watchdog_minutes":1,"app_theme":"hyundai_dark"}'
            (old/"state/settings.json").write_bytes(settings)
            (root/"data/nemesis").mkdir(parents=True)
            stage=root/"data/local/tmp/nemesis/stage"/PKG
            stage.mkdir(parents=True)
            (stage/"NEMESIS.data").write_text("[nemesis]\nid="+PKG+"\n")
            env=dict(os.environ,ROOT=str(root))
            subprocess.run(["sh",str(template/"scripts/preuninstall.sh")],cwd=old,env=env,check=True)
            self.assertFalse((old/"standalone/enabled").exists())
            self.assertEqual((root/"data/nemesis/nyx-comfort-settings.bak").read_bytes(),settings)
            subprocess.run(["sh",str(template/"scripts/postinstall.sh")],cwd=new,env=env,check=True)
            self.assertEqual((new/"state/settings.json").read_bytes(),settings)
            self.assertTrue((new/"standalone/enabled").exists())
            self.assertFalse((root/"data/nemesis/nyx-comfort-settings.bak").exists())

    def test_readiness_service_waits_and_starts(self):
        template=pathlib.Path(__file__).resolve().parents[1]/"nemesis"
        with tempfile.TemporaryDirectory() as d:
            d=pathlib.Path(d)
            for name in ("bin","app","standalone","state","run/dalvik-cache","fake"):
                (d/name).mkdir(parents=True)
            (d/"app/Comfort.apk").touch()
            (d/"state/settings.json").write_text("{}")
            env=dict(os.environ,PATH=str(d/"fake")+":"+os.environ["PATH"],TEST_DIR=str(d),BOOTCLASSPATH="fake")
            (d/"fake/getprop").write_text('#!/bin/sh\n[ -f "$TEST_DIR/booted" ] && echo 1 || echo 0\n')
            (d/"fake/pm").write_text('#!/bin/sh\n[ "$*" = "path dev.lemoyne.comfort" ] && [ -f "$TEST_DIR/registered" ] && echo package:/data/app/Comfort.apk\n')
            (d/"fake/app_process").write_text('#!/bin/sh\nprintf "%s\n" "$*" > "$TEST_DIR/started"\n')
            for name in ("getprop","pm","app_process"): (d/"fake"/name).chmod(0o755)
            test_script=(template/"bin/service.sh").read_text().replace("/system/bin/app_process",str(d/"fake/app_process")).replace("sleep 3","sleep 0.05")
            (d/"bin/service.sh").write_text(test_script)
            proc=subprocess.Popen(["sh",str(d/"bin/service.sh")],env=env)
            try:
                for step in ("booted","registered","standalone/enabled"):
                    time.sleep(0.15)
                    self.assertIsNone(proc.poll())
                    self.assertFalse((d/"started").exists())
                    (d/step).touch()
                self.assertEqual(proc.wait(timeout=5),0)
                self.assertIn("dev.lemoyne.comfort.CabinDaemon standalone",(d/"started").read_text())
            finally:
                if proc.poll() is None:
                    proc.terminate()
                    proc.wait(timeout=5)

if __name__=="__main__": unittest.main()
