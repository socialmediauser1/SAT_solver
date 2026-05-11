## 1. UI Changes

- [x] 1.1 Remove the Edit button from the main course sidebar FXML.
- [x] 1.2 Ensure Add and Remove controls keep their current layout and behavior.

## 2. Controller Cleanup

- [x] 2.1 Remove unused `onEditCourse` wiring if no longer referenced.
- [x] 2.2 Keep or remove course-editor helper paths based on whether Add still depends on them.

## 3. Verification

- [x] 3.1 Compile the JavaFX application after FXML/controller changes.
- [x] 3.2 Verify the main scheduler window does not show an Edit course action after courses are added.
- [x] 3.3 Verify adding and removing courses still works.
