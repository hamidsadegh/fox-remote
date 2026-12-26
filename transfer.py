"""Optional, temporary APK download for a trusted home network."""
import argparse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import ipaddress
from pathlib import Path
import socket
import threading

ROOT = Path(__file__).resolve().parent
NETWORKS = [ipaddress.ip_network(cidr) for cidr in ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")]


def local_address():
    # Ask the OS which interface has the default route. No datagram is sent.
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as route:
        route.connect(("192.0.2.1", 9))
        return route.getsockname()[0]


class Download(BaseHTTPRequestHandler):
    def do_HEAD(self):
        if self.path != "/" + self.server.filename:
            self.send_error(404)
            return
        self.send_response(200)
        self.send_header("Content-Type", "application/vnd.android.package-archive")
        self.send_header("Content-Disposition", "attachment; filename=" + self.server.filename)
        self.send_header("Content-Length", str(len(self.server.apk)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        if self.command == "GET":
            self.wfile.write(self.server.apk)

    do_GET = do_HEAD


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", help="Private IPv4 address of this computer")
    parser.add_argument("--dev", action="store_true", help="Serve the developer build")
    args = parser.parse_args()
    filename = "FoxRemote-dev.apk" if args.dev else "FoxRemote.apk"
    try:
        host = ipaddress.IPv4Address(args.host or local_address())
    except (OSError, ValueError):
        parser.error("Pass your computer's private IPv4 address with --host")
    if not any(host in network for network in NETWORKS):
        parser.error("Use --host with a private LAN address")
    if not (ROOT / filename).is_file():
        parser.error(f"{filename} is missing. Build first or specify --dev for a local build.")
    with ThreadingHTTPServer((str(host), 8788), Download) as server:
        server.filename = filename
        server.apk = (ROOT / filename).read_bytes()
        url = f"http://{host}:8788/{filename}"
        print("On your phone on the same Wi-Fi, open", url)
        try:
            import qrcode
        except ImportError:
            pass
        else:
            qr = qrcode.QRCode(border=3)
            qr.add_data(url)
            qr.print_ascii(invert=True)
        print("Stops automatically in five minutes. Press Ctrl+C to stop now.")
        timer = threading.Timer(300, server.shutdown)
        timer.start()
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass
        finally:
            timer.cancel()


if __name__ == "__main__":
    main()
