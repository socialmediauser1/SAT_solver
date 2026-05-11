## ADDED Requirements

### Requirement: Course sidebar exposes only add and remove actions
The system SHALL show Add and Remove as the only course list actions in the main sidebar.

#### Scenario: Main course actions are displayed
- **WHEN** the main scheduler window is shown
- **THEN** the course action area contains an Add control
- **AND** the course action area contains a Remove control
- **AND** the course action area does not contain an Edit control

### Requirement: Added courses remain catalog managed
The system SHALL keep added course details sourced from the course catalog and SHALL NOT provide a main-sidebar edit workflow for changing an added course.

#### Scenario: Course is added from catalog
- **WHEN** a user adds a course from the catalog
- **THEN** the course appears in the course list
- **AND** no Edit control becomes available for that course in the main sidebar
