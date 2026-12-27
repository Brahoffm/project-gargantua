"""Serves the drawings of the creatures and saves what belt_mobs.html makes (run save("whale") there) into the mod's resources. Only on this computer: http://127.0.0.1:8794/belt_mobs.html?n=whale"""
import http.server, os
here = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(here, '..', 'src', 'main', 'resources', 'assets', 'stellarmobs'); LIB = os.path.join(here, '..', '..', 'armory-mod', 'design'); os.chdir(here)
class H(http.server.SimpleHTTPRequestHandler):
    def translate_path(s, p): p = p.split('?')[0]; return os.path.join(LIB, os.path.basename(p)) if p.startswith('/lib/') else super().translate_path(p)
    def do_POST(s):
        d, n = os.path.split(s.path.lstrip('/')); assert d == 'creature' and n.replace('_', '').replace('.', '').isalnum()
        to = os.path.join(RES, 'creature'); os.makedirs(to, exist_ok=True); open(os.path.join(to, n), 'wb').write(s.rfile.read(int(s.headers['Content-Length']))); s.send_response(200); s.end_headers()
    def end_headers(s): s.send_header('Cache-Control', 'no-store'); super().end_headers()
    def log_message(s, *a): pass
http.server.ThreadingHTTPServer(('127.0.0.1', 8794), H).serve_forever()
