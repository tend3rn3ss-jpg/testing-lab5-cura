package lab5;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class CuraBookingTest {
    private static final String TOKYO = "Tokyo CURA Healthcare Center";
    private static final String HONGKONG = "Hongkong CURA Healthcare Center";
    private static final String SEOUL = "Seoul CURA Healthcare Center";
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT);

    private ChromeDriver browser;
    private CuraPage cura;

    @BeforeEach
    void startBrowser() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1280,920", "--lang=en-US");
        if (Boolean.getBoolean("headless")) {
            options.addArguments("--headless=new");
        }
        browser = new ChromeDriver(options);
        cura = new CuraPage(browser);
        cura.open();
    }

    @AfterEach
    void stopBrowser() {
        if (browser != null) {
            browser.quit();
        }
    }

    @Test
    @DisplayName("TC-01 Запись гостя требует входа")
    void guestIsAskedToLogIn() throws IOException {
        cura.requestAppointment();
        String title = cura.loginTitle();
        record("TC-01", title);
        assertEquals("Login", title);
    }

    @Test
    @DisplayName("TC-02 Вход с неверным паролем")
    void invalidPasswordIsRejected() throws IOException {
        cura.requestAppointment();
        cura.signIn("IncorrectDemoPassword");
        String error = cura.loginError();
        record("TC-02", error);
        assertEquals("Login failed! Please ensure the username and password are valid.", error);
        assertEquals("Login", cura.loginTitle());
    }

    @Test
    @DisplayName("TC-03 Вход в учебный аккаунт")
    void demoPatientCanLogIn() throws IOException {
        signIn();
        String title = cura.appointmentTitle();
        record("TC-03", title);
        assertEquals("Make Appointment", title);
    }

    @Test
    @DisplayName("TC-04 Выбор клиники и повторной госпитализации")
    void facilityAndReadmissionCanBeSelected() throws IOException {
        signIn();
        cura.selectFacility(SEOUL);
        cura.enableReadmission();
        String facility = cura.selectedFacility();
        boolean selected = cura.readmissionSelected();
        record("TC-04", facility + " / readmission=" + selected);
        assertEquals(SEOUL, facility);
        assertTrue(selected);
    }

    @Test
    @DisplayName("TC-05 Можно выбрать только одну программу")
    void healthcareProgramsAreMutuallyExclusive() throws IOException {
        signIn();
        cura.selectProgram("Medicaid");
        List<Boolean> programStates = List.of(cura.programSelected("Medicaid"),
                cura.programSelected("Medicare"), cura.programSelected("None"));
        record("TC-05", "Medicaid / Medicare / None = " + programStates);
        assertEquals(List.of(true, false, false), programStates);
    }

    @Test
    @DisplayName("TC-06 Запись без даты блокируется")
    void blankVisitDateIsRejected() throws IOException {
        signIn();
        cura.submitAppointment();
        String title = cura.appointmentTitle();
        String validation = cura.dateValidationMessage();
        record("TC-06", title + " / " + validation);
        assertEquals("Make Appointment", title);
        assertFalse(validation.isBlank(), "The required date should trigger a validation message.");
    }

    @Test
    @DisplayName("TC-07 Подтверждение записи с данными формы")
    void confirmationMatchesAppointment() throws IOException {
        signIn();
        String date = visitDate();
        String comment = "Training appointment TC-07";
        cura.selectFacility(TOKYO);
        cura.selectProgram("Medicare");
        cura.book(date, comment);
        List<String> values = cura.confirmationValues();
        record("TC-07", String.join(" / ", values));
        assertEquals("Appointment Confirmation", cura.confirmationTitle());
        assertEquals(List.of(TOKYO, "No", "Medicare", date, comment), values);
    }

    @Test
    @DisplayName("TC-08 Запись появляется в истории")
    void historyContainsBookedVisit() throws IOException {
        signIn();
        String date = visitDate();
        String comment = "Training appointment TC-08";
        cura.selectFacility(HONGKONG);
        cura.selectProgram("Medicaid");
        cura.enableReadmission();
        cura.book(date, comment);
        cura.openHistory();
        record("TC-08", cura.historyText());
        assertTrue(cura.showsVisit(date, HONGKONG, "Medicaid", comment));
    }

    @Test
    @DisplayName("TC-09 История без созданных записей")
    void newSessionShowsEmptyHistory() throws IOException {
        signIn();
        cura.openHistory();
        String history = cura.historyText();
        record("TC-09", history);
        assertTrue(history.contains("No appointment."));
    }

    @Test
    @DisplayName("TC-10 После выхода запись требует входа")
    void signedOutPatientMustLogInAgain() throws IOException {
        signIn();
        cura.signOut();
        cura.requestAppointment();
        String title = cura.loginTitle();
        record("TC-10", title);
        assertEquals("Login", title);
    }

    private void signIn() {
        cura.requestAppointment();
        cura.signIn(CuraPage.DEMO_PASSWORD);
    }

    private String visitDate() {
        return DATE_FORMAT.format(LocalDate.now().plusDays(14));
    }

    private void record(String id, String observed) throws IOException {
        Path directory = Path.of("target", "evidence");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(id + ".txt"), observed);
        Files.write(directory.resolve(id + ".png"), browser.getScreenshotAs(OutputType.BYTES));
        System.out.println(id + " " + observed.replaceAll("\\R", " / "));
    }
}
