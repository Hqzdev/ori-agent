"""Serve the defense guide and the current checkout on the loopback interface."""
import argparse
import ast
import json
import re
import subprocess
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlsplit

SITE = Path(__file__).resolve().parent
ROOT = SITE.parent.parent
SOURCE_LIMIT = 512 * 1024
TEXT_TYPES = set("swift java kt kts py js jsx ts tsx mjs cjs css html json yaml yml md sql sh xml plist toml txt properties gitignore gradle pbxproj h m c cpp svg lock resolved xcscheme entitlements xcconfig".split())
SOURCE_NAMES = {"Dockerfile", "Caddyfile", "Makefile", "LICENSE", "gradlew", ".env.example"}
STATIC = {"": "index.html", "index.html": "index.html", "trainer/": "trainer/index.html",
          "trainer/index.html": "trainer/index.html", "study.css": "study.css", "study.js": "study.js",
          "lessons.js": "lessons.js", "notes.js": "notes.js", "trainer.js": "trainer.js"}
DECLARATIONS = {
    ".swift": r"\b(?:func|class|struct|enum|protocol|actor|typealias|extension)\s+(\w+)|\b(init)\s*(?:[?!])?\(",
    ".java": r"\b(?:class|record|interface|enum)\s+(\w+)|^\s*(?:(?:public|private|protected|static|final|abstract|synchronized|default)\s+)*(?:[\w.<>,\[\]?]+\s+)+(\w+)\s*\([^;]*",
    ".js": r"\b(?:function\s*\*?|class)\s+(\w+)|\b(?:const|let)\s+(\w+)\s*=\s*(?:async\s*)?(?:\([^;]*?\)|\w+)\s*=>",
    ".ts": r"\b(?:interface|type|enum)\s+(\w+)|\b(?:function\s*\*?|class)\s+(\w+)|\b(?:const|let)\s+(\w+)\s*=\s*(?:async\s*)?(?:\([^;]*?\)|\w+)\s*=>",
    ".sh": r"^\s*(?:function\s+)?([\w-]+)\s*\(\s*\)\s*\{",
}
DECLARATIONS = {ext: re.compile(pattern) for ext, pattern in DECLARATIONS.items()}
for ext, base in {".jsx": ".js", ".mjs": ".js", ".cjs": ".js", ".tsx": ".ts"}.items():
    DECLARATIONS[ext] = DECLARATIONS[base]
TYPE_DECLARATION = re.compile(r"^(?:class|struct|enum|protocol|actor|typealias|extension|record|interface|type)\s")
CONTROL = {"if", "for", "while", "switch", "catch", "return", "throw", "new", "super", "this"}


class Checkout:
    def __init__(self):
        self.paths = self.tracked_paths()

    @staticmethod
    def git(*args):
        return subprocess.check_output(["git", "-C", str(ROOT), *args])

    def tracked_paths(self):
        paths = self.git("ls-files", "-z").decode().split("\0")
        return {path for path in paths if path and (ROOT / path).is_file()}

    @staticmethod
    def source(path):
        candidate = ROOT / path
        if candidate.resolve() != candidate or not candidate.is_file():
            return None
        if candidate.suffix.lstrip(".").lower() not in TEXT_TYPES and candidate.name not in SOURCE_NAMES:
            return None
        try:
            if candidate.stat().st_size > SOURCE_LIMIT:
                return None
            return candidate.read_text(encoding="utf-8")
        except (OSError, UnicodeError):
            return None

    @staticmethod
    def symbols(path, source):
        ext = Path(path).suffix
        if ext == ".py":
            try:
                tree = ast.parse(source)
            except SyntaxError:
                return []
            declarations = (node for node in ast.walk(tree) if isinstance(node, (ast.ClassDef, ast.FunctionDef, ast.AsyncFunctionDef)))
            return [[node.lineno, node.name, "type" if isinstance(node, ast.ClassDef) else "function"]
                    for node in sorted(declarations, key=lambda node: node.lineno)]
        pattern = DECLARATIONS.get(ext)
        if not pattern:
            return []
        symbols = []
        for line, content in enumerate(source.splitlines(), 1):
            if content.lstrip().startswith(("//", "/*", "*", "#")):
                continue
            for match in pattern.finditer(content.split("//", 1)[0]):
                name = next(group for group in match.groups() if group)
                if name not in CONTROL and not content.lstrip().startswith(("return ", "throw ")):
                    kind = "type" if TYPE_DECLARATION.match(match.group()) else "function"
                    symbols.append([line, name, kind])
        return symbols

    def catalog(self):
        paths = self.tracked_paths()
        self.paths = paths
        records = []
        for path in sorted(paths):
            source = self.source(path)
            records.append({"path": path, "preview": source is not None,
                            "symbols": self.symbols(path, source) if source is not None else []})
        return {"revision": self.git("rev-parse", "--short", "HEAD").decode().strip(), "records": records}

    def read(self, path):
        return self.source(path) if path in self.paths else None


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        host = self.headers.get("Host", "").split(":", 1)[0]
        if host not in {"127.0.0.1", "localhost"}:
            self.send_error(403)
            return
        request = urlsplit(self.path)
        route = request.path.removeprefix("/").removeprefix("docs/defense/")
        if request.path == "/docs/defense" or route == "trainer":
            self.send_response(302)
            self.send_header("Location", request.path + "/")
            self.end_headers()
            return
        if route in STATIC:
            name = STATIC[route]
            kind = {"html": "text/html", "css": "text/css", "js": "text/javascript"}[name.rsplit(".", 1)[1]]
            self.respond((SITE / name).read_bytes(), kind)
        elif route == "api/catalog":
            self.respond(json.dumps(self.server.checkout.catalog(), ensure_ascii=False).encode(), "application/json")
        elif route == "api/source":
            path = parse_qs(request.query).get("path", [""])[0]
            source = self.server.checkout.read(path)
            if source is None:
                self.send_error(404)
            else:
                self.respond(source.encode(), "text/plain")
        else:
            self.send_error(404)

    def respond(self, data, kind):
        self.send_response(200)
        self.send_header("Content-Type", kind + "; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        try:
            self.wfile.write(data)
        except (BrokenPipeError, ConnectionResetError):
            pass


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=8765)
    args = parser.parse_args()
    with ThreadingHTTPServer(("127.0.0.1", args.port), Handler) as server:
        server.checkout = Checkout()
        print(f"Конспект:  http://127.0.0.1:{server.server_port}/", flush=True)
        print(f"Тренажёр:  http://127.0.0.1:{server.server_port}/trainer/", flush=True)
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass


if __name__ == "__main__":
    main()
