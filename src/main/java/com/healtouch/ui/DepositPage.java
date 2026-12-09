package com.healtouch.ui;

import com.healtouch.app.AppServices;
import com.healtouch.model.Patient;
import com.healtouch.model.PaymentMethod;
import com.healtouch.model.Permission;
import com.healtouch.model.UserSession;
import com.healtouch.service.Authorization;
import com.healtouch.service.DepositService;
import com.healtouch.util.Money;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.VPos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class DepositPage {
  private final AppServices services;
  private final UserSession session;
  private final Label balance = new Label("选择患者后显示余额");

  public DepositPage(AppServices services, UserSession session) {
    this.services = services;
    this.session = session;
  }

  public Parent node() {
    PatientPicker picker = new PatientPicker(services, session);
    ComboBox<Patient> patient = picker.choice();

    TableView<DepositService.TransactionSummary> history = historyTable();
    patient.setOnAction(event -> refresh(patient.getValue(), history));

    TextField amount = new TextField();
    Ui.moneyField(amount);
    amount.setPromptText("输入充值/退款金额 (元)");
    amount.setPrefWidth(180);

    ComboBox<PaymentMethod> method = new ComboBox<PaymentMethod>(
        FXCollections.observableArrayList(
            PaymentMethod.CASH, PaymentMethod.WECHAT, PaymentMethod.ALIPAY,
            PaymentMethod.BANK_CARD, PaymentMethod.OTHER));
    method.setValue(PaymentMethod.WECHAT);

    Button recharge = Ui.primaryButton("充值");
    recharge.setDisable(!can(Permission.DEPOSIT_RECHARGE));
    recharge.setOnAction(event -> {
      try {
        if (patient.getValue() == null) throw new IllegalArgumentException("请选择患者");
        DbWork.write(services.deposits::recharge, session, patient.getValue().id, Money.parse(amount.getText()), method.getValue(), "门诊柜台充值");
        refresh(patient.getValue(), history);
        amount.clear();
        Ui.info("预存金充值成功，资金变动流水已实时双写生效！");
      } catch (Exception exception) { Ui.error(exception); }
    });

    Button refund = Ui.dangerButton("退还余额");
    refund.setDisable(!can(Permission.DEPOSIT_REFUND));
    refund.setOnAction(event -> {
      try {
        if (patient.getValue() == null) throw new IllegalArgumentException("请选择患者");
        if (!Ui.confirm("确认从该患者的可用预存余额中扣除并退还资金？")) return;
        DbWork.write(services.deposits::refundBalance, session, patient.getValue().id, Money.parse(amount.getText()), method.getValue(), "门诊预存余额退款");
        refresh(patient.getValue(), history);
        amount.clear();
        Ui.info("预存余额退款已顺利完成并记录冲正审计流水！");
      } catch (Exception exception) { Ui.error(exception); }
    });

    balance.getStyleClass().add("total-value");
    balance.setWrapText(true);
    VBox patientField = new VBox(6, Ui.fieldLabel("患者", patient), picker);
    FlowPane account = Ui.actions(patientField, balance);
    account.setHgap(20);

    FlowPane actions = Ui.actions(Ui.field("金额（元）", amount), Ui.field("付款方式", method), recharge, refund);
    actions.setRowValignment(VPos.BOTTOM);
    VBox operationSection = Ui.section(Ui.label("患者账户", "section-title"), account, actions);

    Label empty = Ui.label("请先选择患者", "muted");
    patient.valueProperty().addListener((value, previous, current) ->
        empty.setText(current == null ? "请先选择患者" : "没有可显示的预存流水"));
    history.setPlaceholder(empty);
    VBox.setVgrow(history, Priority.ALWAYS);
    VBox tableSection = Ui.section(Ui.label("预存流水", "section-title"), history);
    VBox.setVgrow(tableSection, Priority.ALWAYS);

    return Ui.page(
        "预存管理",
        operationSection,
        tableSection);
  }

  private TableView<DepositService.TransactionSummary> historyTable() {
    TableView<DepositService.TransactionSummary> table = new TableView<DepositService.TransactionSummary>();

    TableColumn<DepositService.TransactionSummary, String> timeCol = column("流水时间戳", row -> row.createdAt);
    timeCol.setPrefWidth(160);

    TableColumn<DepositService.TransactionSummary, String> typeCol = column("业务类型", row -> row.type == null ? "—" : row.type.getLabel());
    typeCol.setPrefWidth(120);

    TableColumn<DepositService.TransactionSummary, String> amountCol = column("变动金额", row -> Money.format(row.amountCents));
    amountCol.setPrefWidth(130);
    amountCol.setStyle("-fx-font-weight: bold; -fx-text-fill: -ht-accent;");

    TableColumn<DepositService.TransactionSummary, String> balanceCol = column("变动后结存余额", row -> Money.format(row.balanceAfterCents));
    balanceCol.setPrefWidth(140);
    balanceCol.setStyle("-fx-font-weight: bold; -fx-text-fill: -ht-ink;");

    TableColumn<DepositService.TransactionSummary, String> billCol = column("关联就诊账单", row -> row.billCode == null ? "—" : row.billCode);
    billCol.setPrefWidth(150);

    TableColumn<DepositService.TransactionSummary, String> remarkCol = column("审计说明备注", row -> row.remark == null ? "—" : row.remark);
    remarkCol.setPrefWidth(220);

    table.getColumns().addAll(timeCol, typeCol, amountCol, balanceCol, billCol, remarkCol);
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    return table;
  }

  private TableColumn<DepositService.TransactionSummary, String> column(
      String title, java.util.function.Function<DepositService.TransactionSummary, String> getter) {
    TableColumn<DepositService.TransactionSummary, String> column = new TableColumn<DepositService.TransactionSummary, String>(title);
    column.setCellValueFactory(cell -> new SimpleStringProperty(getter.apply(cell.getValue())));
    return column;
  }

  private void refresh(Patient patient, TableView<DepositService.TransactionSummary> history) {
    try {
      if (patient != null) {
        balance.setText("当前可用预存金余额：" + Money.format(DbWork.read(services.deposits::balance, session, patient.id)));
        history.setItems(FXCollections.observableArrayList(DbWork.read(services.deposits::history, session, patient.id)));
      } else {
        balance.setText("请选择患者查看预存资金");history.getItems().clear();
      }
    } catch (Exception exception) { balance.setText("预存数据加载失败，请重试");history.getItems().clear();Ui.error(exception); }
  }

  private boolean can(Permission permission) { return session.can(permission); }
}
