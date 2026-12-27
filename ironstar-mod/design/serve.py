"""Serves the drawing of the Goliath Suit and saves what goliath.html makes (run save() there) into the mod's resources. Only on this computer: http://127.0.0.1:8793/goliath.html"""
import http.server, os
here = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(here, '..', 'src', 'main', 'resources', 'assets', 'ironstar'); LIB = os.path.join(here, '..', '..', 'armory-mod', 'design'); os.chdir(here)
class H(http.server.SimpleHTTPRequestHandler):
    def translate_path(s, p): p = p.split('?')[0]; return os.path.join(LIB, os.path.basename(p)) if p.startswith('/lib/') else super().translate_path(p)
    # everything lands in gear/, because gen.py empties textures/
    def do_POST(s):
        d, n = os.path.split(s.path.lstrip('/')); assert d in ('gear', 'textures/gear') and n.replace('_', '').replace('.', '').isalnum()
        to = os.path.join(RES, 'gear'); os.makedirs(to, exist_ok=True); open(os.path.join(to, n), 'wb').write(s.rfile.read(int(s.headers['Content-Length']))); s.send_response(200); s.end_headers()
    def end_headers(s): s.send_header('Cache-Control', 'no-store'); super().end_headers()
    def log_message(s, *a): pass
http.server.ThreadingHTTPServer(('127.0.0.1', 8793), H).serve_forever()
