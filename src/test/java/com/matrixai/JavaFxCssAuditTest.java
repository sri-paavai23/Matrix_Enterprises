package com.matrixai;

import javafx.application.Platform;
import javafx.css.CssParser;
import javafx.css.Stylesheet;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JavaFX 21 CSS Compatibility and Parser Audit Test")
public class JavaFxCssAuditTest {

    private static final List<String> cssWarningsAndErrors = new ArrayList<>();

    @BeforeAll
    static void initJavaFx() throws InterruptedException {
        // Intercept java.util.logging output from javafx.css and com.sun.javafx.css
        Handler interceptor = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record != null && record.getMessage() != null) {
                    if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
                        cssWarningsAndErrors.add(record.getLevel() + ": " + record.getMessage());
                    }
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() throws SecurityException {
            }
        };

        Logger.getLogger("javafx.css").addHandler(interceptor);
        Logger.getLogger("com.sun.javafx.css").addHandler(interceptor);

        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException e) {
            // Toolkit already initialized
            latch.countDown();
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS), "JavaFX Platform failed to initialize");
    }

    @Test
    @DisplayName("Parse matrix-desktop.css with JavaFX CssParser and ensure zero parse errors")
    void testCssParser() throws IOException {
        cssWarningsAndErrors.clear();

        URL cssUrl = getClass().getResource("/styles/matrix-desktop.css");
        assertNotNull(cssUrl, "matrix-desktop.css resource must exist on classpath");

        CssParser parser = new CssParser();
        Stylesheet stylesheet = parser.parse(cssUrl);

        assertNotNull(stylesheet, "Stylesheet must parse successfully");

        if (CssParser.errorsProperty() != null && !CssParser.errorsProperty().isEmpty()) {
            for (Object err : CssParser.errorsProperty()) {
                System.err.println("CSS PARSER ERROR: " + err);
            }
            fail("CSS parse errors detected in CssParser.errorsProperty(): " + CssParser.errorsProperty());
        }

        for (String err : cssWarningsAndErrors) {
            System.err.println("CSS LOG: " + err);
        }

        assertTrue(cssWarningsAndErrors.isEmpty(),
                "CSS parser warnings/errors detected during parsing: " + cssWarningsAndErrors);
    }

    @Test
    @DisplayName("Verify JavaFX 21 Control Styling and applyCss on Styled Controls")
    void testApplyCssOnStyledControls() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        final List<Throwable> errors = new ArrayList<>();

        Platform.runLater(() -> {
            try {
                cssWarningsAndErrors.clear();

                URL cssUrl = getClass().getResource("/styles/matrix-desktop.css");
                assertNotNull(cssUrl);

                BorderPane root = new BorderPane();
                root.getStylesheets().add(cssUrl.toExternalForm());

                // Create header
                HBox header = new HBox();
                header.getStyleClass().add("top-header-bar");
                Label title = new Label("Matrix - Shree Velammal Pharmacy");
                title.getStyleClass().add("pharmacy-title");
                Label subtitle = new Label("DL: 20B/12345");
                subtitle.getStyleClass().add("license-subtitle");
                Label status = new Label("Online");
                status.getStyleClass().add("status-pill");
                header.getChildren().addAll(title, subtitle, status);
                root.setTop(header);

                // Create sidebar
                VBox sidebar = new VBox();
                sidebar.getStyleClass().add("sidebar-container");
                Label sideTitle = new Label("OPERATIONS");
                sideTitle.getStyleClass().add("sidebar-title");
                Button navBtn = new Button("POS Billing");
                navBtn.getStyleClass().addAll("nav-button", "nav-button-active");
                sidebar.getChildren().addAll(sideTitle, navBtn);
                root.setLeft(sidebar);

                // Content area with card, inputs, buttons, and table
                VBox content = new VBox(15);
                content.getStyleClass().add("main-content-pane");

                VBox card = new VBox(10);
                card.getStyleClass().add("matrix-card");
                Label cardTitle = new Label("Billing Details");
                cardTitle.getStyleClass().add("card-title");

                TextField searchInput = new TextField();
                searchInput.getStyleClass().add("pos-search-input");

                TextField standardField = new TextField();
                PasswordField passwordField = new PasswordField();
                TextArea textArea = new TextArea();
                ComboBox<String> comboBox = new ComboBox<>();
                comboBox.getItems().addAll("Option A", "Option B");
                DatePicker datePicker = new DatePicker();

                Button btnPrimary = new Button("Pay & Print");
                btnPrimary.getStyleClass().add("btn-primary");

                Button btnSuccess = new Button("Complete Sale");
                btnSuccess.getStyleClass().add("btn-success");

                Button btnDanger = new Button("Void Invoice");
                btnDanger.getStyleClass().add("btn-danger");

                Button btnOutline = new Button("Cancel");
                btnOutline.getStyleClass().add("btn-outline");

                TableView<String> tableView = new TableView<>();
                TableColumn<String, String> col = new TableColumn<>("Medicine Name");
                tableView.getColumns().add(col);

                card.getChildren().addAll(
                        cardTitle, searchInput, standardField, passwordField, textArea,
                        comboBox, datePicker, btnPrimary, btnSuccess, btnDanger, btnOutline, tableView);
                content.getChildren().add(card);
                root.setCenter(content);

                new Scene(root, 1024, 768);
                root.applyCss();

                assertTrue(cssWarningsAndErrors.isEmpty(),
                        "CSS errors/warnings encountered during applyCss(): " + cssWarningsAndErrors);

            } catch (Throwable t) {
                errors.add(t);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS), "JavaFX application thread timed out");
        if (!errors.isEmpty()) {
            throw new AssertionError("Error during applyCss test: " + errors.get(0).getMessage(), errors.get(0));
        }
    }

    @Test
    @DisplayName("Verify All 13 FXML Views Load with matrix-desktop.css and Produce Zero CSS Errors")
    void testAllFxmlViewsCssLoading() throws Exception {
        List<String> fxmlFiles = Arrays.asList(
                "/views/MainShellView.fxml",
                "/views/DashboardView.fxml",
                "/views/PosBillingView.fxml",
                "/views/InventoryView.fxml",
                "/views/PurchaseView.fxml",
                "/views/SalesReturnView.fxml",
                "/views/ScheduleH1View.fxml",
                "/views/GstReportsView.fxml",
                "/views/AccountingView.fxml",
                "/views/SettingsView.fxml",
                "/views/LoginView.fxml",
                "/views/MasteryView.fxml",
                "/views/ReportsView.fxml");

        CountDownLatch latch = new CountDownLatch(1);
        final List<Throwable> errors = new ArrayList<>();

        Platform.runLater(() -> {
            try {
                cssWarningsAndErrors.clear();

                for (String fxmlPath : fxmlFiles) {
                    System.out.println("Auditing FXML CSS: " + fxmlPath);
                    URL resource = getClass().getResource(fxmlPath);
                    assertNotNull(resource, "FXML file must exist on classpath: " + fxmlPath);

                    javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(resource);
                    loader.setControllerFactory(Mockito::mock);
                    Parent root = loader.load();
                    assertNotNull(root, "Loaded root must not be null for " + fxmlPath);

                    new Scene(root, 1280, 800);
                    root.applyCss();
                    System.out.println("Successfully verified: " + fxmlPath);
                }

                for (String err : cssWarningsAndErrors) {
                    System.err.println("CSS VIEW LOG: " + err);
                }

                assertTrue(cssWarningsAndErrors.isEmpty(),
                        "CSS errors/warnings encountered across FXML views: " + cssWarningsAndErrors);

            } catch (Throwable t) {
                System.err.println("ERROR in FXML CSS audit: " + t);
                t.printStackTrace();
                errors.add(t);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(30, TimeUnit.SECONDS), "JavaFX application thread timed out loading FXMLs");
        if (!errors.isEmpty()) {
            throw new AssertionError("Error during FXML views CSS audit: " + errors.get(0).getMessage(), errors.get(0));
        }
    }
}
