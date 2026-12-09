package com.healtouch.ui;

import com.healtouch.app.AppServices;
import com.healtouch.model.Permission;
import com.healtouch.model.RoleCode;
import com.healtouch.model.UserSession;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class MainView {
  private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");
  private final BorderPane root = new BorderPane();
  private final ScrollPane workspace = Ui.scrollPane();
  private final AppServices services;
  private final UserSession session;
  private final Map<String, Button> navButtons = new LinkedHashMap<>();

  public MainView(AppServices services, UserSession session, Runnable logout) {
    this.services = services;
    this.session = session;

    VBox clinic = new VBox(3, Ui.label("门诊", "nav-group-label"));
    add(clinic, "dashboard", "工作台", UiIcon.DASHBOARD,
        () -> show("dashboard", new DashboardPage(services, session, this).node()));
    if (can(Permission.PATIENT_VIEW))
      add(clinic, "patients", "患者档案", UiIcon.PATIENTS, this::openPatients);
    if (can(Permission.TREATMENT_CREATE))
      add(clinic, "treatment", "治疗登记", UiIcon.TREATMENT, this::openTreatment);
    if (can(Permission.BILL_CHARGE) || can(Permission.BILL_REFUND))
      add(clinic, "bills", "账单与收银", UiIcon.BILLS, this::openBills);
    if (can(Permission.BILL_REFUND))
      add(clinic, "refunds", "退款审批", UiIcon.REFUNDS,
          () -> show("refunds", new RefundPage(services, session).node()));
    if (can(Permission.DEPOSIT_RECHARGE) || can(Permission.DEPOSIT_REFUND))
      add(clinic, "deposits", "预存管理", UiIcon.DEPOSITS, this::openDeposits);
    if (can(Permission.REPORT_VIEW))
      add(clinic, "reports", "数据统计", UiIcon.REPORTS,
          () -> show("reports", new ReportPage(services, session).node()));

    VBox navigation = new VBox(18, clinic);
    navigation.getStyleClass().add("navigation");
    if (can(Permission.SYSTEM_MANAGE)) {
      Ui.openRecovery = () -> show("backups", new BackupPage(services, session).node());
      VBox settings = new VBox(3, Ui.label("设置", "nav-group-label"));
      add(settings, "catalog", "治疗项目", UiIcon.CATALOG,
          () -> show("catalog", new CatalogPage(services, session).node()));
      add(settings, "users", "用户管理", UiIcon.USERS,
          () -> show("users", new UserPage(services, session).node()));
      add(settings, "permissions", "权限管理", UiIcon.PERMISSIONS,
          () -> show("permissions", new PermissionPage(services, session).node()));
      add(settings, "backups", "数据备份与还原", UiIcon.BACKUPS, Ui.openRecovery);
      navigation.getChildren().add(settings);
    }

    ScrollPane navScroll = Ui.scrollPane();
    navScroll.getStyleClass().add("navigation-scroll");
    navScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    navScroll.setContent(navigation);
    VBox.setVgrow(navScroll, Priority.ALWAYS);

    VBox sidebar = new VBox(10, Ui.brand(), navScroll, account(logout));
    sidebar.getStyleClass().add("sidebar");
    workspace.getStyleClass().add("workspace");
    workspace.setFitToHeight(true);
    workspace.setFocusTraversable(true);
    root.getStyleClass().add("workspace-root");
    root.setLeft(sidebar);
    root.setCenter(workspace);
    show("dashboard", new DashboardPage(services, session, this).node());
  }

  public Parent node() {
    return root;
  }

  private void show(String navKey, Parent page) {
    navButtons.forEach((key, button) -> {
      boolean current = key.equals(navKey);
      button.pseudoClassStateChanged(CURRENT, current);
      button.setAccessibleHelp(current ? "当前页面" : null);
    });
    workspace.setContent(page);
    workspace.setVvalue(0);
    workspace.setHvalue(0);
  }

  public void openPatients() { show("patients", new PatientPage(services, session).node()); }

  public void openCreatePatient() { show("patients", new PatientPage(services, session, true).node()); }

  public void openTreatment() { show("treatment", new TreatmentPage(services, session).node()); }

  public void openBills() { show("bills", new BillPage(services, session).node()); }

  public void openDeposits() { show("deposits", new DepositPage(services, session).node()); }

  private boolean can(Permission permission) {
    return session.can(permission);
  }

  private void add(VBox group, String key, String text, UiIcon icon, Runnable action) {
    Button button = new Button(text, icon.node());
    button.getStyleClass().add("nav-button");
    button.setMaxWidth(Double.MAX_VALUE);
    button.setOnAction(event -> action.run());
    navButtons.put(key, button);
    group.getChildren().add(button);
  }

  private VBox account(Runnable logout) {
    String initial = session.name.isEmpty() ? "医" : session.name.substring(0, session.name.offsetByCodePoints(0, 1));
    Label avatar = Ui.label(initial, "account-avatar");
    Label name = Ui.label(session.name, "account-name");
    String roles = session.roles.stream().map(RoleCode::getLabel).collect(Collectors.joining("、"));
    Label role = Ui.label(roles, "account-role");
    VBox identity = new VBox(3, name, role);
    identity.setMinWidth(0);
    HBox.setHgrow(identity, Priority.ALWAYS);
    HBox profile = new HBox(9, avatar, identity);
    profile.setAlignment(Pos.CENTER_LEFT);
    Tooltip.install(profile, new Tooltip(session.name + "\n" + roles));

    Button exit = new Button("退出登录", UiIcon.LOGOUT.node());
    exit.getStyleClass().add("nav-button");
    exit.setMaxWidth(Double.MAX_VALUE);
    exit.setOnAction(event -> logout.run());
    VBox account = new VBox(8, profile, exit);
    account.getStyleClass().add("account");
    return account;
  }
}
