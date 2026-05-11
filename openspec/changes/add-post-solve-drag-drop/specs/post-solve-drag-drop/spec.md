## ADDED Requirements

### Requirement: Drag-and-drop is available only after a valid solve
The system SHALL enable timetable drag-and-drop only after the algorithm returns a satisfiable schedule.

#### Scenario: Schedule solved successfully
- **WHEN** the solver returns SAT and the timetable is displayed
- **THEN** scheduled meeting cards can be dragged to valid timetable drop targets

#### Scenario: No solved schedule exists
- **WHEN** the timetable is empty, unsolved, stale, or UNSAT
- **THEN** scheduled meeting cards cannot be dragged

### Requirement: Manual moves are validated before commit
The system SHALL validate every proposed drag-and-drop move against all hard scheduling rules before changing the timetable.

#### Scenario: Move satisfies all rules
- **WHEN** the user drops a scheduled meeting onto a target assignment that satisfies all hard rules
- **THEN** the timetable updates to show the meeting at the target assignment
- **AND** the previous assignment is cleared

#### Scenario: Move violates a hard rule
- **WHEN** the user drops a scheduled meeting onto a target assignment that violates any hard scheduling rule
- **THEN** the move is rejected
- **AND** the timetable remains unchanged
- **AND** the user is shown the reason the move was rejected

### Requirement: Existing hard constraints are enforced for manual moves
The system SHALL reject manual moves that violate available-slot, lecture duration, meeting count, multi-meeting day separation, instructor, student group, teaching assistant, or room-capacity constraints.

#### Scenario: Instructor conflict
- **WHEN** a user tries to move a course to overlap another course taught by the same instructor
- **THEN** the move is rejected

#### Scenario: Student group conflict
- **WHEN** a user tries to move a course to overlap another course with an overlapping student group
- **THEN** the move is rejected

#### Scenario: Two-slot lecture lacks adjacent slot
- **WHEN** a user tries to move a two-slot lecture to a start slot without a same-day following slot
- **THEN** the move is rejected

#### Scenario: Room already occupied
- **WHEN** room-aware scheduling is enabled and a user tries to move a course into a room that is occupied during any of the course's occupied slots
- **THEN** the move is rejected

### Requirement: Drag-and-drop preserves linked occupied slots
The system SHALL move an entire scheduled meeting as one unit, including all occupied slots required by its lecture duration.

#### Scenario: Move two-slot lecture
- **WHEN** a user moves a two-slot lecture to a valid new start slot
- **THEN** both occupied slots move together
- **AND** the course is not left behind in the old second slot

#### Scenario: Move one-slot lecture
- **WHEN** a user moves a one-slot lecture to a valid new start slot
- **THEN** only the target start slot is occupied by that meeting

### Requirement: Accepted moves update outputs
The system SHALL update all schedule-derived outputs after an accepted drag-and-drop move.

#### Scenario: Export after manual move
- **WHEN** a user exports CSV after an accepted drag-and-drop move
- **THEN** the CSV reflects the manually adjusted schedule

#### Scenario: Preference score after manual move
- **WHEN** professor preference scoring exists and a manual move is accepted
- **THEN** the displayed preference score is recalculated for the adjusted schedule
