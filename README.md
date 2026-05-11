# SDT202 SAT Course Scheduler — Team 6

**Authors:** Mykhailo Kustov, Antonii Maltsev  
**Course:** SDT 202 — Design and Analysis of Data Structures and Algorithms  
**Instructor:** Dr. Kolesnikov, PhD  
**Institution:** American University Kyiv  
**Semester:** Spring 2026  

**[GitHub Repository](TODO)**

---

## Problem Summary

Boolean Satisfiability (SAT) is the problem of determining whether a propositional logic formula
in Conjunctive Normal Form (CNF) has a satisfying truth assignment. This project applies SAT to
university course scheduling: the set of courses, instructors, student groups, rooms, and time
slots is encoded as a CNF formula (meeting count, lecture duration, instructor conflict,
student-group conflict, teaching-assistant conflict, and room-time conflict constraints). A SAT
solver then finds a valid assignment or proves none exists.

---

## Screenshots

_TODO: Add screenshots of the running GUI here._

- Main window with loaded demo_small.json
- Solved timetable grid
- UNSAT message for demo_unsat.json
- CNF viewer dialog

---

## Build

```bash
./mvnw clean package
```

Requires Java 21 and Maven 3.8+. JavaFX is pulled in automatically via Maven.

## Run

```bash
./mvnw javafx:run
```

The packaged jar produced by `package` is a build artifact, not a self-contained executable jar.

## Course Catalog

The Add Course dialog is populated from `src/main/resources/edu/auk/sdt202/sat/catalog/course_catalog.json`.
Each course defines `lectureSlotCount`: `1` for a 1.5-hour lecture or `2` for a 3-hour lecture using
two consecutive 1.5-hour slots. When omitted, legacy course data defaults to `2`. Course entries also
define instructor, teaching assistants, student groups, and `meetingsPerWeek`.
Professor preferences are optional weighted maps:

```json
"preferredDays": {"Mon": 5, "Fri": 1},
"preferredRooms": {"305": 4, "410": 2}
```

Preferences are soft constraints. The solver still accepts any timetable that satisfies hard
constraints, then compares a bounded set of satisfiable candidates and keeps the highest-scoring
schedule it finds.

## Rooms

The scheduler uses the fixed AUK room list `305`, `301`, `310`, `311`, `410`, and `405`. Each
scheduled meeting receives one room assignment, and the SAT encoding forbids two overlapping
meetings from occupying the same room. Legacy JSON instances that omit `rooms` automatically use
this fixed list.

## Manual Adjustments

After a satisfiable solve, timetable cards can be dragged to another time slot. Manual moves keep
the assigned room and are accepted only when lecture duration, day separation, instructor, student
group, teaching assistant, and room-capacity rules still hold. Accepted moves update the timetable,
CSV export, and displayed preference score.

## Test

```bash
./mvnw test
```

---

## Solver Implementations

| File | Algorithm |
|------|-----------|
| `src/main/java/edu/auk/sdt202/sat/solver/DpllSolver.java` | Classical DPLL with unit propagation, pure-literal elimination, and literal-frequency branching |
| `src/main/java/edu/auk/sdt202/sat/solver/CdclSolver.java` | CDCL with implication graph, 1-UIP conflict analysis, non-chronological backjumping, VSIDS heuristic, and Luby restarts |

---

## Example Instances

| File | Description |
|------|-------------|
| `examples/demo_small.json` | 4 courses, structured slots, legacy default 3-hour lectures — satisfiable |
| `examples/demo_tight.json` | 6 courses, structured slots, legacy default 3-hour lectures — satisfiable |
| `examples/demo_unsat.json` | 3 courses, same instructor, only one 3-hour block — unsatisfiable |
