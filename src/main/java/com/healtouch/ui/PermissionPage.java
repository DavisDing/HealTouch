package com.healtouch.ui;

import com.healtouch.app.AppServices;
import com.healtouch.model.Permission;
import com.healtouch.model.RoleCode;
import com.healtouch.model.UserSession;
import java.util.EnumSet;
import javafx.collections.FXCollections;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class PermissionPage {
  private final AppServices services;
  private final UserSession session;

  public PermissionPage(AppServices services, UserSession session) {
    this.services = services;
    this.session = session;
  }

  public Parent node() {
    ComboBox<RoleCode> role =
        new ComboBox<RoleCode>(FXCollections.observableArrayList(RoleCode.values()));
    role.setValue(RoleCode.RECEPTION);
    ListView<Permission> permissions =
        new ListView<Permission>(FXCollections.observableArrayList(Permission.values()));
    permissions.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    Runnable load =
        () -> {
          permissions.setItems(FXCollections.observableArrayList(role.getValue()==RoleCode.ADMIN
              ? java.util.Arrays.asList(Permission.values())
              : java.util.Arrays.asList(Permission.values()).stream().filter(p -> p!=Permission.SYSTEM_MANAGE && p!=Permission.DISCOUNT_APPLY).collect(java.util.stream.Collectors.toList())));
          permissions.getSelectionModel().clearSelection();
          for (Permission p : DbWork.read(services.permissions::permissionsFor, session, role.getValue()))
            permissions.getSelectionModel().select(p);
        };
    role.setOnAction(e -> load.run());
    Button save = Ui.primaryButton("保存权限");
    save.setOnAction(
        e -> {
          try {
            if (role.getValue() == RoleCode.ADMIN)
              throw new IllegalArgumentException("系统管理员为内置角色，始终拥有全部权限");
            EnumSet<Permission> selected = EnumSet.noneOf(Permission.class);
            selected.addAll(permissions.getSelectionModel().getSelectedItems());
            DbWork.write(services.permissions::update, session, role.getValue(), selected);
            Ui.info("角色权限已保存，角色变更即时生效。");
          } catch (Exception ex) {
            Ui.error(ex);
          }
        });
    load.run();
    VBox access = Ui.section(Ui.fieldLabel("操作权限", permissions), permissions);
    VBox.setVgrow(permissions, Priority.ALWAYS);
    VBox.setVgrow(access, Priority.ALWAYS);
    return Ui.page("权限管理", "保存后立即生效。", Ui.toolbar(Ui.fieldLabel("角色", role), role, Ui.spacer(), save), access);
  }
}
