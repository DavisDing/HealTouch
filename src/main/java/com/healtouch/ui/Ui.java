package com.healtouch.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class Ui {
  private static final String THEME = Ui.class.getResource("/styles/healtouch.css").toExternalForm();

  private Ui() {}

  public static void applyTheme(Scene scene) {
    scene.getStylesheets().add(THEME);
  }

  static void applyTheme(Dialog<?> dialog) {
    dialog.getDialogPane().getStylesheets().add(THEME);
  }
  private static final java.util.Set<javafx.scene.control.Dialog<?>> dialogs = new java.util.HashSet<javafx.scene.control.Dialog<?>>();
  public static Runnable sessionExpired = () -> {};
  public static Runnable activity = () -> {};
  public static Runnable openRecovery;
  public static <T> java.util.Optional<T> show(javafx.scene.control.Dialog<T> dialog) {
    if (DbWork.owner != null && DbWork.owner.isShowing() && dialog.getOwner() == null) dialog.initOwner(DbWork.owner);
    applyTheme(dialog);
    dialogs.add(dialog);
    dialog.getDialogPane().addEventFilter(javafx.scene.input.InputEvent.ANY,event->activity.run());
    try { return dialog.showAndWait(); } finally { dialogs.remove(dialog); }
  }
  public static void closeDialogs() {
    for (javafx.scene.control.Dialog<?> dialog : new java.util.ArrayList<javafx.scene.control.Dialog<?>>(dialogs)) dialog.close();
  }
  public static void moneyField(javafx.scene.control.TextField field) {
    field.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change ->
        change.getControlNewText().matches("[0-9]{0,10}(\\.[0-9]{0,2})?") ? change : null));
  }


  public static void error(Throwable e) {
    org.slf4j.LoggerFactory.getLogger(Ui.class).error("界面操作未完成", e);
    if (e instanceof com.healtouch.service.Authorization.SessionExpiredException) {
      sessionExpired.run(); return;
    }
    Alert a = new Alert(Alert.AlertType.ERROR);
    a.setTitle("操作未完成");
    a.setHeaderText(e.getMessage() == null ? "发生未预期错误" : e.getMessage());
    a.setContentText("请核对必填项目与业务规则后继续操作。");
    boolean corrupt=false;
    for(Throwable cause=e;cause!=null;cause=cause.getCause()) {
      String message=cause.getMessage();
      if(message!=null && (message.contains("损坏") || message.contains("出生日期格式无效") || message.contains("SQLITE_CORRUPT") || message.contains("SQLITE_NOTADB"))) corrupt=true;
    }
    ButtonType recovery=new ButtonType("打开备份与还原",javafx.scene.control.ButtonBar.ButtonData.OTHER);
    if(corrupt) {
      a.setContentText("发现数据完整性问题，请保留当前数据并联系管理员。详细异常已写入数据目录 logs；管理员可从完整备份恢复。");
      if(openRecovery!=null)a.getButtonTypes().add(recovery);
    }
    java.util.Optional<ButtonType> result=show(a);
    if(result.isPresent() && result.get()==recovery && openRecovery!=null)openRecovery.run();
  }

  public static void info(String text) {
    Alert a = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK);
    a.setTitle("HealTouch 门诊提示");
    a.setHeaderText(null);
    show(a);
  }

  public static boolean confirm(String text) {
    Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
    a.setTitle("请确认操作");
    a.setHeaderText(null);
    return show(a).orElse(ButtonType.CANCEL) == ButtonType.OK;
  }

  public static VBox page(String title, Node... children) {
    return page(title, null, children);
  }

  public static VBox page(String title, String subtitle, Node... children) {
    Label heading = label(title, "page-title");
    heading.setWrapText(true);
    VBox header = new VBox(5, heading);
    header.getStyleClass().add("page-heading");
    if (subtitle != null && !subtitle.isEmpty()) {
      Label detail = label(subtitle, "page-subtitle");
      detail.setWrapText(true);
      header.getChildren().add(detail);
    }
    VBox page = new VBox(16, header);
    page.getStyleClass().add("page");
    page.getChildren().addAll(children);
    return page;
  }

  static Label label(String text, String styleClass) {
    Label label = new Label(text);
    label.getStyleClass().add(styleClass);
    return label;
  }

  static Label fieldLabel(String text, Control field) {
    Label label = label(text, "field-label");
    label.setLabelFor(field);
    return label;
  }

  static VBox field(String text, Control field) {
    return new VBox(6, fieldLabel(text, field), field);
  }

  static ScrollPane scrollPane() {
    ScrollPane pane = new ScrollPane();
    pane.setFitToWidth(true);
    pane.setFocusTraversable(false);
    return pane;
  }

  public static HBox toolbar(Node... children) {
    HBox bar = new HBox(9, children);
    bar.setAlignment(Pos.CENTER_LEFT);
    bar.getStyleClass().add("toolbar-container");
    return bar;
  }

  static FlowPane actions(Node... children) {
    FlowPane row = new FlowPane(9, 8, children);
    row.setAlignment(Pos.CENTER_LEFT);
    return row;
  }

  static void emptyTable(TableView<?> table, String message) {
    table.setPlaceholder(label(message, "muted"));
  }

  public static Button primaryButton(String text) {
    Button b = new Button(text);
    b.getStyleClass().add("primary-button");
    return b;
  }

  public static Button secondaryButton(String text) {
    Button b = new Button(text);
    b.getStyleClass().add("secondary-button");
    return b;
  }

  public static Button dangerButton(String text) {
    Button b = new Button(text);
    b.getStyleClass().add("danger-button");
    return b;
  }

  public static HBox brand() {
    StackPane mark = new StackPane(UiIcon.PLUS.node());
    mark.getStyleClass().add("brand-mark");
    VBox identity = new VBox(2, label("HealTouch", "brand-name"), label("推拿门诊管理", "brand-subtitle"));
    HBox brand = new HBox(10, mark, identity);
    brand.setAlignment(Pos.CENTER_LEFT);
    brand.getStyleClass().add("brand");
    return brand;
  }

  public static VBox section(Node... children) {
    VBox box = new VBox(12, children);
    box.getStyleClass().add("card-section");
    return box;
  }

  static VBox metric(String title, Label value, UiIcon icon, boolean featured) {
    StackPane badge = new StackPane(icon.node());
    badge.getStyleClass().add("metric-icon");
    Label heading = label(title, "metric-label");
    heading.setWrapText(true);
    HBox caption = new HBox(9, badge, heading);
    caption.setAlignment(Pos.CENTER_LEFT);
    value.getStyleClass().add("metric-value");
    VBox card = section(caption, value);
    card.getStyleClass().add("metric-card");
    if (featured) card.getStyleClass().add("metric-featured");
    return card;
  }

  static GridPane columns(Node... children) {
    GridPane grid = new GridPane();
    grid.setHgap(14);
    for (int i = 0; i < children.length; i++) {
      ColumnConstraints column = new ColumnConstraints();
      column.setPercentWidth(100.0 / children.length);
      grid.getColumnConstraints().add(column);
      grid.add(children[i], i, 0);
    }
    return grid;
  }

  public static Label childBadge() { return badge("小儿", "status-warning"); }

  public static Label adultBadge() { return badge("成人", "status-informative"); }

  public static Label paidBadge() { return badge("已支付", "status-success"); }

  public static Label pendingBadge() { return badge("待收费", "status-warning"); }

  static Label badge(String text, String statusClass) {
    Label badge = label(text, "status-badge");
    badge.getStyleClass().add(statusClass);
    return badge;
  }

  public static Region spacer() {
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    return spacer;
  }
}
