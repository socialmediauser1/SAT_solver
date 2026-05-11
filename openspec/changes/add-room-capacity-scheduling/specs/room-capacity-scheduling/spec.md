## ADDED Requirements

### Requirement: University room list
The system SHALL define the available university rooms as exactly `305`, `301`, `310`, `311`, `410`, and `405`.

#### Scenario: Default rooms are available
- **WHEN** a scheduling instance is created or loaded without an explicit room list
- **THEN** the scheduler uses rooms `305`, `301`, `310`, `311`, `410`, and `405`

#### Scenario: Room order is stable
- **WHEN** rooms are displayed or exported
- **THEN** rooms appear in the configured order: `305`, `301`, `310`, `311`, `410`, `405`

### Requirement: Scheduled meetings have rooms
The system SHALL assign every scheduled course meeting to exactly one available room.

#### Scenario: Course meeting is decoded
- **WHEN** a satisfiable assignment is decoded
- **THEN** each scheduled meeting includes the course, start time slot, and assigned room

#### Scenario: CSV export includes room
- **WHEN** the user exports a solved timetable
- **THEN** each exported meeting row includes the assigned room

### Requirement: Room-time conflicts are forbidden
The scheduling algorithm SHALL prevent two courses from occupying the same room during overlapping occupied time slots.

#### Scenario: Same room same slot conflict
- **WHEN** two courses would occupy room `305` during the same time slot
- **THEN** the SAT encoding forbids that pair of assignments

#### Scenario: Same room overlapping two-slot lecture conflict
- **WHEN** a two-slot lecture in room `301` overlaps any occupied slot of another course in room `301`
- **THEN** the SAT encoding forbids that pair of assignments

#### Scenario: Different rooms same time allowed
- **WHEN** two otherwise non-conflicting courses occur at the same time in different rooms
- **THEN** the room constraint does not forbid those assignments

### Requirement: Existing hard constraints still apply
The system SHALL preserve instructor, student group, teaching assistant, meeting count, day separation, and lecture duration constraints when rooms are added.

#### Scenario: Instructor conflict across rooms
- **WHEN** two courses share an instructor and are assigned to the same time in different rooms
- **THEN** the SAT encoding still forbids those assignments

#### Scenario: Two-slot lecture keeps one room
- **WHEN** a two-slot lecture is scheduled
- **THEN** both occupied time slots use the same assigned room

### Requirement: Room-aware algorithm remains satisfiable when room capacity is enough
The scheduler SHALL use room assignments to allow simultaneous non-conflicting courses up to the number of available rooms.

#### Scenario: Six simultaneous non-conflicting courses
- **WHEN** six courses have no instructor, student group, or teaching assistant conflicts
- **AND** one valid time block is available
- **THEN** the scheduler can place all six courses at that time by assigning one room per course

#### Scenario: Seven simultaneous non-conflicting courses exceed room count
- **WHEN** seven courses have no instructor, student group, or teaching assistant conflicts
- **AND** only one valid time block is available
- **THEN** the scheduler reports UNSAT because only six rooms exist
