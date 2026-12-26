import glob, sys, xml.etree.ElementTree as ET
for f in glob.glob(sys.argv[1] + "/*.xml"):
    root = ET.parse(f).getroot()
    for case in root.iter("testcase"):
        for bad in list(case.findall("failure")) + list(case.findall("error")):
            print("=== FAILED", case.get("classname"), case.get("name"), case.get("time"))
            print((bad.text or "")[:6000])
    out = (root.findtext("system-out") or "") + (root.findtext("system-err") or "")
    lines = [l for l in out.splitlines() if "DIAG52" in l]
    if lines:
        print("=== DIAG from", f)
        print("\n".join(lines[:600]))
