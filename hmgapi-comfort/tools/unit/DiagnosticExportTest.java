package dev.lemoyne.comfort;
import java.io.*;
import java.util.Arrays;
public final class DiagnosticExportTest {
    static void check(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args)throws Exception {
        check(DiagnosticExport.registeredPath("/storage/usb0/ComfortLogs"));
        check(!DiagnosticExport.registeredPath("/storage/usb0/HMGAPI/ComfortLogs"));
        check(!DiagnosticExport.registeredPath("/storage/usb0/ComfortLogs/../other"));
        check(!DiagnosticExport.registeredPath("/data/ComfortLogs"));
        String a="1760000000000 I [hmgapi-comfort] first\n", b="1760000000001 W [hmgapi-comfort] second\n";
        byte[] selected=DiagnosticExport.daemonRecords("unrelated private output\n"+a+"system error\n"+b+"truncated");
        check(new String(selected,"UTF-8").equals(a+b));
        check(DiagnosticExport.daemonRecords(null).length==0);
        StringBuilder big=new StringBuilder();
        for(int i=0;i<5000;i++)big.append(a);
        check(DiagnosticExport.daemonRecords(big.toString()).length<=DiagnosticExport.DAEMON_LIMIT);
        String mounts="12 1 8:1 / /storage/usb0 rw - vfat /dev/a rw\n13 12 8:2 / /storage/usb0/nested rw - vfat /dev/b rw\n";
        check("12:8:1:/storage/usb0".equals(UsbMount.find(new BufferedReader(new StringReader(mounts)),"/storage/usb0/ComfortLogs")));
        check(UsbMount.find(new BufferedReader(new StringReader(mounts)),"/storage/usb0/nested/ComfortLogs")==null);
        check(DiagnosticExport.publish(Arrays.asList("/data/local"),new byte[0],new byte[0]).equals("No recorded Comfort diagnostics"));
        check(DiagnosticExport.publish(Arrays.asList("/data/local"),new byte[]{1},new byte[0]).equals("No writable Comfort USB folder"));
        System.out.println("DiagnosticExport tests passed");
    }
}
