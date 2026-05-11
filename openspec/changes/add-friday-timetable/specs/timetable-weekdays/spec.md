## ADDED Requirements

### Requirement: Standard timetable includes Friday
The system SHALL support Friday as a standard timetable day alongside Monday, Tuesday, Wednesday, and Thursday.

#### Scenario: Generate standard week slots
- **WHEN** the application generates the full standard slot list
- **THEN** the list contains slots for Mon, Tue, Wed, Thu, and Fri
- **AND** each day contains every configured period label exactly once

#### Scenario: Display timetable columns
- **WHEN** the timetable is rendered for structured day/period slots
- **THEN** the timetable includes a Friday column in the same order after Thursday

### Requirement: Friday participates in scheduling constraints
The system SHALL treat Friday slots as normal structured slots for adjacency, conflicts, solving, preview, and export.

#### Scenario: Schedule course on Friday
- **WHEN** a satisfiable schedule assigns a course to a Friday slot
- **THEN** the timetable displays that course in the corresponding Friday period

#### Scenario: Enforce Friday adjacency
- **WHEN** a two-slot lecture starts in a Friday period that has a following Friday period
- **THEN** the lecture occupies both consecutive Friday periods
