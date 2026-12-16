package dev.casteels.site;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The finished site of target/roq/ as CloudFront serves it: /x/ and /x answer x/index.html (infra/function.js), an
 * unknown address answers 404.html with status 404, and every answer carries the security policy of the live site
 * (src/test/resources/live/csp.txt). The browser tests tagged "built-site" run against it, after the generator and
 * Pagefind ran.
 */
final class BuiltSiteServer implements AutoCloseable {

    static final Path SITE = Path.of("target/roq");
    static final String CSP;

    static {
        try {
            CSP = Files.readString(SiteSupport.LIVE.resolve("csp.txt")).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final Map<String, String> TYPES = Map.ofEntries(Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("css", "text/css"), Map.entry("js", "text/javascript"), Map.entry("json", "application/json"),
            Map.entry("xml", "application/xml"), Map.entry("txt", "text/plain"), Map.entry("webp", "image/webp"),
            Map.entry("png", "image/png"), Map.entry("jpg", "image/jpeg"), Map.entry("svg", "image/svg+xml"),
            Map.entry("ico", "image/x-icon"), Map.entry("wasm", "application/wasm"),
            Map.entry("webmanifest", "application/manifest+json"));

    private final HttpServer server;

    BuiltSiteServer() throws IOException {
        assertThat(SITE.resolve("pagefind/pagefind.js")).as("the built site with its search index: run the generator"
                + " and `npx pagefind --site target/roq` first").exists();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String uri = exchange.getRequestURI().getPath();
            String path = uri.endsWith("/") ? uri + "index.html" : uri.contains(".") ? uri : uri + "/index.html";
            Path file = SITE.resolve(path.substring(1)).normalize();
            int status = 200;
            if (!file.startsWith(SITE) || !Files.isRegularFile(file)) {
                file = SITE.resolve("404.html");
                status = 404;
            }
            String name = file.getFileName().toString();
            String extension = name.substring(name.lastIndexOf('.') + 1);
            byte[] body = Files.readAllBytes(file);
            exchange.getResponseHeaders().set("Content-Type", TYPES.getOrDefault(extension, "application/octet-stream"));
            exchange.getResponseHeaders().set("Content-Security-Policy", CSP);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    String url(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    @Override
    public void close() {
        server.stop(0);
    }

    /**
     * A browser context that keeps the visit on this machine: requests to the site go through, a request to another
     * host is recorded and aborted, or answered by {@code stubs} when it starts with one of its keys.
     */
    static BrowserContext context(Browser browser, List<String> outside, Map<String, String> stubs) {
        return context(browser, new Browser.NewContextOptions(), outside, stubs);
    }

    /**
     * The same, with options for the context, such as no JavaScript. A page of another local server, such as the
     * fixture site of a test, gets the security policy of the live site too.
     */
    static BrowserContext context(Browser browser, Browser.NewContextOptions options, List<String> outside,
            Map<String, String> stubs) {
        BrowserContext context = browser.newContext(options);
        context.route("**/*", route -> {
            String url = route.request().url();
            if (url.startsWith("http://127.0.0.1:") && "document".equals(route.request().resourceType())) {
                com.microsoft.playwright.APIResponse response = route.fetch();
                Map<String, String> headers = new java.util.HashMap<>(response.headers());
                headers.putIfAbsent("content-security-policy", CSP);
                route.fulfill(new com.microsoft.playwright.Route.FulfillOptions().setResponse(response)
                        .setHeaders(headers));
                return;
            }
            if (url.startsWith("http://127.0.0.1:") || url.startsWith("data:")) {
                route.resume();
                return;
            }
            outside.add(url);
            for (Map.Entry<String, String> stub : stubs.entrySet()) {
                if (url.startsWith(stub.getKey())) {
                    // The page loads it with crossorigin="anonymous", so the answer needs the CORS header too.
                    route.fulfill(new com.microsoft.playwright.Route.FulfillOptions().setStatus(200)
                            .setContentType("text/javascript").setHeaders(Map.of("Access-Control-Allow-Origin", "*"))
                            .setBody(stub.getValue()));
                    return;
                }
            }
            route.abort();
        });
        // Every violation of the security policy, as the page reports it.
        context.addInitScript("window.__cspViolations = [];"
                + "document.addEventListener('securitypolicyviolation', e => window.__cspViolations.push("
                + "e.violatedDirective + ' ' + e.blockedURI));");
        return context;
    }

    @SuppressWarnings("unchecked")
    static List<String> violations(Page page) {
        return (List<String>) page.evaluate("window.__cspViolations");
    }

    static Browser launch(Playwright playwright) {
        return playwright.chromium().launch();
    }
}
