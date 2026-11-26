package com.matrixai.controller;

import com.matrixai.entity.User;
import com.matrixai.service.AuthService;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.PasswordField;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LoginController {

    @FXML private ComboBox<User> cmbUsers;
    @FXML private PasswordField txtPin;
    @FXML private Label lblError;
    @FXML private Button btnLogin;

    private final AuthService authService;
    private final MainShellController mainShellController;

    public LoginController(AuthService authService, @Lazy MainShellController mainShellController) {
        this.authService = authService;
        this.mainShellController = mainShellController;
    }

    @FXML
    public void initialize() {
        refreshUserList();
        if (txtPin != null) {
            txtPin.clear();
            Platform.runLater(txtPin::requestFocus);
        }
    }

    public void refreshUserList() {
        if (cmbUsers == null) return;

        List<User> users = authService.getActiveUsers();
        cmbUsers.getItems().clear();
        cmbUsers.getItems().addAll(users);

        cmbUsers.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " [" + item.getRole() + "]");
            }
        });
        cmbUsers.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " [" + item.getRole() + "]");
            }
        });

        if (!users.isEmpty()) {
            cmbUsers.getSelectionModel().select(0);
        }
    }

    @FXML
    public void handleNumKey(ActionEvent event) {
        Button btn = (Button) event.getSource();
        if (txtPin != null) {
            txtPin.setText(txtPin.getText() + btn.getText());
            if (lblError != null) lblError.setText("");
            if (txtPin.getText().length() == 4) {
                handleLoginSubmit();
            }
        }
    }

    @FXML
    public void handlePinClear() {
        if (txtPin != null) txtPin.clear();
        if (lblError != null) lblError.setText("");
    }

    @FXML
    public void handlePinBackspace() {
        if (txtPin != null) {
            String cur = txtPin.getText();
            if (cur != null && !cur.isEmpty()) {
                txtPin.setText(cur.substring(0, cur.length() - 1));
            }
            if (lblError != null) lblError.setText("");
        }
    }

    @FXML
    public void handleLoginSubmit() {
        if (cmbUsers == null || txtPin == null) return;

        User selectedUser = cmbUsers.getSelectionModel().getSelectedItem();
        String pin = txtPin.getText();

        if (selectedUser == null) {
            if (lblError != null) lblError.setText("Please select an operator account.");
            return;
        }

        if (pin == null || pin.trim().isEmpty()) {
            if (lblError != null) lblError.setText("Please enter your PIN / Password.");
            return;
        }

        boolean success = authService.authenticateWithPin(selectedUser.getId(), pin);
        if (success) {
            if (lblError != null) lblError.setText("");
            txtPin.clear();
            mainShellController.onLoginSuccess();
        } else {
            if (lblError != null) lblError.setText("Invalid credentials. Please try again.");
            txtPin.clear();
            txtPin.requestFocus();
        }
    }
}
