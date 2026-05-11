## Context

The scheduler currently models a decision as "course starts at time slot". That is enough for instructor, student group, teaching assistant, lecture duration, and meeting-count constraints, but it does not model physical rooms. The university has exactly six rooms available for scheduling: `305`, `301`, `310`, `311`, `410`, and `405`.

## Goals / Non-Goals

**Goals:**
- Add a room resource model with the fixed university room list.
- Assign every scheduled course meeting to exactly one room.
- Encode room occupancy in SAT so two courses cannot occupy the same room at overlapping times.
- Preserve existing hard constraints and lecture duration behavior.
- Expose assigned rooms in decoded schedules, timetable display, simulation preview, and CSV export.

**Non-Goals:**
- Modeling room capacities, equipment, buildings, or unavailable-room time windows.
- Letting users edit the fixed room list in the UI.
- Treating professor room preferences as hard constraints.

## Decisions

- Represent rooms as a small value object or enum-like model with IDs `305`, `301`, `310`, `311`, `410`, and `405`. The fixed list should live in one scheduling-layer source of truth.
- Expand SAT variables from `x(course, slot)` to `x(course, slot, room)`. A true variable means the course meeting starts at the slot in the room.
- Keep existing course start constraints by summing across valid `(slot, room)` options. For example, one weekly meeting means exactly one true start-room variable for that course.
- Reuse per-course lecture duration to calculate occupied slots. A two-slot lecture assigned to room `305` blocks room `305` for both occupied periods.
- Add room conflict clauses for every pair of course assignments whose occupied slot sets overlap and whose room is the same.
- Decode selected assignments into room-aware schedule entries. Existing timetable views can still group by time slot, but each course card/export row should include the assigned room.
- Default legacy instances to the fixed room list. If room lists become configurable later, that should be a separate change.

## Risks / Trade-offs

- Variable count grows by a factor of six. Mitigation: keep the room list fixed and small, and reuse existing pairwise constraints initially.
- Several APIs currently key schedules by `TimeSlot` only. Mitigation: introduce room-aware entry data while preserving slot-based grouping for display.
- Simulation matrix can become wider if it shows every slot-room pair. Mitigation: label columns clearly or keep the matrix focused on assignment variables with tooltips.
- This unlocks room preference scoring from `add-professor-preferences`, but preference optimization should remain soft and separate from room hard constraints.
