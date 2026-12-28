package activities;

import databases.DatabaseProcess;
import helpers.AlertUtils;
import helpers.Constants;
import helpers.LoggingUtils;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import javafx.application.Platform;
import scenes.GrizzlyScene;

/** Collects and stores optional pizza topping requests for the active meeting. */
public class PizzaActivity {
  private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
  private static final String[] HEADERS = {
    "Meeting", "Date", "Student ID", "Name", "Toppings", "Notes", "Updated"
  };

  private final DatabaseProcess database = new DatabaseProcess();
  private final UserActivity users;
  private final AlertUtils alertUtils = new AlertUtils();

  public PizzaActivity(UserActivity users) {
    this.users = users;
  }

  public void openOrderMenu() {
    MeetingActivity meeting = MeetingActivity.getActiveInstance();
    if (meeting == null || !meeting.isPizzaEnabled()) {
      GrizzlyScene.setMessageBoxText("Pizza requests are not enabled for this meeting.");
      return;
    }

    String action = alertUtils.getPizzaOrderAction();
    if ("SUMMARY".equals(action)) {
      showSummary(meeting);
      return;
    }
    if (!"REQUEST".equals(action)) return;

    String studentId = alertUtils.getPizzaRequestId();
    if (studentId == null) return;
    openRequestForUser(meeting, studentId);
  }

  /** Opens the request form for a user who just signed in, without asking for the ID again. */
  public void promptForSignedInUser(String studentId) {
    MeetingActivity meeting = MeetingActivity.getActiveInstance();
    if (meeting == null || !meeting.isPizzaEnabled()) return;
    openRequestForUser(meeting, studentId);
  }

  private void openRequestForUser(MeetingActivity meeting, String studentId) {
    if (studentId == null || studentId.trim().isEmpty()) return;
    studentId = studentId.trim();
    if (!users.isValidID(studentId)) {
      GrizzlyScene.setMessageBoxText("Enter a valid numeric ID.");
      return;
    }

    final String requestStudentId = studentId;
    Thread worker =
        new Thread(
            () -> {
              try {
                List<List<Object>> rows = database.returnWorksheetData(Constants.kPizzaSheet);
                String[] existing =
                    findExistingRequest(rows, meeting.getActiveMeetingLabel(), requestStudentId);
                Platform.runLater(
                    () -> {
                      String[] request =
                          alertUtils.getPizzaRequest(
                              requestStudentId,
                              existing == null ? "" : existing[0],
                              existing == null ? "" : existing[1]);
                      if (request != null) saveRequest(meeting, request);
                    });
              } catch (Exception e) {
                LoggingUtils.log(Level.WARNING, e);
                GrizzlyScene.setMessageBoxText(
                    "Unable to load the pizza request. Please try again.");
              }
            },
            "pizza-request");
    worker.setDaemon(true);
    worker.start();
  }

  private void saveRequest(MeetingActivity meeting, String[] request) {
    Thread worker =
        new Thread(
            () -> {
              try {
                submitRequest(meeting, request);
                GrizzlyScene.setMessageBoxText("Pizza request saved.");
              } catch (Exception e) {
                LoggingUtils.log(Level.WARNING, e);
                GrizzlyScene.setMessageBoxText(
                    "Unable to save the pizza request. Please try again.");
              }
            },
            "pizza-request-save");
    worker.setDaemon(true);
    worker.start();
  }

  private void showSummary(MeetingActivity meeting) {
    Thread worker =
        new Thread(
            () -> {
              try {
                List<List<Object>> rows = database.returnWorksheetData(Constants.kPizzaSheet);
                String summary = buildSummary(rows, meeting.getActiveMeetingLabel());
                Platform.runLater(() -> alertUtils.showPizzaSummary(summary));
              } catch (Exception e) {
                LoggingUtils.log(Level.WARNING, e);
                GrizzlyScene.setMessageBoxText("Unable to load the pizza summary.");
              }
            },
            "pizza-summary");
    worker.setDaemon(true);
    worker.start();
  }

  private void submitRequest(MeetingActivity meeting, String[] request) throws Exception {
    String studentId = request[0].trim();
    if (!users.isValidID(studentId)) {
      throw new IllegalArgumentException("Enter a valid numeric ID.");
    }

    String name = users.getUserDisplayName(studentId);
    if (name == null || name.trim().isEmpty()) name = "Unknown user";

    String meetingLabel = meeting.getActiveMeetingLabel();
    String date = LocalDateTime.now().toLocalDate().toString();
    String updated = LocalDateTime.now().format(TIMESTAMP);
    List<List<Object>> rows = database.returnWorksheetData(Constants.kPizzaSheet);

    int targetRow = findExistingRequestRow(rows, meetingLabel, studentId);
    if (targetRow < 0) {
      if (rows == null || rows.isEmpty()) {
        for (int i = 0; i < HEADERS.length; i++) {
          database.updateSpreadSheet(1, i + 1, HEADERS[i], Constants.kPizzaSheet);
        }
        targetRow = 2;
      } else {
        targetRow = rows.size() + 1;
      }
    }

    String[] values = {
      meetingLabel, date, studentId, name.trim(), request[1], request[2], updated
    };
    for (int i = 0; i < values.length; i++) {
      database.updateSpreadSheet(targetRow, i + 1, values[i], Constants.kPizzaSheet);
    }
  }

  private String[] findExistingRequest(
      List<List<Object>> rows, String meetingLabel, String studentId) {
    if (rows == null) return null;
    for (int i = 1; i < rows.size(); i++) {
      List<Object> row = rows.get(i);
      if (row.size() > 2
          && meetingLabel.equals(String.valueOf(row.get(0)).trim())
          && studentId.equals(String.valueOf(row.get(2)).trim())) {
        return new String[] {
          row.size() > 4 ? String.valueOf(row.get(4)).trim() : "",
          row.size() > 5 ? String.valueOf(row.get(5)).trim() : ""
        };
      }
    }
    return null;
  }

  private int findExistingRequestRow(
      List<List<Object>> rows, String meetingLabel, String studentId) {
    if (rows == null) return -1;
    for (int i = 1; i < rows.size(); i++) {
      List<Object> row = rows.get(i);
      if (row.size() > 2
          && meetingLabel.equals(String.valueOf(row.get(0)).trim())
          && studentId.equals(String.valueOf(row.get(2)).trim())) {
        return i + 1;
      }
    }
    return -1;
  }

  private String buildSummary(List<List<Object>> rows, String meetingLabel) {
    Map<String, Integer> toppingCounts = new LinkedHashMap<>();
    StringBuilder notes = new StringBuilder();
    int requestCount = 0;

    if (rows != null) {
      for (int i = 1; i < rows.size(); i++) {
        List<Object> row = rows.get(i);
        if (row.size() < 5 || !meetingLabel.equals(String.valueOf(row.get(0)).trim())) continue;
        requestCount++;
        for (String topping : String.valueOf(row.get(4)).split(",")) {
          String value = topping.trim();
          if (value.isEmpty() || "plain".equalsIgnoreCase(value)) continue;
          toppingCounts.put(value, toppingCounts.getOrDefault(value, 0) + 1);
        }
        if (row.size() > 5 && !String.valueOf(row.get(5)).trim().isEmpty()) {
          if (notes.length() > 0) notes.append("\n");
          String name = row.size() > 3 ? String.valueOf(row.get(3)).trim() : "Unknown user";
          notes.append("- ").append(name).append(": ").append(String.valueOf(row.get(5)).trim());
        }
      }
    }

    StringBuilder summary = new StringBuilder();
    summary.append("Meeting: ").append(meetingLabel).append("\n");
    summary.append("Requests: ").append(requestCount).append("\n\n");
    summary.append("Toppings\n");
    if (toppingCounts.isEmpty()) {
      summary.append("- Plain / no toppings\n");
    } else {
      toppingCounts.forEach(
          (topping, count) ->
              summary.append("- ").append(topping).append(": ").append(count).append("\n"));
    }
    summary.append("\nAllergies / notes\n");
    summary.append(notes.length() == 0 ? "- None listed" : notes);
    return summary.toString();
  }
}
