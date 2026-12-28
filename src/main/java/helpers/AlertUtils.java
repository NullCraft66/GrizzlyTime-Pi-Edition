package helpers;

import java.util.ArrayList;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.application.Platform;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Text;
import javafx.stage.Stage;

/**
 * @author Dalton Smith AlertUtils Various alert utility methods used throughout the application
 *     https://code.makery.ch/blog/javafx-dialogs-official/
 */
public class AlertUtils {

  public static Stage stage = null;

  // create alert
  public boolean createAlert(String title, String header, String content) {

    // ensure that we always show the dialog on the main UI thread
    if (Platform.isFxApplicationThread()) {
      return customDialog(title, header, content);

    } else {

      AtomicBoolean temp = new AtomicBoolean();

      Platform.runLater(() -> temp.set(customDialog(title, header, content)));

      return temp.get();
    }
  }

  // confirm new user registration
  public boolean confirmInput(String message) {
    AtomicBoolean tempBoolean = new AtomicBoolean();
    AtomicBoolean isSet = new AtomicBoolean();

    if (Platform.isFxApplicationThread()) {
      return customDialog("Confirm Login/Logout", "Confirm Login/Logout", message);

    } else {
      Platform.runLater(
          () -> {
            tempBoolean.set(customDialog("Confirm Login/Logout", "Confirm Login/Logout", message));
            isSet.set(true);
          });

      while (!isSet.get()) {
        // wait for the user to confirm the dialog
      }

      Boolean result = tempBoolean.get();
      System.out.println(result);
      return tempBoolean.get();
    }
  }

  /** Confirm a user's name before changing their login state. */
  public boolean confirmUserName(String firstName, String lastName) {
    return confirmInput("Are you " + firstName + " " + lastName + "?");
  }

  public boolean confirmUserNameFromBackground(String displayName) {
    return confirmInput("Are you " + displayName.trim() + "?");
  }

  /** Ask for a replacement ID after the scanned ID was rejected. */
  public String getIdentityLookup() {
    if (Platform.isFxApplicationThread()) {
      return showIdentityLookupDialog();
    }

    AtomicReference<String> result = new AtomicReference<>(null);
    AtomicBoolean isSet = new AtomicBoolean(false);
    Platform.runLater(
        () -> {
          result.set(showIdentityLookupDialog());
          isSet.set(true);
        });
    while (!isSet.get()) {}
    return result.get();
  }

  public String getMeetingAdminAction() {
    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
    ImageView icon = new ImageView(new Image(Constants.kApplicationIcon));
    icon.setFitWidth(40);
    icon.setFitHeight(40);
    icon.setPreserveRatio(true);
    alert.setGraphic(icon);
    alert.initOwner(stage);
    alert.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    alert.getDialogPane().getStyleClass().add("myDialog");
    ImageView dialogIcon = new ImageView(new Image(Constants.kApplicationIcon));
    dialogIcon.setFitWidth(40);
    dialogIcon.setFitHeight(40);
    dialogIcon.setPreserveRatio(true);
    alert.setGraphic(dialogIcon);
    alert.setTitle("Meeting Controls");
    alert.setHeaderText("Choose a meeting action");
    ButtonType end = new ButtonType("End Meeting");
    ButtonType extend = new ButtonType("Extend Meeting");
    ButtonType start = new ButtonType("Start Meeting");
    alert.getButtonTypes().setAll(start, end, extend, ButtonType.CANCEL);
    Optional<ButtonType> result = alert.showAndWait();
    if (!result.isPresent() || result.get() == ButtonType.CANCEL) return null;
    if (result.get() == start) return "START";
    return result.get() == end ? "END" : "EXTEND";
  }

  public String[] getNewMeeting() {
    TextInputDialog nameDialog = new TextInputDialog("Meeting");
    nameDialog.initOwner(stage);
    nameDialog.setTitle("Start Meeting");
    nameDialog.setHeaderText("Enter a name for the new meeting.");
    nameDialog.setContentText("Meeting name:");
    Optional<String> name = nameDialog.showAndWait();
    if (!name.isPresent() || name.get().trim().isEmpty()) return null;

    TextInputDialog durationDialog = new TextInputDialog("1:00");
    durationDialog.initOwner(stage);
    durationDialog.setTitle("Start Meeting");
    durationDialog.setHeaderText("Enter the meeting duration as hours:minutes.");
    durationDialog.setContentText("Duration:");
    Optional<String> duration = durationDialog.showAndWait();
    if (!duration.isPresent()) return null;

    Boolean pizzaEnabled = confirmPizzaOrdering();
    if (pizzaEnabled == null) return null;
    return new String[] {
      name.get().trim(), duration.get().trim(), Boolean.toString(pizzaEnabled)
    };
  }

  /** Returns true when this meeting should accept pizza requests, or null when cancelled. */
  private Boolean confirmPizzaOrdering() {
    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
    alert.initOwner(stage);
    alert.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    alert.getDialogPane().getStyleClass().add("myDialog");
    alert.setTitle("Pizza Requests");
    alert.setHeaderText("Enable pizza requests for this meeting?");
    alert.setContentText("Attendees will be able to submit or update their topping preferences.");

    ButtonType enable = new ButtonType("Enable");
    ButtonType skip = new ButtonType("No Pizza");
    alert.getButtonTypes().setAll(enable, skip, ButtonType.CANCEL);

    Optional<ButtonType> result = alert.showAndWait();
    if (!result.isPresent() || result.get() == ButtonType.CANCEL) return null;
    return result.get() == enable;
  }

  public String getPizzaOrderAction() {
    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
    alert.initOwner(stage);
    alert.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    alert.getDialogPane().getStyleClass().add("myDialog");
    alert.setTitle("Pizza Order");
    alert.setHeaderText("What would you like to do?");
    ButtonType request = new ButtonType("Request / Edit Pizza");
    ButtonType summary = new ButtonType("Summary");
    alert.getButtonTypes().setAll(request, summary, ButtonType.CANCEL);

    Optional<ButtonType> result = alert.showAndWait();
    if (!result.isPresent() || result.get() == ButtonType.CANCEL) return null;
    return result.get() == request ? "REQUEST" : "SUMMARY";
  }

  public String getPizzaRequestId() {
    TextInputDialog dialog = new TextInputDialog();
    dialog.initOwner(stage);
    dialog.setTitle("Pizza Order");
    dialog.setHeaderText("Enter your ID to review or edit your request.");
    dialog.setContentText("Student or mentor ID:");
    Optional<String> result = dialog.showAndWait();
    if (!result.isPresent() || result.get().trim().isEmpty()) return null;
    return result.get().trim();
  }

  /** Collects one attendee's pizza preference for the currently active meeting. */
  public String[] getPizzaRequest(String studentId, String existingToppings, String existingNotes) {
    Dialog<String[]> dialog = new Dialog<>();
    dialog.initOwner(stage);
    dialog.setTitle("Pizza Request");
    dialog.setHeaderText("Review or edit your toppings");
    dialog.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    dialog.getDialogPane().getStyleClass().add("myDialog");

    ButtonType submit = new ButtonType("Save Request", ButtonBar.ButtonData.OK_DONE);
    dialog.getDialogPane().getButtonTypes().addAll(submit, ButtonType.CANCEL);

    GridPane grid = new GridPane();
    grid.setHgap(10);
    grid.setVgap(8);
    grid.setPadding(new Insets(12));

    Label idLabel = new Label("ID: " + studentId);
    grid.add(idLabel, 0, 0);
    GridPane.setColumnSpan(idLabel, 3);

    String[] toppingNames = {
      "Cheese",
      "Pepperoni",
      "Sausage",
      "Ham",
      "Mushrooms",
      "Onions",
      "Peppers",
      "Olives",
      "Pineapple"
    };
    ArrayList<CheckBox> toppings = new ArrayList<>();
    String storedToppings = existingToppings == null ? "" : existingToppings.trim();
    StringBuilder customToppings = new StringBuilder();
    for (int i = 0; i < toppingNames.length; i++) {
      CheckBox topping = new CheckBox(toppingNames[i]);
      if (containsTopping(storedToppings, toppingNames[i])) topping.setSelected(true);
      toppings.add(topping);
      grid.add(topping, i % 3, 1 + i / 3);
    }

    if (storedToppings.isEmpty()) toppings.get(0).setSelected(true);
    for (String part : storedToppings.split(",")) {
      String value = part.trim();
      if (value.isEmpty() || "plain".equalsIgnoreCase(value)) continue;
      boolean known = false;
      for (String toppingName : toppingNames) {
        if (toppingName.equalsIgnoreCase(value)) {
          known = true;
          break;
        }
      }
      if (!known) {
        if (customToppings.length() > 0) customToppings.append(", ");
        customToppings.append(value);
      }
    }

    TextField other = new TextField();
    other.setPromptText("Other toppings, comma separated (optional)");
    other.setId("textField");
    other.setText(customToppings.toString());
    GridPane.setColumnSpan(other, 3);
    grid.add(other, 0, 4);

    TextField notes = new TextField();
    notes.setPromptText("Notes or allergies (optional)");
    notes.setId("textField");
    notes.setText(existingNotes == null ? "" : existingNotes);
    GridPane.setColumnSpan(notes, 3);
    grid.add(notes, 0, 5);

    dialog.getDialogPane().setContent(grid);
    Node submitButton = dialog.getDialogPane().lookupButton(submit);
    submitButton.setDisable(false);
    Platform.runLater(() -> submitButton.requestFocus());

    dialog.setResultConverter(
        button -> {
          if (button != submit) return null;
          ArrayList<String> selected = new ArrayList<>();
          for (CheckBox topping : toppings) {
            if (topping.isSelected()) selected.add(topping.getText());
          }
          String otherToppings = other.getText().trim();
          if (!otherToppings.isEmpty()) selected.add(otherToppings);
          String toppingText = selected.isEmpty() ? "Plain" : String.join(", ", selected);
          return new String[] {studentId, toppingText, notes.getText().trim()};
        });

    Optional<String[]> result = dialog.showAndWait();
    return result.orElse(null);
  }

  private boolean containsTopping(String toppings, String topping) {
    for (String part : toppings.split(",")) {
      if (topping.equalsIgnoreCase(part.trim())) return true;
    }
    return false;
  }

  public void showPizzaSummary(String summary) {
    Dialog<Void> dialog = new Dialog<>();
    dialog.initOwner(stage);
    dialog.setTitle("Pizza Order Summary");
    dialog.setHeaderText("Current meeting requests");
    dialog.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    dialog.getDialogPane().getStyleClass().add("myDialog");
    dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

    TextArea text = new TextArea(summary);
    text.setEditable(false);
    text.setWrapText(true);
    text.setPrefRowCount(14);
    text.setPrefColumnCount(45);
    dialog.getDialogPane().setContent(text);
    dialog.showAndWait();
  }

  public long[] getMeetingExtension() {
    TextInputDialog dialog = new TextInputDialog("0:30");
    dialog.initOwner(stage);
    dialog.setTitle("Extend Meeting");
    dialog.setHeaderText("Enter additional time as hours:minutes");
    dialog.setContentText("Extension:");
    Optional<String> result = dialog.showAndWait();
    if (!result.isPresent()) return null;
    try {
      String[] parts = result.get().trim().split(":");
      long hours = Long.parseLong(parts[0]);
      long minutes = parts.length > 1 ? Long.parseLong(parts[1]) : 0;
      if (hours < 0 || minutes < 0 || minutes > 59) return null;
      return new long[] {hours, minutes};
    } catch (Exception e) {
      return null;
    }
  }

  private String showIdentityLookupDialog() {
    TextInputDialog dialog = new TextInputDialog();
    dialog.initOwner(stage);
    dialog.setTitle("Find Your ID");
    dialog.setHeaderText("Search using your name or email address.");
    dialog.setContentText("Name or email:");
    dialog.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    dialog.getEditor().requestFocus();
    Optional<String> result = dialog.showAndWait();
    return result.orElse(null);
  }

  private boolean customDialog(String title, String header, String message) {
    // Create the custom dialog.
    Dialog dialog = new Dialog<>();
    dialog.setTitle(title);
    dialog.setHeaderText(header);
    dialog.initOwner(stage);

    dialog.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    dialog.getDialogPane().getStyleClass().add("myDialog");

    // Set Custom Icon
    Stage stage = (Stage) dialog.getDialogPane().getScene().getWindow();
    stage.getIcons().add(new Image(Constants.kApplicationIcon));

    // Set the button types.
    ButtonType confirmButton = new ButtonType("Ok", ButtonBar.ButtonData.OK_DONE);
    dialog.getDialogPane().getButtonTypes().addAll(confirmButton, ButtonType.CANCEL);

    Image image = new Image(Constants.kBearImage);
    ImageView imageView = new ImageView(image);

    imageView.setPreserveRatio(Constants.kBearPreserveRatio);
    imageView.setFitWidth(Constants.kBearImageWidth);

    // Set the icon (must be included in the project).
    dialog.setGraphic(imageView);

    // Create the username and password labels and fields.
    GridPane grid = new GridPane();
    grid.setHgap(10);
    grid.setVgap(10);
    grid.setId("customDialog");

    Text text = new Text(message);
    text.setWrappingWidth(Constants.kWordWrapWidth);

    grid.add(text, 0, 0);

    dialog.getDialogPane().setContent(grid);

    Optional result = dialog.showAndWait();

    if (!result.isPresent()) {
      return false;
    }

    ButtonType buttonInfo = (ButtonType) result.get();

    return buttonInfo.getButtonData() == ButtonBar.ButtonData.OK_DONE;
  }

  public ArrayList<String> getUserInfo() {

    // run on FX application thread
    if (Platform.isFxApplicationThread()) {
      return showAuthDialog();

    } else {
      AtomicReference<ArrayList<String>> temp = new AtomicReference<>();
      AtomicReference<Boolean> isSet = new AtomicReference<>();

      isSet.set(false);
      Platform.runLater(
          () -> {
            temp.set(showAuthDialog());
            isSet.set(true);
          });

      // wait until the user has finished dialog
      while (!isSet.get()) {}

      return temp.get();
    }
  }

  public String showSpreadsheetDialog() {
    // Create the custom dialog.
    Dialog dialog = new Dialog<>();

    dialog.initOwner(stage);

    // Set Custom Icon
    Stage stage = (Stage) dialog.getDialogPane().getScene().getWindow();
    stage.getIcons().add(new Image(Constants.kApplicationIcon));

    dialog.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    dialog.getDialogPane().getStyleClass().add("accountDialog");

    dialog.setTitle("Spreadsheet Verification!");
    dialog.setHeaderText("Please input your spreadsheet URL\n and press confirm!");

    // Set the button types.
    ButtonType loginButtonType = new ButtonType("Confirm", ButtonBar.ButtonData.OK_DONE);
    dialog.getDialogPane().getButtonTypes().addAll(loginButtonType, ButtonType.CANCEL);

    // Create the username and password labels and fields.
    GridPane grid = new GridPane();
    grid.setHgap(10);
    grid.setVgap(10);
    grid.setPadding(new Insets(20, 10, 10, 10));
    grid.setAlignment(Pos.CENTER);
    grid.setId("accountGrid");

    // Keep the label and input columns wide enough for the registration text.
    ColumnConstraints labelColumn = new ColumnConstraints();
    labelColumn.setMinWidth(205);
    labelColumn.setPrefWidth(205);
    ColumnConstraints inputColumn = new ColumnConstraints();
    inputColumn.setMinWidth(300);
    inputColumn.setPrefWidth(300);
    grid.getColumnConstraints().addAll(labelColumn, inputColumn);
    grid.setMinWidth(535);
    grid.setPrefWidth(535);

    TextField sheet = new TextField("");
    sheet.setMinWidth(400);

    grid.add(sheet, 0, 0);

    dialog.getDialogPane().setContent(grid);

    Node button = dialog.getDialogPane().lookupButton(loginButtonType);

    button.setDisable(true);

    sheet
        .textProperty()
        .addListener(
            (observable, oldValue, newValue) -> {
              if (newValue.contains("/d/")) {
                button.setDisable(false);
              } else {
                button.setDisable(true);
              }
            });

    Platform.runLater(sheet::requestFocus);

    Optional<ButtonType> result = dialog.showAndWait();

    if (!result.isPresent()) {
      CommonUtils.exitApplication();
      return "";
    }

    ButtonType resultButtonType = result.get();

    String spreadsheet = "";
    if (resultButtonType.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
      spreadsheet = sheet.getText().split("/d/")[1].split("/")[0];
      LoggingUtils.log(Level.INFO, "Using ID of " + spreadsheet);
    } else {
      CommonUtils.exitApplication();
    }

    return spreadsheet;
  }

  private ArrayList<String> showAuthDialog() {
    // Create the custom dialog.
    Dialog dialog = new Dialog<>();

    dialog.initOwner(stage);

    // Set Custom Icon
    Stage stage = (Stage) dialog.getDialogPane().getScene().getWindow();
    stage.getIcons().add(new Image(Constants.kApplicationIcon));

    dialog.getDialogPane().getStylesheets().add(Constants.kRootStylesheet);
    dialog.getDialogPane().getStyleClass().add("accountDialog");

    dialog.setTitle("New User Detected");
    dialog.setHeaderText("Please complete user registration!");

    // Set the button types.
    ButtonType loginButtonType = new ButtonType("Create Account", ButtonBar.ButtonData.OK_DONE);
    dialog.getDialogPane().getButtonTypes().addAll(loginButtonType, ButtonType.CANCEL);

    // Create the username and password labels and fields.
    GridPane grid = new GridPane();
    grid.setHgap(10);
    grid.setVgap(10);
    grid.setPadding(new Insets(20, 10, 10, 10));
    grid.setAlignment(Pos.CENTER);
    grid.setId("accountGrid");

    TextField firstName = new TextField("");
    // GridPane.setHgrow(firstName, Priority.ALWAYS);
    TextField lastName = new TextField("");

    TextField email = new TextField("");

    firstName.setId("textField");
    lastName.setId("textField");

    firstName.setPromptText("");
    lastName.setPromptText("");

    email.setPromptText("");

    email.setId("textField");

    ToggleGroup studentRadioGroup = new ToggleGroup();

    RadioButton mentorRadio = new RadioButton("Mentor");
    RadioButton studentRadio = new RadioButton("Student");

    studentRadio.fire();

    mentorRadio.setToggleGroup(studentRadioGroup);
    studentRadio.setToggleGroup(studentRadioGroup);

    String otherPronounsOption = "Other (please enter)";
    ComboBox<String> pronouns = new ComboBox<>();
    pronouns
        .getItems()
        .addAll("Prefer not to say", "He/Him", "She/Her", "They/Them", otherPronounsOption);
    pronouns.setValue("Prefer not to say");
    pronouns.setId("pronounsCombo");
    pronouns.setMinWidth(300);
    pronouns.setPrefWidth(300);
    pronouns.setMaxWidth(300);

    TextField otherPronouns = new TextField();
    otherPronouns.setPromptText("Enter preferred pronouns");
    otherPronouns.setId("textField");
    otherPronouns.setVisible(false);
    otherPronouns.setManaged(false);

    grid.add(new Label("First Name:"), 0, 0);
    grid.add(firstName, 1, 0);
    grid.add(new Label("Last Name:"), 0, 1);
    grid.add(lastName, 1, 1);
    grid.add(new Label("Email:"), 0, 2);
    grid.add(email, 1, 2);

    grid.add(new Label("Pronouns (optional):"), 0, 3);
    grid.add(pronouns, 1, 3);
    grid.add(otherPronouns, 1, 4);

    GridPane.setHalignment(grid, HPos.CENTER);

    GridPane.setHalignment(studentRadio, HPos.CENTER);
    GridPane.setHalignment(studentRadio, HPos.CENTER);

    grid.add(studentRadio, 0, 5);
    grid.add(mentorRadio, 1, 5);

    dialog.getDialogPane().setContent(grid);

    Node button = dialog.getDialogPane().lookupButton(loginButtonType);

    button.setDisable(true);

    Pattern emailPattern =
        Pattern.compile("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", Pattern.CASE_INSENSITIVE);
    Runnable updateRegistrationButton =
        () -> {
          boolean validEmail = emailPattern.matcher(email.getText().trim()).matches();
          boolean validOtherPronouns =
              !"Other".equals(pronouns.getValue()) || !otherPronouns.getText().trim().isEmpty();
          button.setDisable(!validEmail || !validOtherPronouns);
        };

    email.textProperty().addListener((observable, oldValue, newValue) -> updateRegistrationButton.run());
    pronouns
        .valueProperty()
        .addListener(
            (observable, oldValue, newValue) -> {
              boolean otherSelected = otherPronounsOption.equals(newValue);
              otherPronouns.setVisible(otherSelected);
              otherPronouns.setManaged(otherSelected);
              updateRegistrationButton.run();
            });
    otherPronouns
        .textProperty()
        .addListener((observable, oldValue, newValue) -> updateRegistrationButton.run());

    // Request focus on the firstname field by default.
    Platform.runLater(firstName::requestFocus);

    Optional<ButtonType> result = dialog.showAndWait();

    ArrayList<String> data = new ArrayList<>();

    if (!result.isPresent()) {
      data.add("FALSE");
      return data;
    }

    ButtonType resultButtonType = result.get();

    if (resultButtonType.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
      data.add("TRUE");
      data.add(firstName.getText());
      data.add(lastName.getText());
      data.add(email.getText());

      String pronounValue = pronouns.getValue();
      if (otherPronounsOption.equals(pronounValue)) {
        pronounValue = otherPronouns.getText().trim();
      } else if ("Prefer not to say".equals(pronounValue)) {
        pronounValue = "";
      }
      data.add(pronounValue);

      data.add(mentorRadio.isSelected() ? "MENTOR" : "STUDENT");

    } else {
      data.add("FALSE");
    }

    return data;
  }
}
