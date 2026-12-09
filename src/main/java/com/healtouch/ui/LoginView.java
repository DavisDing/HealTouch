package com.healtouch.ui;

import com.healtouch.app.AppServices;
import com.healtouch.model.UserSession;
import com.healtouch.service.AuthService;
import com.healtouch.service.Authorization;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class LoginView {
  private final ScrollPane root = Ui.scrollPane();

  public LoginView(AppServices services, Consumer<UserSession> onLogin) {
    VBox card = Ui.section();
    card.getStyleClass().add("auth-card");
    card.setMaxWidth(385);
    VBox layout = new VBox(card);
    layout.setAlignment(Pos.CENTER);
    layout.getStyleClass().add("auth-layout");
    root.getStyleClass().add("auth-background");
    root.setFitToHeight(true);
    root.setContent(layout);
    card.getChildren().add(Ui.brand());
    if (DbWork.read(services.auth::requiresInitialAdministratorSetup)) {
      createInitialAdministratorForm(services, onLogin, card);
    } else {
      createLoginForm(services, onLogin, card);
    }
  }

  public Parent node() {
    return root;
  }

  private void createInitialAdministratorForm(
      AppServices services, Consumer<UserSession> onLogin, VBox card) {
    Label heading = Ui.label("创建管理员", "auth-title");
    Label instruction = Ui.label("账号为 admin。密码至少 8 位，须包含字母、数字和特殊字符。", "muted");
    instruction.setWrapText(true);
    PasswordField password = new PasswordField();
    PasswordField confirmation = new PasswordField();
    Label error = formError();
    Button create = Ui.primaryButton("创建并登录");
    create.setDefaultButton(true);
    create.setMaxWidth(Double.MAX_VALUE);
    create.setOnAction(event -> {
      error.setText("");
      String chosen = password.getText();
      try {
        AuthService.validatePassword(chosen);
        if (!chosen.equals(confirmation.getText())) {
          error.setText("两次输入的密码不一致");
          confirmation.requestFocus();
          return;
        }
      } catch (IllegalArgumentException invalid) {
        error.setText(invalid.getMessage());
        password.requestFocus();
        return;
      }
      try {
        DbWork.write(services.auth::initializeAdministrator, chosen);
        onLogin.accept(DbWork.read(services.auth::login, "admin", chosen));
      } catch (Exception failure) {
        Ui.error(failure);
      }
    });
    card.getChildren().addAll(heading, instruction, Ui.field("管理员密码", password),
        Ui.field("确认密码", confirmation), error, create);
  }

  private void createLoginForm(AppServices services, Consumer<UserSession> onLogin, VBox card) {
    Label heading = Ui.label("登录", "auth-title");
    TextField account = new TextField();
    PasswordField password = new PasswordField();
    Label error = formError();
    Button login = Ui.primaryButton("登录");
    login.setDefaultButton(true);
    login.setMaxWidth(Double.MAX_VALUE);
    login.setOnAction(event -> {
      error.setText("");
      if (account.getText().trim().isEmpty()) {
        error.setText("请输入账号");
        account.requestFocus();
        return;
      }
      if (password.getText().trim().isEmpty()) {
        error.setText("请输入密码");
        password.requestFocus();
        return;
      }
      UserSession session;
      try {
        session = DbWork.read(services.auth::login, account.getText(), password.getText());
      } catch (Authorization.SessionExpiredException expired) {
        Ui.error(expired);
        return;
      } catch (SecurityException invalid) {
        error.setText(invalid.getMessage());
        password.requestFocus();
        password.selectAll();
        return;
      } catch (Exception failure) {
        Ui.error(failure);
        return;
      }
      try {
        if (session.mustChangePassword) {
          openLoggedInPasswordChange(services, session, () -> Ui.info("密码已修改，请使用新密码重新登录。"));
        } else {
          onLogin.accept(session);
        }
      } catch (Exception failure) {
        Ui.error(failure);
      }
    });
    Button changePassword = new Button("修改密码");
    changePassword.getStyleClass().add("quiet-button");
    changePassword.setOnAction(event -> openPasswordChangeFromLogin(services));
    card.getChildren().addAll(heading, Ui.field("账号", account), Ui.field("密码", password),
        error, login, changePassword);
  }

  private Label formError() {
    Label error = Ui.label("", "auth-error");
    error.setWrapText(true);
    error.setMaxWidth(Double.MAX_VALUE);
    error.visibleProperty().bind(error.textProperty().isNotEmpty());
    error.managedProperty().bind(error.visibleProperty());
    return error;
  }

  /** Allows a signed-out user to verify their current credentials before changing their password. */
  private void openPasswordChangeFromLogin(AppServices services) {
    Dialog<ButtonType> dialog = new Dialog<ButtonType>();
    dialog.setTitle("修改密码");
    dialog.setHeaderText("请先验证账号和当前密码。");
    TextField account = new TextField();
    PasswordField oldPassword = new PasswordField();
    PasswordField newPassword = new PasswordField();
    PasswordField confirmation = new PasswordField();
    GridPane form = passwordForm(account, oldPassword, newPassword, confirmation, true);
    dialog.getDialogPane().setContent(form);
    dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
    ok.addEventFilter(
        javafx.event.ActionEvent.ACTION,
        event -> {
          try {
            requireMatchingNewPasswords(newPassword, confirmation);
            UserSession session = DbWork.read(services.auth::login, account.getText(), oldPassword.getText());
            DbWork.write(services.auth::changePassword, session, oldPassword.getText(), newPassword.getText());
            Ui.info("密码已修改，请使用新密码登录。");
          } catch (Exception exception) {
            event.consume();
            Ui.error(exception);
          }
        });
    Ui.show(dialog);
  }

  private void openLoggedInPasswordChange(AppServices services, UserSession session, Runnable done) {
    Dialog<ButtonType> dialog = new Dialog<ButtonType>();
    dialog.setTitle("修改初始密码");
    dialog.setHeaderText("为保护数据安全，请先修改密码后继续使用系统。");
    PasswordField oldPassword = new PasswordField();
    PasswordField newPassword = new PasswordField();
    PasswordField confirmation = new PasswordField();
    GridPane form = passwordForm(null, oldPassword, newPassword, confirmation, false);
    dialog.getDialogPane().setContent(form);
    dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
    ok.addEventFilter(
        javafx.event.ActionEvent.ACTION,
        event -> {
          try {
            requireMatchingNewPasswords(newPassword, confirmation);
            DbWork.write(services.auth::changePassword, session, oldPassword.getText(), newPassword.getText());
            done.run();
          } catch (Exception exception) {
            event.consume();
            Ui.error(exception);
          }
        });
    Ui.show(dialog);
  }

  private GridPane passwordForm(
      TextField account,
      PasswordField oldPassword,
      PasswordField newPassword,
      PasswordField confirmation,
      boolean includeAccount) {
    GridPane form = new GridPane();
    form.setVgap(8);
    form.setHgap(10);
    int row = 0;
    if (includeAccount) {
      form.addRow(row++, new Label("账号"), account);
    }
    form.addRow(row++, new Label("当前密码"), oldPassword);
    form.addRow(row++, new Label("新密码"), newPassword);
    form.addRow(row, new Label("确认新密码"), confirmation);
    return form;
  }

  private void requireMatchingNewPasswords(PasswordField newPassword, PasswordField confirmation) {
    if (!newPassword.getText().equals(confirmation.getText())) {
      throw new IllegalArgumentException("两次输入的新密码不一致");
    }
  }
}
