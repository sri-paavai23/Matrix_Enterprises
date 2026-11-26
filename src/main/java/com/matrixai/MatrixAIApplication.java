package com.matrixai;

import com.matrixai.controller.MainShellController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableTransactionManagement
@EntityScan(basePackages = "com.matrixai.entity")
@EnableJpaRepositories(basePackages = "com.matrixai.repository")
public class MatrixAIApplication extends Application {

    private ConfigurableApplicationContext springContext;

    @Override
    public void init() {
        this.springContext = new SpringApplicationBuilder(MatrixAIApplication.class)
            .headless(false)
            .run();
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/MainShellView.fxml"));
        loader.setControllerFactory(springContext::getBean);
        Parent root = loader.load();

        MainShellController shellController = loader.getController();

        Scene scene = new Scene(root, 1280, 800);
        scene.setOnKeyPressed(shellController::handleGlobalKeyShortcut);

        primaryStage.setTitle("Shree Velammal Pharmacy – Matrix Enterprise ERP Desktop");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(700);
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (springContext != null) {
            springContext.close();
        }
        Platform.exit();
    }

    public static void main(String[] args) {
        Application.launch(MatrixAIApplication.class, args);
    }
}
