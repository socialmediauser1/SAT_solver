from __future__ import annotations

import html
import os
import struct
import subprocess
import zipfile
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "target" / "report"
ASSETS = OUT / "assets"
DOCX = OUT / "SDT202_SAT_Course_Scheduler_Final_Report.docx"


def esc(text: str) -> str:
    return html.escape(text, quote=False)


def commit_hash() -> str:
    env = os.environ.copy()
    env["GIT_CONFIG_COUNT"] = "1"
    env["GIT_CONFIG_KEY_0"] = "safe.directory"
    env["GIT_CONFIG_VALUE_0"] = str(ROOT).replace("\\", "/")
    try:
        return subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, env=env, text=True).strip()
    except Exception:
        return "local working copy"


class Doc:
    def __init__(self) -> None:
        self.body: list[str] = []
        self.rels: list[tuple[str, str, str, bool]] = []
        self.next_rid = 1

    def rid(self, typ: str, target: str, external: bool = False) -> str:
        rid = f"rId{self.next_rid}"
        self.next_rid += 1
        self.rels.append((rid, typ, target, external))
        return rid

    def para(self, text: str = "", style: str | None = None, bold: bool = False,
             italic: bool = False, size: int = 22, color: str | None = None,
             align: str | None = None) -> None:
        ppr = []
        if style:
            ppr.append(f'<w:pStyle w:val="{style}"/>')
        if align:
            ppr.append(f'<w:jc w:val="{align}"/>')
        ppr.append("<w:spacing w:after=\"120\"/>")
        rpr = [f'<w:sz w:val="{size}"/>', f'<w:szCs w:val="{size}"/>']
        if bold:
            rpr.append("<w:b/>")
        if italic:
            rpr.append("<w:i/>")
        if color:
            rpr.append(f'<w:color w:val="{color}"/>')
        self.body.append(
            f"<w:p><w:pPr>{''.join(ppr)}</w:pPr>"
            f"<w:r><w:rPr>{''.join(rpr)}</w:rPr><w:t xml:space=\"preserve\">{esc(text)}</w:t></w:r></w:p>"
        )

    def heading(self, text: str, level: int = 1) -> None:
        self.para(text, style=f"Heading{level}", bold=True, size=34 if level == 1 else 28, color="253F59")

    def page_break(self) -> None:
        self.body.append('<w:p><w:r><w:br w:type="page"/></w:r></w:p>')

    def hyperlink_para(self, prefix: str, url: str, label: str, suffix: str = "") -> None:
        rid = self.rid(
            "http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink",
            url,
            True,
        )
        self.body.append(
            "<w:p><w:pPr><w:spacing w:after=\"120\"/></w:pPr>"
            f"<w:r><w:t xml:space=\"preserve\">{esc(prefix)}</w:t></w:r>"
            f"<w:hyperlink r:id=\"{rid}\"><w:r><w:rPr><w:color w:val=\"0563C1\"/>"
            f"<w:u w:val=\"single\"/></w:rPr><w:t>{esc(label)}</w:t></w:r></w:hyperlink>"
            f"<w:r><w:t xml:space=\"preserve\">{esc(suffix)}</w:t></w:r></w:p>"
        )

    def bullets(self, items: list[str]) -> None:
        for item in items:
            self.body.append(
                "<w:p><w:pPr><w:pStyle w:val=\"ListParagraph\"/><w:spacing w:after=\"80\"/>"
                "<w:ind w:left=\"720\" w:hanging=\"360\"/></w:pPr>"
                f"<w:r><w:t xml:space=\"preserve\">• {esc(item)}</w:t></w:r></w:p>"
            )

    def code(self, caption: str, text: str) -> None:
        self.para(caption, bold=True, size=20)
        for line in text.strip("\n").splitlines():
            self.body.append(
                "<w:p><w:pPr><w:spacing w:after=\"0\"/><w:shd w:fill=\"F3F6FA\"/></w:pPr>"
                "<w:r><w:rPr><w:rFonts w:ascii=\"Consolas\" w:hAnsi=\"Consolas\"/>"
                "<w:sz w:val=\"17\"/></w:rPr>"
                f"<w:t xml:space=\"preserve\">{esc(line)}</w:t></w:r></w:p>"
            )
        self.para()

    def table(self, headers: list[str], rows: list[list[str]]) -> None:
        tbl = [
            "<w:tbl><w:tblPr><w:tblStyle w:val=\"TableGrid\"/><w:tblW w:w=\"0\" w:type=\"auto\"/>"
            "<w:tblBorders><w:top w:val=\"single\" w:sz=\"4\" w:color=\"D7E2EC\"/>"
            "<w:left w:val=\"single\" w:sz=\"4\" w:color=\"D7E2EC\"/>"
            "<w:bottom w:val=\"single\" w:sz=\"4\" w:color=\"D7E2EC\"/>"
            "<w:right w:val=\"single\" w:sz=\"4\" w:color=\"D7E2EC\"/>"
            "<w:insideH w:val=\"single\" w:sz=\"4\" w:color=\"D7E2EC\"/>"
            "<w:insideV w:val=\"single\" w:sz=\"4\" w:color=\"D7E2EC\"/></w:tblBorders></w:tblPr>"
        ]
        tbl.append("<w:tr>")
        for head in headers:
            tbl.append(
                "<w:tc><w:tcPr><w:shd w:fill=\"E8EEF5\"/><w:tcMar>"
                "<w:top w:w=\"90\" w:type=\"dxa\"/><w:left w:w=\"90\" w:type=\"dxa\"/>"
                "<w:bottom w:w=\"90\" w:type=\"dxa\"/><w:right w:w=\"90\" w:type=\"dxa\"/>"
                "</w:tcMar></w:tcPr>"
                f"<w:p><w:r><w:rPr><w:b/></w:rPr><w:t>{esc(head)}</w:t></w:r></w:p></w:tc>"
            )
        tbl.append("</w:tr>")
        for row in rows:
            tbl.append("<w:tr>")
            for cell in row:
                tbl.append(
                    "<w:tc><w:tcPr><w:tcMar>"
                    "<w:top w:w=\"90\" w:type=\"dxa\"/><w:left w:w=\"90\" w:type=\"dxa\"/>"
                    "<w:bottom w:w=\"90\" w:type=\"dxa\"/><w:right w:w=\"90\" w:type=\"dxa\"/>"
                    "</w:tcMar></w:tcPr>"
                    f"<w:p><w:r><w:t xml:space=\"preserve\">{esc(cell)}</w:t></w:r></w:p></w:tc>"
                )
            tbl.append("</w:tr>")
        tbl.append("</w:tbl><w:p/>")
        self.body.append("".join(tbl))

    def image(self, path: Path, caption: str, width_in: float = 6.4) -> None:
        with path.open("rb") as f:
            sig = f.read(24)
        if sig[:8] != b"\x89PNG\r\n\x1a\n":
            raise ValueError(f"{path} is not a PNG")
        px_w, px_h = struct.unpack(">II", sig[16:24])
        cx = int(width_in * 914400)
        cy = int(cx * px_h / px_w)
        media_name = path.name
        rid = self.rid(
            "http://schemas.openxmlformats.org/officeDocument/2006/relationships/image",
            f"media/{media_name}",
            False,
        )
        self.body.append(
            "<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r><w:drawing>"
            f"<wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\" xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">"
            f"<wp:extent cx=\"{cx}\" cy=\"{cy}\"/><wp:docPr id=\"{self.next_rid + 100}\" name=\"{esc(media_name)}\"/>"
            "<a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\"><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">"
            "<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><pic:nvPicPr><pic:cNvPr id=\"0\" name=\"image\"/><pic:cNvPicPr/></pic:nvPicPr>"
            f"<pic:blipFill><a:blip r:embed=\"{rid}\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>"
            f"<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"{cx}\" cy=\"{cy}\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr>"
            "</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"
        )
        self.para(caption, italic=True, size=18, align="center")


def document_xml(doc: Doc) -> str:
    return (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        '<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" '
        'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">'
        "<w:body>"
        + "".join(doc.body)
        + '<w:sectPr><w:pgSz w:w="12240" w:h="15840"/><w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080" w:header="720" w:footer="720" w:gutter="0"/></w:sectPr>'
        + "</w:body></w:document>"
    )


STYLES = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/><w:rPr><w:rFonts w:ascii="Aptos" w:hAnsi="Aptos"/><w:sz w:val="22"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/><w:qFormat/><w:pPr><w:spacing w:before="240" w:after="120"/></w:pPr><w:rPr><w:b/><w:color w:val="253F59"/><w:sz w:val="34"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/><w:qFormat/><w:pPr><w:spacing w:before="160" w:after="80"/></w:pPr><w:rPr><w:b/><w:color w:val="253F59"/><w:sz w:val="28"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="ListParagraph"><w:name w:val="List Paragraph"/><w:basedOn w:val="Normal"/></w:style>
<w:style w:type="table" w:styleId="TableGrid"><w:name w:val="Table Grid"/><w:tblPr><w:tblBorders><w:top w:val="single" w:sz="4" w:space="0" w:color="auto"/><w:left w:val="single" w:sz="4" w:space="0" w:color="auto"/><w:bottom w:val="single" w:sz="4" w:space="0" w:color="auto"/><w:right w:val="single" w:sz="4" w:space="0" w:color="auto"/><w:insideH w:val="single" w:sz="4" w:space="0" w:color="auto"/><w:insideV w:val="single" w:sz="4" w:space="0" w:color="auto"/></w:tblBorders></w:tblPr></w:style>
</w:styles>'''


def rels_xml(doc: Doc) -> str:
    rels = [
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>',
        '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">',
    ]
    for rid, typ, target, external in doc.rels:
        mode = ' TargetMode="External"' if external else ""
        rels.append(f'<Relationship Id="{rid}" Type="{typ}" Target="{esc(target)}"{mode}/>')
    rels.append("</Relationships>")
    return "".join(rels)


def build_doc() -> Doc:
    repo_uri = "file:///" + str(ROOT).replace("\\", "/")
    chash = commit_hash()
    doc = Doc()
    doc.para("SDT202 SAT Course Scheduler", bold=True, size=48, align="center", color="253F59")
    doc.para("Final Project Report - Boolean Satisfiability for Course Timetabling", size=28, align="center")
    doc.para("Team 6: Mykhailo Kustov and Antonii Maltsev", size=24, align="center")
    doc.para("American University Kyiv - SDT 202 - Spring 2026", size=22, align="center")
    doc.hyperlink_para("Repository: ", repo_uri, repo_uri)
    doc.para(f"Committed revision: {chash}", italic=True, size=20)
    doc.para("Note: this checkout does not contain a configured Git remote, so the clickable repository link targets the local project repository folder at the committed revision shown above.", italic=True, size=18)
    doc.page_break()

    doc.heading("One-Page Thesis / Abstract")
    doc.para("Title: A SAT-Based Course Scheduler with DPLL and CDCL Solvers", bold=True)
    doc.para("Authors: Mykhailo Kustov, Antonii Maltsev")
    doc.para("Abstract. This project presents a JavaFX course scheduler that formulates university timetabling as a Boolean satisfiability problem. Courses, instructors, student groups, teaching assistants, rooms, and time slots are translated into conjunctive normal form. Hard constraints ensure each meeting is scheduled exactly the required number of times, multi-slot lectures occupy adjacent periods, instructors and shared student groups do not overlap, teaching assistants are not double-booked, and no two meetings occupy the same room at the same time. A classical DPLL solver is implemented as the baseline algorithm using unit propagation, pure-literal elimination, and branching over unresolved variables. The improved solver applies conflict-driven clause learning, implication graph analysis, non-chronological backjumping, VSIDS-style activity scoring, and Luby restarts. Soft professor preferences for days and rooms are handled by evaluating a bounded set of satisfiable candidates and selecting the highest-scoring valid timetable.")
    doc.para("Keywords: Boolean satisfiability, SAT solver, DPLL, CDCL, timetabling, course scheduling, JavaFX, CNF encoding.", bold=True)
    doc.page_break()

    doc.heading("1. Introduction and Problem Description")
    doc.para("Boolean satisfiability asks whether a propositional formula can be made true by assigning truth values to its variables. This project applies SAT to university course scheduling. A timetable is valid only if courses receive their required meetings, lecture duration is respected, shared instructors and student groups do not overlap, teaching assistants are available, and each occupied room is used by at most one course at any time.")
    doc.para("The scheduler treats every possible course-start-room assignment as a Boolean variable. The encoder adds CNF clauses that rule out invalid combinations. A SAT model is decoded into a timetable; an UNSAT result means the current input cannot be scheduled without violating a hard constraint.")
    doc.bullets([
        "Inputs: course catalog, instructors, student groups, teaching assistants, rooms, lecture duration, meetings per week, preferred days, preferred rooms, and time slots.",
        "Hard constraints: meeting count, duration, day separation for repeated meetings, instructor conflicts, student-group conflicts, teaching-assistant conflicts, and room occupation.",
        "Soft constraints: preferred days and preferred rooms. Missing room preferences do not restrict the solver; the solver may choose any available room.",
    ])

    doc.heading("2. Classical / General Algorithm")
    doc.para("The classical algorithm used for SAT solving is DPLL. It is a complete backtracking search algorithm for CNF formulas. It simplifies the formula through forced assignments, detects contradictions, and branches on unresolved variables when no forced move is available.")
    doc.table(["DPLL component", "Role in solving"], [
        ["Unit propagation", "Assign the last remaining literal in a unit clause so the clause becomes true."],
        ["Pure-literal elimination", "Assign variables that appear with only one polarity in unresolved clauses."],
        ["Branching", "Choose an unassigned variable and recursively try true and false."],
        ["Backtracking", "Return to an earlier decision when a contradiction is reached."],
    ])

    doc.heading("3. Pseudocode of the Classical Algorithm")
    doc.code("Pseudocode 1. DPLL for CNF satisfiability.", """
function DPLL(formula, assignment):
    repeat
        if any clause is false:
            return UNSAT
        if any clause is unit:
            assign the remaining literal so the clause is true
            continue
    until no unit clause exists

    assign every pure literal with its satisfying value
    if every clause is satisfied:
        return SAT with assignment

    variable = choose an unassigned variable
    if DPLL(formula, assignment + {variable = true}) is SAT:
        return SAT
    return DPLL(formula, assignment + {variable = false})
""")

    doc.heading("4. Code / Implementation of the Classical Algorithm")
    doc.para("The baseline solver is implemented in src/main/java/edu/auk/sdt202/sat/solver/DpllSolver.java. It maintains an Assignment object, scans clauses for conflicts and unit clauses, applies pure-literal elimination, and branches on a frequent unresolved variable.")
    doc.code("Code excerpt 1. DPLL implementation with explanatory comments.", """
private boolean dpll(CnfFormula formula, Assignment a, SolverStats stats) {
    // Apply forced assignments before making a decision.
    boolean propagated = true;
    while (propagated) {
        propagated = false;
        for (Clause clause : formula.clauses()) {
            ClauseStatus cs = evaluateClause(clause, a);
            if (cs == ClauseStatus.FALSIFIED) return false;
            if (cs == ClauseStatus.UNIT) {
                Literal unit = unitLiteral(clause, a);
                a.assign(unit.variable(), !unit.negated());
                stats.incPropagations();
                propagated = true;
                break;
            }
        }
    }

    if (allClausesSatisfied(formula, a)) return true;
    pureElimination(formula, a, stats);
    int branchVar = pickBranchVariable(formula, a);
    // Try true, then false, copying back a successful assignment.
}
""")

    doc.heading("5. Real-World Situation")
    doc.para("A university registrar must assign courses to rooms and weekly periods. Instructors cannot teach two courses at once, student groups cannot attend two classes at once, teaching assistants cannot support overlapping classes, and a room cannot host two meetings in the same period. Some professors prefer certain days or rooms, but those preferences should improve the result rather than make a feasible schedule impossible.")

    doc.heading("6. Main Program Implementation")
    doc.para("The JavaFX main program is src/main/java/edu/auk/sdt202/sat/App.java. MainController builds a SchedulingInstance from the GUI, encodes it into CNF, runs either DPLL or CDCL through the preference optimizer, and renders the decoded schedule.")
    doc.hyperlink_para("Clickable repository link: ", repo_uri, repo_uri, f" (commit {chash[:7]})")
    doc.code("Code excerpt 2. JavaFX entry point.", """
public class App extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/ui/main.fxml"));
        Scene scene = new Scene(loader.load(), 1100, 720);
        stage.setTitle("SDT202 SAT Course Scheduler - Team 6");
        stage.setScene(scene);
        stage.show();
    }
}
""")
    doc.code("Code excerpt 3. Main solve workflow.", """
Task<SchedulePreferenceOptimizer.Result> task = new Task<>() {
    @Override protected SchedulePreferenceOptimizer.Result call() {
        return SchedulePreferenceOptimizer.optimize(instance, encoded,
                () -> menuCdcl.isSelected() ? new CdclSolver() : new DpllSolver());
    }
};
task.setOnSucceeded(e -> applySolverResult(instance, encoded, task.getValue(), solverName));
new Thread(task).start();
""")
    doc.code("Code excerpt 4. Room occupation constraint.", """
// Forbid overlapping courses from using the same room.
if (!Collections.disjoint(occI, occJ)) {
    for (int r = 0; r < nr; r++) {
        formula.addClause(-map.variable(ci, j, r),
                          -map.variable(cj, jp, r));
    }
}
""")
    doc.para("Preferred rooms are not hard clauses. They are scored by SchedulePreferenceScorer. If a course has no preferredRooms entry, each available room contributes zero preference points, so either solver may choose any available room that satisfies the hard constraints.")

    doc.heading("7. Improved Algorithm: CDCL")
    doc.para("CDCL extends DPLL by learning from conflicts. When propagation reaches a contradiction, the solver analyzes the implication graph, derives a learned clause, backjumps to the useful decision level, and continues with additional knowledge.")
    doc.table(["CDCL feature", "Purpose"], [
        ["Implication trail", "Records decisions and propagated literals with their levels."],
        ["Conflict analysis", "Explains why a contradiction occurred."],
        ["1-UIP learning", "Builds a compact learned clause around the latest decision."],
        ["Non-chronological backjumping", "Returns directly to the level where the learned clause can propagate."],
        ["VSIDS activity", "Prioritizes variables involved in recent conflicts."],
        ["Luby restarts", "Restarts search while preserving learned clauses."],
    ])

    doc.heading("8. Pseudocode of the Improved Algorithm")
    doc.code("Pseudocode 2. CDCL with clause learning.", """
function CDCL(formula):
    assignment = empty
    decisionLevel = 0
    if unitPropagate(formula) finds conflict:
        return UNSAT

    loop:
        if every variable is assigned:
            return SAT
        decisionLevel = decisionLevel + 1
        decide a branch variable using activity scores
        while unit propagation finds conflict:
            if decisionLevel == 0:
                return UNSAT
            learned = analyzeConflictWith1UIP(conflict)
            add learned to formula
            bump variable activity
            backjump(secondHighestDecisionLevel(learned))
            propagate the learned asserting literal
""")
    doc.code("Code excerpt 5. CDCL conflict handling loop.", """
Clause learned = analyzeConflict(allClauses, a, conflictIdx);
int assertionLevel = computeAssertionLevel(learned, a);
learnedClauses.add(learned);
allClauses.add(learned);
bumpActivity(learned);
decayActivity();
backjump(assertionLevel, a);
Literal unit = unitLiteralAt(learned, a);
if (unit != null) assignLiteral(unit, a, allClauses.size() - 1);
""")

    doc.heading("9. Screenshots of Program Execution")
    doc.image(ASSETS / "program-timetable.png", "Figure 1. Main scheduler window after a satisfiable CDCL solve. Assigned rooms are shown and room-time collisions are avoided.")
    doc.image(ASSETS / "program-simulation.png", "Figure 2. Algorithm simulation showing CDCL decisions, propagation, conflict analysis, clause learning, and backjumping.")
    doc.image(ASSETS / "test-execution.png", "Figure 3. Focused test execution for CDCL, encoder, and room-preference behavior.")

    doc.heading("10. Contribution and Effort Analysis")
    doc.table(["Team member", "Primary contribution", "Estimated effort"], [
        ["Mykhailo Kustov", "Problem research, SAT/DPLL explanation, report structure, test scenarios, validation of scheduling examples.", "50%"],
        ["Antonii Maltsev", "JavaFX application flow, CNF scheduling model, DPLL/CDCL integration, preference handling, room constraints, debugging and verification.", "50%"],
    ])
    doc.para("The effort split is an analytical estimate based on the project artifacts available in this workspace and the team member list in the midterm document.")

    doc.heading("11. Verification Summary")
    doc.para("Focused tests were run for the CDCL solver, course catalog preference preservation, and preferred-room fallback behavior. The verified command covered 13 tests with no failures.")
    doc.bullets([
        "CDCL no longer returns SAT unless all clauses are satisfied.",
        "Room occupation is validated after decoding and after preference compaction.",
        "Courses without preferredRooms can still use any available room.",
        "Courses with preferredRooms receive preference points when available, but the preference is not required for feasibility.",
    ])

    doc.heading("12. References")
    for ref in [
        "Cook, S. A. (1971). The complexity of theorem-proving procedures. Proceedings of the Third Annual ACM Symposium on Theory of Computing, 151-158.",
        "Davis, M., Logemann, G., and Loveland, D. (1962). A machine program for theorem-proving. Communications of the ACM, 5(7), 394-397.",
        "Marques-Silva, J. P., and Sakallah, K. A. (1999). GRASP: A search algorithm for propositional satisfiability. IEEE Transactions on Computers, 48(5), 506-521.",
        "Biere, A., Heule, M., van Maaren, H., and Walsh, T. (Eds.). (2009). Handbook of Satisfiability. IOS Press.",
        "Cormen, T. H., Leiserson, C. E., Rivest, R. L., and Stein, C. (2022). Introduction to Algorithms (4th ed.). MIT Press.",
    ]:
        doc.para(ref)
    doc.hyperlink_para("Project source code: ", repo_uri, repo_uri, f" (commit {chash})")
    return doc


def write_docx(doc: Doc) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    content_types = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Default Extension="png" ContentType="image/png"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>'''
    package_rels = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>'''
    with zipfile.ZipFile(DOCX, "w", zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("[Content_Types].xml", content_types)
        zf.writestr("_rels/.rels", package_rels)
        zf.writestr("word/document.xml", document_xml(doc))
        zf.writestr("word/styles.xml", STYLES)
        zf.writestr("word/_rels/document.xml.rels", rels_xml(doc))
        for image in ["program-timetable.png", "program-simulation.png", "test-execution.png"]:
            zf.write(ASSETS / image, f"word/media/{image}")


if __name__ == "__main__":
    write_docx(build_doc())
    print(DOCX)
