## Context

The current scheduler models courses, instructors, student groups, teaching assistants, lecture duration, meetings per week, and time slots. It uses SAT to find any timetable that satisfies hard constraints. There is no room model yet, and the solver does not currently optimize among multiple valid schedules.

## Goals / Non-Goals

**Goals:**
- Store optional professor preferences with course/catalog/instance data.
- Support day preferences immediately using existing `TimeSlot.day()` values.
- Define room preferences in the data model so the format is ready for room-aware scheduling.
- Prefer higher-scoring schedules while preserving all existing hard constraints.

**Non-Goals:**
- Making professor preferences mandatory.
- Making disliked days or rooms hard conflicts unless a separate hard-availability feature is added.
- Fully implementing room assignment without a room model.

## Decisions

- Represent preferences as weighted maps, for example `preferredDays: {"Mon": 5, "Fri": 1}` and `preferredRooms: {"Auditorium": 4}`. This captures ranked preferences without adding many boolean fields.
- Attach preferences to courses rather than a separate professor entity for the first implementation. The existing catalog is course-centric and identifies professors by instructor name, so this avoids adding identity management before it is needed.
- Score each candidate scheduled meeting by adding the matching day weight and, when rooms exist, the matching room weight. Missing preferences score `0`.
- Use a SAT-preserving optimization layer rather than encoding preferences as hard clauses. A simple implementation can ask the SAT solver for schedules and keep the best scored result, adding a blocking clause after each candidate until a practical limit is reached.
- Defer room scoring until schedules include room assignments. The JSON model can load and show room preferences earlier, but those weights must not affect the result until the selected room is known.

## Risks / Trade-offs

- Preference optimization can require solving more than once. Mitigation: add a configurable candidate limit and display the final preference score so behavior is transparent.
- Course-level preferences may duplicate data for professors teaching multiple courses. Mitigation: keep the first implementation simple and later extract shared professor profiles if duplication becomes a problem.
- Room preference data may be present before room scheduling exists. Mitigation: load and display it, but clearly treat room weights as inactive until room assignment is implemented.
- Soft preferences can be misunderstood as guarantees. Mitigation: label them as preferences and document that hard conflicts always take priority.
