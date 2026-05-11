## Context

The timetable is currently a read-only rendering of a SAT solver result. Users can change inputs and solve again, but they cannot manually adjust the solved schedule. Manual editing must not bypass constraints that the algorithm enforces: lecture duration, available slots, meeting counts, different-day requirements for multi-meeting courses, instructor conflicts, student group conflicts, teaching assistant conflicts, and room constraints once room-aware scheduling is implemented.

## Goals / Non-Goals

**Goals:**
- Enable drag-and-drop movement of scheduled meetings after a SAT result is available.
- Validate proposed drops before mutating the solved schedule.
- Keep rejected moves from changing the current timetable.
- Recompute dependent outputs after accepted moves.

**Non-Goals:**
- Dragging unsolved courses into the timetable.
- Editing course catalog data through drag-and-drop.
- Allowing manual overrides of hard constraints.
- Re-solving automatically for every rejected move.

## Decisions

- Model a drag operation as moving one decoded scheduled meeting from its current assignment to a proposed target assignment. For two-slot lectures, the target start slot implies the following occupied slot.
- Add a reusable schedule validation service that can validate a complete decoded schedule and a proposed single move. This should share logic with the scheduling model rather than duplicating ad hoc UI checks in `TimetableView`.
- Disable drag-and-drop until the latest solve result is satisfiable. If inputs change or the result becomes stale, drag-and-drop must be disabled until solving again.
- For room-aware schedules, a drop target must include both time and room. Before rooms are implemented, the design can validate time-only moves and leave room validation behind the room-aware schedule abstraction.
- On accepted moves, update the decoded result state used by display and export. On rejected moves, snap the card back and show the reason.
- Treat professor preferences as soft during manual edits. A move can reduce preference score, but the updated score must be recalculated and shown.

## Risks / Trade-offs

- Duplicating solver constraints in UI code can diverge from the algorithm. Mitigation: implement validation in the scheduling layer and call it from UI.
- Dragging a course card that appears in two occupied slots can be ambiguous. Mitigation: drag the meeting/start assignment, and render secondary occupied slots as linked/non-draggable indicators.
- Room-aware drop targets may require a richer timetable layout. Mitigation: design the move API around assignment objects so UI layout can evolve without changing validation rules.
- Manual edits make the SAT model stale. Mitigation: treat the decoded schedule as the source of truth after an accepted manual move and clear/rebuild SAT-specific state as needed for export/display.
