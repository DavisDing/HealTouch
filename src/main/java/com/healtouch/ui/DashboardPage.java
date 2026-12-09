package com.healtouch.ui;

import com.healtouch.app.AppServices;
import com.healtouch.model.Permission;
import com.healtouch.model.UserSession;
import com.healtouch.service.DashboardService;
import com.healtouch.util.Money;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class DashboardPage {
  private final AppServices services;
  private final UserSession session;
  private final MainView main;
  private final Label income = new Label("—");
  private final Label patients = new Label("—");
  private final Label bills = new Label("—");

  public DashboardPage(AppServices services, UserSession session, MainView main) {
    this.services = services;
    this.session = session;
    this.main = main;
  }

  public Parent node() {
    VBox metrics = new VBox(10, Ui.label("今日概览", "section-title"), Ui.columns(
        Ui.metric("服务净收入", income, UiIcon.REPORTS, true),
        Ui.metric("新增患者", patients, UiIcon.PATIENTS, false),
        Ui.metric("已收费账单", bills, UiIcon.BILLS, false)));

    VBox shortcuts = Ui.section(Ui.label("快捷操作", "section-title"),
        shortcut("新建患者档案", UiIcon.PLUS, main::openCreatePatient, session.can(Permission.PATIENT_EDIT)),
        shortcut("治疗登记", UiIcon.TREATMENT, main::openTreatment, session.can(Permission.TREATMENT_CREATE)),
        shortcut("账单与收银", UiIcon.BILLS, main::openBills,
            session.can(Permission.BILL_CHARGE) || session.can(Permission.BILL_REFUND)),
        shortcut("预存管理", UiIcon.DEPOSITS, main::openDeposits,
            session.can(Permission.DEPOSIT_RECHARGE) || session.can(Permission.DEPOSIT_REFUND)));
    shortcuts.getStyleClass().add("shortcut-card");

    VBox rules = Ui.section(Ui.label("门诊须知", "section-title"),
        rule("全额结算", "待收费账单 30 分钟未结算将自动作废。"),
        rule("小儿建档", "填写监护人姓名、与患儿关系和联系电话。"),
        rule("预存流水", "充值、划扣与退款均留存流水，余额不可为负。"));
    rules.getStyleClass().add("rules-card");

    String date = LocalDate.now().format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.SIMPLIFIED_CHINESE));
    VBox page = Ui.page("工作台", date, backupWarning(), metrics, Ui.columns(shortcuts, rules));
    refresh();
    return page;
  }

  private StackPane shortcut(String title, UiIcon icon, Runnable action, boolean available) {
    Button button = new Button(title, icon.node());
    button.getStyleClass().add("shortcut-button");
    button.setDisable(!available);
    button.setMaxWidth(Double.MAX_VALUE);
    button.setOnAction(event -> action.run());

    StackPane arrow = UiIcon.ARROW.node();
    arrow.getStyleClass().add("shortcut-arrow");
    arrow.disableProperty().bind(button.disabledProperty());
    StackPane.setAlignment(arrow, Pos.CENTER_RIGHT);
    StackPane.setMargin(arrow, new Insets(0, 12, 0, 0));
    return new StackPane(button, arrow);
  }

  private VBox rule(String title, String text) {
    Label detail = Ui.label(text, "muted");
    detail.setWrapText(true);
    VBox rule = new VBox(4, Ui.label(title, "field-label"), detail);
    rule.getStyleClass().add("rule");
    return rule;
  }

  private Label backupWarning() {
    Label warning = Ui.label("", "warning-notice");
    warning.setWrapText(true);
    warning.setMaxWidth(Double.MAX_VALUE);
    Runnable update = () -> {
      String backup = services.backups.problem();
      String maintenance = services.maintenance.problem();
      warning.setText(backup.isEmpty() ? maintenance : maintenance.isEmpty() ? backup : backup + "\n" + maintenance);
      warning.setVisible(!warning.getText().isEmpty());
      warning.setManaged(warning.isVisible());
    };
    update.run();
    Timeline timer = new Timeline(new KeyFrame(Duration.seconds(10), event -> update.run()));
    timer.setCycleCount(Animation.INDEFINITE);
    warning.sceneProperty().addListener((property, oldScene, newScene) -> {
      if (newScene == null) timer.stop();
      else timer.play();
    });
    return warning;
  }

  private void refresh() {
    if (!session.can(Permission.PATIENT_VIEW)) return;
    try {
      DashboardService.Today today = DbWork.read(services.dashboard::today, session);
      if (session.can(Permission.BILL_CHARGE) || session.can(Permission.REPORT_VIEW) || session.can(Permission.BILL_REFUND)) {
        income.setText(Money.format(today.incomeCents));
      }
      patients.setText(today.newPatients + " 人");
      bills.setText(today.paidBills + " 笔");
    } catch (Exception error) {
      Ui.error(error);
    }
  }
}
