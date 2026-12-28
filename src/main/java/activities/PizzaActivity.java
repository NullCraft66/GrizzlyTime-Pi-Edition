package activities;

import databases.DatabaseProcess;
import helpers.AlertUtils;
import helpers.Constants;
import helpers.LoggingUtils;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Level;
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

  public void openRequest() {
    MeetingActivity meeting = MeetingActivity.getActiveInstance();
    if (meeting == null || !meeting.isPizzaEnabled()) {
      GrizzlyScene.setMessageBoxText("Pizza requests are not enabled for this meeting.");
      return;
    }

    String[] request = alertUtils.getPizzaRequest();
    if (request == null) return;

    Thread worker =
        new Thread(
            () -> {
              try {
                submitRequest(meeting, request);
                GrizzlyScene.setMessageBoxText("Pizza request saved.");
              } catch (IllegalArgumentException e) {
                GrizzlyScene.setMessageBoxText(e.getMessage());
              } catch (Exception e) {
                LoggingUtils.log(Level.WARNING, e);
                GrizzlyScene.setMessageBoxText(
                    "Unable to save the pizza request. Please try again.");
              }
            },
            "pizza-request");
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

    int targetRow = findExistingRequest(rows, meetingLabel, studentId);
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

  private int findExistingRequest(List<List<Object>> rows, String meetingLabel, String studentId) {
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
}
