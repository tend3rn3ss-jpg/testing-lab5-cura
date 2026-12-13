package lab5;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

final class CuraPage {
    private static final String DEMO_URL = "https://katalon-demo-cura.herokuapp.com/";
    static final String DEMO_PASSWORD = "ThisIsNotAPassword";
    private static final By LOGIN = By.id("login");
    private static final By FORM = By.id("appointment");
    private static final By CONFIRMATION =
            By.xpath("//h2[normalize-space()='Appointment Confirmation']");
    private static final By HISTORY = By.id("history");
    private static final By DATE = By.id("txt_visit_date");
    private static final By BOOK = By.id("btn-book-appointment");
    private static final By FACILITY = By.id("combo_facility");
    private static final By READMISSION = By.id("chk_hospotal_readmission");

    private final WebDriver browser;
    private final WebDriverWait wait;

    CuraPage(WebDriver browser) {
        this.browser = browser;
        this.wait = new WebDriverWait(browser, Duration.ofSeconds(12));
    }

    void open() {
        browser.get(DEMO_URL);
    }

    void requestAppointment() {
        click(By.id("btn-make-appointment"));
    }

    void signIn(String password) {
        visible(By.id("txt-username")).sendKeys("John Doe");
        visible(By.id("txt-password")).sendKeys(password);
        click(By.id("btn-login"));
    }

    String loginTitle() {
        return visible(By.cssSelector("#login h2")).getText();
    }

    String loginError() {
        return visible(By.cssSelector("#login .text-danger")).getText();
    }

    String appointmentTitle() {
        return visible(By.cssSelector("#appointment h2")).getText();
    }

    void selectFacility(String label) {
        new Select(visible(FACILITY)).selectByVisibleText(label);
    }

    String selectedFacility() {
        return new Select(visible(FACILITY)).getFirstSelectedOption().getText();
    }

    void enableReadmission() {
        if (!readmissionSelected()) {
            activate(visible(READMISSION));
        }
        wait.until(ExpectedConditions.elementSelectionStateToBe(READMISSION, true));
    }

    boolean readmissionSelected() {
        return visible(READMISSION).isSelected();
    }

    void selectProgram(String program) {
        By option = programOption(program);
        activate(visible(option));
        wait.until(ExpectedConditions.elementSelectionStateToBe(option, true));
    }

    boolean programSelected(String program) {
        return visible(programOption(program)).isSelected();
    }

    void submitAppointment() {
        click(BOOK);
    }

    String dateValidationMessage() {
        return visible(DATE).getDomProperty("validationMessage");
    }

    void book(String date, String comment) {
        WebElement dateField = visible(DATE);
        WebElement commentField = visible(By.id("txt_comment"));
        // Fill the text controls without opening the date picker over the form.
        fill(dateField, date);
        fill(commentField, comment);
        activate(visible(BOOK));
        visible(CONFIRMATION);
    }

    private void fill(WebElement field, String value) {
        ((JavascriptExecutor) browser).executeScript("""
                arguments[0].value = arguments[1];
                arguments[0].dispatchEvent(new Event('input', {bubbles: true}));
                arguments[0].dispatchEvent(new Event('change', {bubbles: true}));
                """, field, value);
        wait.until(ExpectedConditions.domPropertyToBe(field, "value", value));
    }

    String confirmationTitle() {
        return visible(CONFIRMATION).getText();
    }

    List<String> confirmationValues() {
        return List.of("facility", "hospital_readmission", "program", "visit_date", "comment")
                .stream().map(id -> visible(By.id(id)).getText()).toList();
    }

    void openHistory() {
        openMenuLink("History");
        visible(HISTORY);
    }

    String historyText() {
        return visible(HISTORY).getText();
    }

    boolean showsVisit(String date, String facility, String program, String comment) {
        return visible(HISTORY).findElements(By.cssSelector(".panel")).stream()
                .map(WebElement::getText)
                .anyMatch(card -> List.of(date, facility, program, comment)
                        .stream().allMatch(card::contains));
    }

    void signOut() {
        openMenuLink("Logout");
        wait.until(ExpectedConditions.invisibilityOfElementLocated(FORM));
    }

    private void openMenuLink(String name) {
        activate(visible(By.id("menu-toggle")));
        By link = By.linkText(name);
        activate(wait.until(ExpectedConditions.presenceOfElementLocated(link)));
    }

    private By programOption(String name) {
        return By.id("radio_program_" + name.toLowerCase(java.util.Locale.ROOT));
    }

    private void click(By locator) {
        activate(wait.until(ExpectedConditions.elementToBeClickable(locator)));
    }

    private void activate(WebElement element) {
        // DOM activation avoids pointer coordinates while hash scrolling settles.
        ((JavascriptExecutor) browser).executeScript("arguments[0].click();", element);
    }

    private WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }
}
