## Why

The scheduler currently assigns courses only to time slots, so it can place more simultaneous lectures than the university has rooms. The university has six rooms (`305`, `301`, `310`, `311`, `410`, `405`), and the algorithm must account for room availability when producing a valid timetable.

## What Changes

- Add a fixed university room list: `305`, `301`, `310`, `311`, `410`, and `405`.
- Extend scheduling assignments so each scheduled course meeting has both a start time slot and a room.
- Update SAT encoding so no room can host more than one course at the same occupied time slot.
- Preserve existing instructor, student group, teaching assistant, meeting count, and lecture duration constraints.
- Display and export assigned rooms in solved timetable outputs.
- Enable room preference scoring from the professor-preferences change once room assignments exist.

## Capabilities

### New Capabilities
- `room-capacity-scheduling`: Defines the available university rooms and requires the scheduler to assign rooms without room-time conflicts.

### Modified Capabilities

## Impact

- Affects scheduling data model, SAT variable mapping, encoder constraints, schedule decoder, simulation preview, CSV export, UI display, README, and tests.
- The SAT variable model likely changes from `course x slot` to `course x slot x room`.
- Existing instance JSON can remain compatible by defaulting to the fixed room list when no room list is provided.
