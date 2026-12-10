package civicai;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 20 headless-Chrome Selenium tests for the CivicAI web application. */
class CivicAiTests {

    static WebDriver driver;
    static WebDriverWait wait;
    static final String BASE = System.getenv().getOrDefault("APP_URL", "http://localhost:3000");
    static final String ADMIN_USER = System.getenv().getOrDefault("ADMIN_USER", "admin");
    static final String ADMIN_PASS = System.getenv().getOrDefault("ADMIN_PASSWORD", "CivicAdmin2026");

    @BeforeAll
    static void setUp() {
        ChromeOptions o = new ChromeOptions();
        o.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage",
                "--disable-gpu", "--window-size=1366,900");
        driver = new ChromeDriver(o);
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    @AfterAll
    static void tearDown() {
        if (driver != null) driver.quit();
    }

    // ---------- helpers ----------
    static void open(String hash) {
        driver.get(BASE + "/");
        driver.get(BASE + "/" + hash);
        driver.navigate().refresh();
    }

    static WebElement visible(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    static void freshLoginPage() {
        driver.get(BASE + "/");
        ((JavascriptExecutor) driver).executeScript("sessionStorage.clear();");
        driver.get(BASE + "/#/dashboard");
        driver.navigate().refresh();
        visible(By.id("lf"));
    }

    static void login(String user, String pass) {
        visible(By.id("u")).clear();
        driver.findElement(By.id("u")).sendKeys(user);
        driver.findElement(By.id("p")).clear();
        driver.findElement(By.id("p")).sendKeys(pass);
        driver.findElement(By.cssSelector("#lf button[type='submit'], #lf .btn.primary")).click();
    }

    // ---------- tests ----------
    @Test
    void t01_homePageTitle() {
        driver.get(BASE + "/");
        wait.until(ExpectedConditions.titleContains("CivicAI"));
        assertTrue(driver.getTitle().contains("CivicAI"));
    }

    @Test
    void t02_homeHeroHeading() {
        driver.get(BASE + "/");
        assertTrue(visible(By.cssSelector(".hero h1")).getText().contains("Photograph the problem"));
    }

    @Test
    void t03_navigationHasThreeLinks() {
        driver.get(BASE + "/");
        visible(By.cssSelector(".nav"));
        List<WebElement> links = driver.findElements(By.cssSelector(".nav a"));
        assertEquals(3, links.size());
    }

    @Test
    void t04_navigateToReportPage() {
        driver.get(BASE + "/");
        visible(By.cssSelector("a[data-nav='report']")).click();
        assertEquals("Report a problem", visible(By.cssSelector("main h1")).getText());
        assertTrue(driver.getCurrentUrl().contains("#/report"));
    }

    @Test
    void t05_navigateToTrackPage() {
        driver.get(BASE + "/");
        visible(By.cssSelector("a[data-nav='track']")).click();
        assertEquals("Track a report", visible(By.cssSelector("main h1")).getText());
    }

    @Test
    void t06_dashboardAsksForLogin() {
        freshLoginPage();
        assertEquals("Authority sign in", visible(By.cssSelector("main h1")).getText());
    }

    @Test
    void t07_reportFormHasAllFields() {
        open("#/report");
        visible(By.id("rf"));
        assertFalse(driver.findElements(By.id("photo")).isEmpty());
        assertFalse(driver.findElements(By.id("desc")).isEmpty());
        assertFalse(driver.findElements(By.id("gps")).isEmpty());
        assertFalse(driver.findElements(By.id("send")).isEmpty());
        assertFalse(driver.findElements(By.id("rmap")).isEmpty());
    }

    @Test
    void t08_reportWithoutPhotoShowsError() {
        open("#/report");
        WebElement sendBtn = visible(By.id("send"));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", sendBtn);
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", sendBtn);
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("msg"), "Add a photo"));
        assertTrue(driver.findElement(By.id("msg")).getText().contains("photo"));
    }

    @Test
    void t09_trackEmptyIdShowsError() {
        open("#/track");
        visible(By.cssSelector("#tf button[type='submit'], #tf .btn")).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("terr"), "tracking ID"));
    }

    @Test
    void t10_trackUnknownIdShowsError() {
        open("#/track");
        visible(By.id("tid")).sendKeys("CV-ZZZZZZ");
        driver.findElement(By.cssSelector("#tf button[type='submit'], #tf .btn")).click();
        wait.until(d -> !d.findElement(By.id("terr")).getText().isBlank());
        assertFalse(driver.findElement(By.id("terr")).getText().isBlank());
    }

    @Test
    void t11_wrongLoginShowsError() {
        freshLoginPage();
        login("wronguser", "wrongpass");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("lerr"), "Wrong username or password"));
    }

    @Test
    void t12_validLoginShowsDashboard() {
        freshLoginPage();
        login(ADMIN_USER, ADMIN_PASS);
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.cssSelector("main h1"), "Authority dashboard"));
        assertEquals(3, driver.findElements(By.cssSelector(".tabs button")).size());
    }

    @Test
    void t13_dashboardIssuesTabHasFilters() {
        freshLoginPage();
        login(ADMIN_USER, ADMIN_PASS);
        visible(By.id("tab-issues")).click();
        visible(By.id("fg"));
        assertFalse(driver.findElements(By.id("fl")).isEmpty());
        assertFalse(driver.findElements(By.id("fc")).isEmpty());
    }

    @Test
    void t14_dashboardHotspotsTabOpens() {
        freshLoginPage();
        login(ADMIN_USER, ADMIN_PASS);
        visible(By.id("tab-hotspots")).click();
        wait.until(ExpectedConditions.attributeToBe(By.id("tab-hotspots"), "aria-selected", "true"));
    }

    @Test
    void t15_logoutReturnsToSignIn() {
        freshLoginPage();
        login(ADMIN_USER, ADMIN_PASS);
        visible(By.id("logout")).click();
        assertEquals("Authority sign in", visible(By.cssSelector("main h1")).getText());
    }

    @Test
    void t16_themeToggleChangesTheme() {
        driver.get(BASE + "/");
        WebElement html = driver.findElement(By.tagName("html"));
        String before = html.getAttribute("data-theme");
        visible(By.id("themeBtn")).click();
        wait.until(d -> !before.equals(d.findElement(By.tagName("html")).getAttribute("data-theme")));
        assertNotEquals(before, driver.findElement(By.tagName("html")).getAttribute("data-theme"));
    }

    @Test
    void t17_apiConfigListsPotholeCategory() {
        driver.get(BASE + "/api/config");
        String body = driver.findElement(By.tagName("body")).getText();
        assertTrue(body.contains("categories"));
        assertTrue(body.contains("Pothole"));
    }

    @Test
    void t18_publicStatsEndpointWorks() {
        driver.get(BASE + "/api/public/stats");
        String body = driver.findElement(By.tagName("body")).getText();
        assertTrue(body.contains("reports"));
        assertTrue(body.contains("resolved"));
    }

    @Test
    void t19_adminApiRejectsAnonymousUser() {
        driver.get(BASE + "/api/admin/summary");
        assertTrue(driver.findElement(By.tagName("body")).getText().contains("sign in again"));
    }

    @Test
    void t20_homeButtonOpensReportPage() {
        driver.get(BASE + "/");
        visible(By.cssSelector(".hero a.btn.accent")).click();
        assertTrue(driver.getCurrentUrl().endsWith("#/report"));
    }

    @Test
    void t21_footerIsPresent() {
        driver.get(BASE + "/");
        assertTrue(visible(By.cssSelector(".footer")).getText().contains("CivicAI"));
    }
}
