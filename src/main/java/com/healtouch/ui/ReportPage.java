package com.healtouch.ui;

import com.healtouch.app.AppServices;
import com.healtouch.model.UserSession;
import com.healtouch.service.DashboardService;
import com.healtouch.util.Money;
import javafx.scene.Parent;
import javafx.scene.control.Label;

/** Presents the monetary and activity totals returned by the existing report service. */
public class ReportPage {
  private final AppServices services;
  private final UserSession session;

  public ReportPage(AppServices services, UserSession session) {
    this.services = services;
    this.session = session;
  }

  public Parent node() {
    DashboardService.Today today = DbWork.read(services.dashboard::report, session);
    Label rule = Ui.label("服务净收入为实收金额扣除已退款金额。预存充值不计入服务收入。", "muted");
    rule.setWrapText(true);
    return Ui.page(
        "数据统计", "今日概览",
        Ui.columns(
            Ui.metric("服务净收入", new Label(Money.format(today.incomeCents)), UiIcon.REPORTS, true),
            Ui.metric("新增患者", new Label(today.newPatients + " 人"), UiIcon.PATIENTS, false),
            Ui.metric("已收费账单", new Label(today.paidBills + " 笔"), UiIcon.BILLS, false)),
        Ui.section(Ui.label("统计口径", "section-title"), rule));
  }
}
