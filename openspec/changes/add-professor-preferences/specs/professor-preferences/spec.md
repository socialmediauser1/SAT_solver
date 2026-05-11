## ADDED Requirements

### Requirement: Course stores professor preferences
The system SHALL support optional professor preference data on each course.

#### Scenario: Load day preferences from JSON
- **WHEN** a course JSON entry defines `preferredDays` as a map of day names to integer weights
- **THEN** the loaded course exposes those day preference weights

#### Scenario: Load room preferences from JSON
- **WHEN** a course JSON entry defines `preferredRooms` as a map of room names to integer weights
- **THEN** the loaded course exposes those room preference weights

#### Scenario: Load course without preferences
- **WHEN** a course JSON entry omits professor preferences
- **THEN** the loaded course has empty day and room preference maps

### Requirement: Preferences are soft constraints
The system SHALL treat professor preferences as soft preferences and MUST NOT make a valid schedule unsatisfiable solely because preferences cannot be satisfied.

#### Scenario: Preferred day unavailable
- **WHEN** a professor prefers Monday but all valid placements for the course are on Tuesday
- **THEN** the solver may schedule the course on Tuesday
- **AND** the schedule remains satisfiable if all hard constraints are satisfied

### Requirement: Scheduler scores preferred days
The system SHALL calculate a preference score for a solved timetable using the professor day preference weights of each scheduled course meeting.

#### Scenario: Meeting lands on preferred day
- **WHEN** a course with `preferredDays` containing `Fri: 5` is scheduled on Friday
- **THEN** the schedule preference score includes 5 points for that meeting

#### Scenario: Meeting lands on unlisted day
- **WHEN** a course is scheduled on a day that is not listed in its `preferredDays`
- **THEN** the schedule preference score includes 0 day-preference points for that meeting

### Requirement: Scheduler favors higher preference scores
The system SHALL prefer a satisfiable timetable with a higher total professor preference score over a satisfiable timetable with a lower score when both satisfy all hard constraints.

#### Scenario: Two valid schedules have different scores
- **WHEN** two candidate schedules satisfy all hard scheduling constraints
- **AND** one candidate has a higher professor preference score
- **THEN** the scheduler selects the higher-scoring candidate

### Requirement: Room preferences wait for room-aware schedules
The system SHALL load and display preferred room weights, but MUST NOT apply room preference scoring until schedules include assigned rooms.

#### Scenario: Room preferences exist before room assignment
- **WHEN** a course defines `preferredRooms`
- **AND** the schedule result does not assign rooms
- **THEN** the room preferences are ignored for score calculation
- **AND** day preferences continue to affect the preference score
