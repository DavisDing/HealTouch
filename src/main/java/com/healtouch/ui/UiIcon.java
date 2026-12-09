package com.healtouch.ui;

import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Small line icons drawn with JavaFX shapes so they follow the surrounding control's palette. */
enum UiIcon {
  DASHBOARD, PATIENTS, TREATMENT, BILLS, REFUNDS, DEPOSITS, REPORTS,
  USERS, PERMISSIONS, BACKUPS, CATALOG, LOGOUT, PLUS, ARROW;

  StackPane node() {
    Group drawing;
    switch (this) {
      case DASHBOARD:
        drawing = new Group(outline(2, 2, 8, 2, 8, 8, 2, 8, 2, 2),
            outline(12, 2, 18, 2, 18, 8, 12, 8, 12, 2),
            outline(2, 12, 8, 12, 8, 18, 2, 18, 2, 12),
            outline(12, 12, 18, 12, 18, 18, 12, 18, 12, 12));
        break;
      case PATIENTS:
        drawing = new Group(new Circle(10, 5.5, 3.5),
            outline(3, 18, 3, 15, 6, 12, 14, 12, 17, 15, 17, 18, 3, 18));
        break;
      case TREATMENT:
        drawing = new Group(outline(2, 10, 6, 10, 8.5, 4, 12, 16, 14, 10, 18, 10));
        break;
      case BILLS:
        drawing = new Group(outline(4, 2, 16, 2, 16, 18, 13, 16, 10, 18, 7, 16, 4, 18, 4, 2),
            outline(7, 7, 13, 7), outline(7, 11, 13, 11));
        break;
      case REFUNDS:
        drawing = new Group(outline(8, 3, 3, 8, 8, 13), outline(3, 8, 14, 8, 17, 11, 17, 14, 14, 17, 10, 17));
        break;
      case DEPOSITS:
        drawing = new Group(outline(17, 5, 17, 3, 3, 3, 3, 17, 17, 17, 17, 5, 3, 5),
            outline(17, 9, 12, 9, 12, 13, 17, 13));
        break;
      case REPORTS:
        drawing = new Group(outline(3, 3, 3, 17, 17, 17), outline(7, 13, 7, 10),
            outline(11, 13, 11, 6), outline(15, 13, 15, 3));
        break;
      case USERS:
        drawing = new Group(new Circle(8, 6, 3),
            outline(2, 17, 2, 15, 5, 12, 11, 12, 14, 15, 14, 17),
            outline(13, 3, 16, 4, 17, 6, 16, 8, 14, 9), outline(15, 12, 18, 15, 18, 17));
        break;
      case PERMISSIONS:
        drawing = new Group(outline(10, 2, 17, 5, 16, 12, 13, 16, 10, 18, 7, 16, 4, 12, 3, 5, 10, 2),
            outline(7, 10, 9, 12, 13, 8));
        break;
      case BACKUPS:
        drawing = new Group(outline(4, 10, 3, 10, 3, 17, 17, 17, 17, 10, 16, 10),
            outline(10, 2, 10, 12), outline(6, 6, 10, 2, 14, 6));
        break;
      case CATALOG:
        drawing = new Group(outline(5, 3, 17, 3, 17, 17, 5, 17, 5, 3), outline(2, 6, 8, 6),
            outline(2, 10, 8, 10), outline(2, 14, 8, 14), outline(11, 7, 14, 7), outline(11, 11, 14, 11));
        break;
      case LOGOUT:
        drawing = new Group(outline(9, 3, 3, 3, 3, 17, 9, 17), outline(8, 10, 18, 10),
            outline(14, 6, 18, 10, 14, 14));
        break;
      case PLUS:
        drawing = new Group(outline(3, 10, 17, 10), outline(10, 3, 10, 17));
        break;
      case ARROW:
        drawing = new Group(outline(4, 10, 16, 10), outline(11, 5, 16, 10, 11, 15));
        break;
      default:
        throw new AssertionError(this);
    }
    for (javafx.scene.Node child : drawing.getChildren()) {
      Shape line = (Shape) child;
      line.getStyleClass().add("icon-line");
      line.setStrokeLineCap(StrokeLineCap.ROUND);
      line.setStrokeLineJoin(StrokeLineJoin.ROUND);
    }
    StackPane icon = new StackPane(drawing);
    icon.getStyleClass().add("line-icon");
    icon.setMinSize(20, 20);
    icon.setPrefSize(20, 20);
    icon.setMaxSize(20, 20);
    icon.setMouseTransparent(true);
    return icon;
  }

  private static Path outline(double... points) {
    Path path = new Path(new MoveTo(points[0], points[1]));
    for (int i = 2; i < points.length; i += 2) {
      path.getElements().add(new LineTo(points[i], points[i + 1]));
    }
    return path;
  }
}
