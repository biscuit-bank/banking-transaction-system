package com.depi.bank.ui.base;

import com.sun.net.httpserver.HttpServer;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.annotations.*;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base TestNG lifecycle class for Selenium 4 UI tests.
 * - Uses -DbaseUrl if provided (e.g. http://localhost:8080 when Spring Boot is running).
 * - Automatically probes http://localhost:8080/index.html; if unavailable, starts a lightweight
 *   embedded JDK HttpServer serving src/test/resources/ui so the suite always runs cleanly.
 * - Captures PNG screenshots on test failure under target/screenshots/.
 */
public abstract class BaseUiTest {

    protected static String baseUrl;
    private static HttpServer embeddedServer;

    protected WebDriver driver;

    @BeforeSuite(alwaysRun = true)
    public void resolveTargetBaseUrl() throws IOException {
        String configured = System.getProperty("baseUrl");
        if (configured != null && !configured.trim().isEmpty() && !configured.startsWith("${")) {
            baseUrl = configured.replaceAll("/+$", "");
            System.out.println("[BTS UI Suite] Using configured baseUrl: " + baseUrl);
            return;
        }

        if (isReachable("http://localhost:8080/index.html")) {
            baseUrl = "http://localhost:8080";
            System.out.println("[BTS UI Suite] Live Spring Boot server detected at " + baseUrl);
            return;
        }

        Path uiDir = Paths.get("src", "test", "resources", "ui").toAbsolutePath();
        embeddedServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        embeddedServer.createContext("/", exchange -> {
            String reqPath = exchange.getRequestURI().getPath();
            if ("/".equals(reqPath) || reqPath.isEmpty()) {
                reqPath = "/index.html";
            }
            Path filePath = uiDir.resolve(reqPath.substring(1)).normalize();
            if (!filePath.startsWith(uiDir) || !Files.exists(filePath) || Files.isDirectory(filePath)) {
                Path notFound = uiDir.resolve("404.html");
                byte[] bytes = Files.exists(notFound) ? Files.readAllBytes(notFound) : "404 Not Found".getBytes();
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(404, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            }
            byte[] bytes = Files.readAllBytes(filePath);
            String contentType = reqPath.endsWith(".js") ? "application/javascript; charset=UTF-8"
                    : reqPath.endsWith(".css") ? "text/css; charset=UTF-8"
                    : "text/html; charset=UTF-8";
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        embeddedServer.start();
        baseUrl = "http://127.0.0.1:" + embeddedServer.getAddress().getPort();
        System.out.println("[BTS UI Suite] Started embedded static UI server at " + baseUrl);
    }

    @AfterSuite(alwaysRun = true)
    public void stopEmbeddedServer() {
        if (embeddedServer != null) {
            embeddedServer.stop(0);
            embeddedServer = null;
        }
    }

    @BeforeMethod(alwaysRun = true)
    public void setUpDriver() {
        ChromeOptions options = new ChromeOptions();
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));
        if (headless) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1366,900");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");

        driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(20));
        if (!headless) {
            driver.manage().window().setSize(new Dimension(1366, 900));
        }
    }

    @AfterMethod(alwaysRun = true)
    public void tearDownDriver() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    public WebDriver getDriver() {
        return driver;
    }

    public String captureScreenshot(String testName) {
        if (driver == null) return null;
        try {
            Path dir = Paths.get("target", "screenshots");
            Files.createDirectories(dir);
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path out = dir.resolve(testName + "_" + ts + ".png");
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(out, png);
            return out.toAbsolutePath().toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean isReachable(String targetUrl) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(targetUrl).openConnection();
            conn.setConnectTimeout(1000);
            conn.setReadTimeout(1000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            return code >= 200 && code < 400;
        } catch (Exception e) {
            return false;
        }
    }
}
