## ADDED Requirements

### Requirement: Course defines lecture slot duration
The system SHALL support a course-level lecture duration parameter that determines whether each meeting occupies one or two 1.5-hour timetable slots.

#### Scenario: Load one-slot lecture from JSON
- **WHEN** a course JSON entry defines `lectureSlotCount` as 1
- **THEN** the loaded course occupies one slot per scheduled meeting

#### Scenario: Load two-slot lecture from JSON
- **WHEN** a course JSON entry defines `lectureSlotCount` as 2
- **THEN** the loaded course occupies two consecutive slots per scheduled meeting

#### Scenario: Load legacy course without duration
- **WHEN** a course JSON entry omits `lectureSlotCount`
- **THEN** the loaded course defaults to two slots per scheduled meeting

### Requirement: Solver uses per-course duration
The system SHALL encode valid starts and conflict occupancy using each course's lecture slot duration.

#### Scenario: One-slot lecture can start in any available slot
- **WHEN** a course has `lectureSlotCount` equal to 1
- **THEN** the SAT encoding allows that course to start in any available slot
- **AND** conflicts are checked only for the occupied start slot

#### Scenario: Two-slot lecture requires adjacent slots
- **WHEN** a course has `lectureSlotCount` equal to 2
- **THEN** the SAT encoding allows that course to start only in a slot with a same-day following slot
- **AND** conflicts are checked across both occupied slots

### Requirement: Timetable output reflects per-course duration
The system SHALL display, preview, and export each scheduled meeting according to that course's lecture slot duration.

#### Scenario: Display one-slot lecture
- **WHEN** a solved timetable contains a one-slot lecture
- **THEN** the course appears only in the assigned start slot

#### Scenario: Display two-slot lecture
- **WHEN** a solved timetable contains a two-slot lecture
- **THEN** the course appears in the assigned start slot and the following occupied slot

#### Scenario: Export mixed lecture durations
- **WHEN** the user exports a solved timetable containing both one-slot and two-slot lectures
- **THEN** each exported row reports the correct start slot and end slot for that course's duration
