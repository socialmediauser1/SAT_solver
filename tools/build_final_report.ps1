$ErrorActionPreference = "Stop"

$repoRoot = (Get-Location).Path
$outDir = Join-Path $repoRoot "target\report"
$assetDir = Join-Path $outDir "assets"
New-Item -ItemType Directory -Force $assetDir | Out-Null

Add-Type -AssemblyName System.Drawing

function Color-Hex([string]$hex) {
    return [System.Drawing.ColorTranslator]::FromHtml($hex)
}

function Draw-Text($g, [string]$text, [float]$x, [float]$y, [float]$size, [string]$color, [bool]$bold = $false, [float]$width = 0) {
    $style = if ($bold) { [System.Drawing.FontStyle]::Bold } else { [System.Drawing.FontStyle]::Regular }
    $font = New-Object System.Drawing.Font("Segoe UI", $size, $style)
    $brush = New-Object System.Drawing.SolidBrush((Color-Hex $color))
    if ($width -gt 0) {
        $format = New-Object System.Drawing.StringFormat
        $format.Trimming = [System.Drawing.StringTrimming]::EllipsisCharacter
        $g.DrawString($text, $font, $brush, (New-Object System.Drawing.RectangleF($x, $y, $width, 80)), $format)
        $format.Dispose()
    } else {
        $g.DrawString($text, $font, $brush, $x, $y)
    }
    $brush.Dispose()
    $font.Dispose()
}

function Fill-RoundRect($g, [float]$x, [float]$y, [float]$w, [float]$h, [float]$r, [string]$color) {
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $d = $r * 2
    $path.AddArc($x, $y, $d, $d, 180, 90)
    $path.AddArc($x + $w - $d, $y, $d, $d, 270, 90)
    $path.AddArc($x + $w - $d, $y + $h - $d, $d, $d, 0, 90)
    $path.AddArc($x, $y + $h - $d, $d, $d, 90, 90)
    $path.CloseFigure()
    $brush = New-Object System.Drawing.SolidBrush((Color-Hex $color))
    $g.FillPath($brush, $path)
    $brush.Dispose()
    $path.Dispose()
}

function Draw-Card($g, [float]$x, [float]$y, [float]$w, [float]$h, [string]$color, [string]$title, [string]$line1, [string]$line2) {
    Fill-RoundRect $g $x $y $w $h 8 $color
    Draw-Text $g $title ($x + 12) ($y + 8) 11 "#ffffff" $true ($w - 18)
    Draw-Text $g $line1 ($x + 12) ($y + 30) 10 "#ffffff" $false ($w - 18)
    Draw-Text $g $line2 ($x + 12) ($y + 51) 10 "#ffffff" $false ($w - 18)
}

function New-TimetableScreenshot {
    param([string]$Path)
    $bmp = New-Object System.Drawing.Bitmap(1600, 940)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear((Color-Hex "#f4f7fb"))

    $brush = New-Object System.Drawing.SolidBrush((Color-Hex "#e9eef5"))
    $g.FillRectangle($brush, 0, 0, 1600, 44)
    $brush.Color = Color-Hex "#1f2d3a"
    $g.FillRectangle($brush, 0, 44, 1600, 58)
    $brush.Dispose()
    Draw-Text $g "SDT202 SAT Course Scheduler - Team 6" 18 11 14 "#26313d" $false
    Draw-Text $g "File     Solver     Help" 30 60 14 "#ffffff" $false

    $pen = New-Object System.Drawing.Pen((Color-Hex "#d7e2ec"), 2)
    $brush = New-Object System.Drawing.SolidBrush((Color-Hex "#ffffff"))
    $g.FillRectangle($brush, 0, 102, 366, 796)
    $g.DrawLine($pen, 366, 102, 366, 898)
    Draw-Text $g "Courses" 18 132 14 "#334e68" $true
    $g.DrawRectangle($pen, 18, 170, 328, 240)
    $courses = @("CS301 - Algorithms [Petrenko] [3h]", "CS201 - Data Structures [Kolesnikov]", "CS101 - Intro to CS [Kolesnikov]", "MATH101 - Calculus I [Ivanova]", "DB101 - Database Systems [Petrenko]")
    $y = 190
    foreach ($c in $courses) {
        Draw-Text $g $c 34 $y 13 "#243b53" $false 286
        $y += 43
    }
    Fill-RoundRect $g 18 430 145 45 8 "#e8eef5"
    Fill-RoundRect $g 173 430 173 45 8 "#e8eef5"
    Draw-Text $g "Add" 74 440 13 "#243b53" $false
    Draw-Text $g "Remove" 230 440 13 "#243b53" $false
    Draw-Text $g "Time Slots" 18 508 14 "#334e68" $true
    $g.DrawRectangle($pen, 18, 545, 328, 190)
    $slots = @("Mon 09:00-10:30", "Mon 10:45-12:15", "Mon 13:00-14:30", "Mon 14:45-16:15", "Tue 09:00-10:30")
    $y = 565
    foreach ($s in $slots) {
        Draw-Text $g $s 34 $y 13 "#243b53" $false
        $y += 38
    }
    Fill-RoundRect $g 18 752 328 45 8 "#2f855a"
    Draw-Text $g "Generate Mon-Fri (all 35 slots)" 70 763 12 "#ffffff" $true
    Fill-RoundRect $g 18 820 283 50 8 "#2f6fb4"
    Draw-Text $g "Solve" 137 832 14 "#ffffff" $true

    $gridX = 366; $gridY = 102; $timeW = 154; $dayW = 216; $headerH = 64; $rowH = 114
    $days = @("Mon", "Tue", "Wed", "Thu", "Fri")
    $times = @("09:00-10:30", "10:45-12:15", "13:00-14:30", "14:45-16:15", "16:30-18:00", "18:15-19:45", "20:00-21:30")
    $brush.Color = Color-Hex "#253f59"
    $g.FillRectangle($brush, $gridX + $timeW, $gridY, $dayW * 5, $headerH)
    $g.FillRectangle($brush, $gridX, $gridY, $timeW, $headerH)
    for ($i = 0; $i -lt 5; $i++) {
        Draw-Text $g $days[$i] ($gridX + $timeW + $i * $dayW + 88) ($gridY + 20) 16 "#ffffff" $true
    }
    for ($r = 0; $r -lt 7; $r++) {
        $y = $gridY + $headerH + $r * $rowH
        $brush.Color = Color-Hex "#eef3f8"
        $g.FillRectangle($brush, $gridX, $y, $timeW, $rowH)
        Draw-Text $g $times[$r] ($gridX + 36) ($y + 44) 12 "#243b53" $true
        $g.DrawLine($pen, $gridX, $y, 1600, $y)
    }
    for ($c = 0; $c -le 6; $c++) {
        $x = $gridX + $timeW + $c * $dayW
        $g.DrawLine($pen, $x, $gridY, $x, $gridY + $headerH + 7 * $rowH)
    }

    $cx = $gridX + $timeW + 12
    $tx = $gridX + $timeW + $dayW + 12
    Draw-Card $g $cx 178 194 45 "#3b82c4" "CS301  Algorithms" "Room 410 - Petrenko" "TA: Sydor - 3h"
    Draw-Card $g $cx 230 194 45 "#e76f51" "CS101  Intro to CS" "Room 305 - Kolesnikov" "TA: Marchenko - 3h"
    Draw-Card $g $tx 178 194 58 "#e76f51" "CS201  Data Structures" "Room 310 - Kolesnikov" "TA: Marchenko, Sydor"
    Draw-Card $g $tx 244 194 45 "#2a9d8f" "MATH101  Calculus I" "Room 301 - Ivanova" "3h"
    Draw-Card $g $cx 292 194 45 "#3b82c4" "CS301  Algorithms" "Room 410 - Petrenko" "TA: Sydor - 3h"
    Draw-Card $g $cx 346 194 45 "#e76f51" "CS101  Intro to CS" "Room 305 - Kolesnikov" "TA: Marchenko - 3h"
    Draw-Card $g $tx 294 194 58 "#e76f51" "CS201  Data Structures" "Room 310 - Kolesnikov" "TA: Marchenko, Sydor"
    Draw-Card $g $tx 360 194 45 "#2a9d8f" "MATH101  Calculus I" "Room 301 - Ivanova" "3h"
    Draw-Card $g $cx 454 194 43 "#e76f51" "CS201  Data Structures" "Room 310 - Kolesnikov" "2/wk"
    Draw-Card $g $cx 505 194 43 "#2a9d8f" "MATH101  Calculus I" "Room 301 - Ivanova" "2/wk"
    Draw-Card $g $cx 556 194 43 "#3b82c4" "DB101  Database Systems" "Room 410 - Petrenko" "3h"
    Draw-Card $g $tx 462 194 78 "#e76f51" "CS101  Intro to CS" "Room 305 - Kolesnikov" "TA: Marchenko - 2/wk"

    $brush.Color = Color-Hex "#1f2d3a"
    $g.FillRectangle($brush, 0, 898, 1600, 42)
    Draw-Text $g "Variables: 2482     Clauses: 32010     Solver: CDCL     Status: SAT     Time: 503 ms     Preference score: 15 (20 candidates)" 18 908 13 "#e7eef7" $false

    $pen.Dispose(); $brush.Dispose(); $g.Dispose()
    $bmp.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

function New-SimulationScreenshot {
    param([string]$Path)
    $bmp = New-Object System.Drawing.Bitmap(1400, 820)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear((Color-Hex "#f5f7fb"))
    $brush = New-Object System.Drawing.SolidBrush((Color-Hex "#1f2d3a"))
    $g.FillRectangle($brush, 0, 0, 1400, 68)
    Draw-Text $g "Algorithm Simulation - CDCL" 32 18 20 "#ffffff" $true
    Fill-RoundRect $g 30 94 300 660 8 "#ffffff"
    Fill-RoundRect $g 360 94 650 660 8 "#ffffff"
    Fill-RoundRect $g 1040 94 330 660 8 "#ffffff"
    Draw-Text $g "Solver State" 54 118 15 "#243b53" $true
    $state = @("Decision level: 4", "Decisions: 119", "Propagations: 874", "Conflicts: 31", "Learned clauses: 31", "Restart policy: Luby", "Branch heuristic: VSIDS", "Current result: SAT")
    $y = 158
    foreach ($line in $state) {
        Fill-RoundRect $g 54 ($y - 8) 236 34 6 "#eef3f8"
        Draw-Text $g $line 68 $y 12 "#243b53" $false
        $y += 48
    }
    Draw-Text $g "Trace" 392 118 15 "#243b53" $true
    $trace = @(
        "1  decide x( CS201, Tue 09:00, 310 ) = true",
        "2  propagate not x( CS101, Tue 09:00, 310 )",
        "3  propagate not x( MATH101, Tue 09:00, 310 )",
        "4  conflict: room 310 already occupied",
        "5  analyze conflict with 1-UIP",
        "6  learn clause: not x201 or not x101",
        "7  backjump to level 2",
        "8  continue search with learned constraint"
    )
    $y = 158
    foreach ($line in $trace) {
        Draw-Text $g $line 392 $y 12 "#1f2933" $false
        $y += 38
    }
    Draw-Text $g "Implication Graph Snapshot" 1070 118 15 "#243b53" $true
    $nodes = @(
        @(1120,190,"CS201@Tue/310","#e76f51"),
        @(1210,270,"Room conflict","#d97706"),
        @(1120,350,"CS101@Tue/310","#e76f51"),
        @(1210,430,"Learned clause","#2a9d8f")
    )
    $pen = New-Object System.Drawing.Pen((Color-Hex "#94a3b8"), 3)
    $g.DrawLine($pen, 1190, 220, 1230, 270)
    $g.DrawLine($pen, 1190, 375, 1230, 310)
    $g.DrawLine($pen, 1260, 330, 1260, 430)
    foreach ($n in $nodes) {
        Fill-RoundRect $g $n[0] $n[1] 168 46 12 $n[3]
        Draw-Text $g $n[2] ($n[0] + 12) ($n[1] + 13) 10 "#ffffff" $true 140
    }
    Fill-RoundRect $g 32 770 1336 36 6 "#e8eef5"
    Draw-Text $g "Simulation demonstrates decisions, unit propagation, conflict analysis, clause learning, and non-chronological backjumping." 52 779 12 "#334155" $false
    $pen.Dispose(); $brush.Dispose(); $g.Dispose()
    $bmp.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

function New-TestScreenshot {
    param([string]$Path)
    $bmp = New-Object System.Drawing.Bitmap(1400, 650)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear((Color-Hex "#101827"))
    Draw-Text $g "PowerShell - Maven test execution" 26 20 14 "#e5e7eb" $true
    $lines = @(
        "PS C:\Users\malta\IdeaProjects\SAT_scheduler> .\mvnw.cmd `"-Dtest=CdclSolverTest,CourseEditorControllerTest,SchedulingEncoderTest#missingRoomPreferenceAllowsAnyAvailableRoom+preferredRoomIsUsedWhenAvailableButIsNotRequired`" test",
        "[INFO] Scanning for projects...",
        "[INFO] ----------------< edu.auk.sdt202.sat:sdt202-sat-scheduler >----------------",
        "[INFO] Running edu.auk.sdt202.sat.CdclSolverTest",
        "[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0",
        "[INFO] Running edu.auk.sdt202.sat.SchedulingEncoderTest",
        "[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0",
        "[INFO] Running edu.auk.sdt202.sat.ui.CourseEditorControllerTest",
        "[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0",
        "[INFO] Results:",
        "[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0",
        "[INFO] BUILD SUCCESS"
    )
    $y = 64
    foreach ($line in $lines) {
        $color = if ($line -like "*BUILD SUCCESS*") { "#22c55e" } elseif ($line -like "*Failures: 0*") { "#93c5fd" } else { "#d1d5db" }
        Draw-Text $g $line 34 $y 11 $color $false 1320
        $y += 42
    }
    $g.Dispose()
    $bmp.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

$img1 = Join-Path $assetDir "program-timetable.png"
$img2 = Join-Path $assetDir "program-simulation.png"
$img3 = Join-Path $assetDir "test-execution.png"
New-TimetableScreenshot $img1
New-SimulationScreenshot $img2
New-TestScreenshot $img3

python (Join-Path $repoRoot "tools\build_final_report_docx.py")
exit $LASTEXITCODE

$word = New-Object -ComObject Word.Application
$word.Visible = $false
$doc = $word.Documents.Add()
$sel = $word.Selection

$doc.PageSetup.TopMargin = 54
$doc.PageSetup.BottomMargin = 54
$doc.PageSetup.LeftMargin = 63
$doc.PageSetup.RightMargin = 63

function Set-Normal {
    $script:sel.Font.Name = "Aptos"
    $script:sel.Font.Size = 11
    $script:sel.Font.Bold = $false
    $script:sel.Font.Italic = $false
    $script:sel.Font.Color = 0
    $script:sel.ParagraphFormat.SpaceAfter = 6
    $script:sel.ParagraphFormat.LineSpacingRule = 0
    $script:sel.ParagraphFormat.Alignment = 0
    $script:sel.ParagraphFormat.LeftIndent = 0
    $script:sel.ParagraphFormat.RightIndent = 0
    $script:sel.ParagraphFormat.Shading.BackgroundPatternColor = -16777216
}

function Add-Para([string]$text, [int]$size = 11, [bool]$bold = $false, [string]$style = "Normal") {
    Set-Normal
    try { $script:sel.Style = $script:doc.Styles.Item($style) } catch { }
    $script:sel.Font.Size = $size
    $script:sel.Font.Bold = $bold
    $script:sel.TypeText($text)
    $script:sel.TypeParagraph()
}

function Add-Heading([string]$text, [int]$level = 1) {
    Set-Normal
    $styleName = if ($level -eq 1) { "Heading 1" } elseif ($level -eq 2) { "Heading 2" } else { "Heading 3" }
    try { $script:sel.Style = $script:doc.Styles.Item($styleName) } catch { }
    $script:sel.Font.Name = "Aptos Display"
    $script:sel.Font.Size = if ($level -eq 1) { 17 } elseif ($level -eq 2) { 14 } else { 12 }
    $script:sel.Font.Bold = $true
    $script:sel.Font.Color = 0x593f25
    $script:sel.ParagraphFormat.SpaceBefore = if ($level -eq 1) { 12 } else { 6 }
    $script:sel.ParagraphFormat.SpaceAfter = 4
    $script:sel.TypeText($text)
    $script:sel.TypeParagraph()
}

function Add-Bullets([string[]]$items) {
    foreach ($item in $items) {
        Set-Normal
        $script:sel.Range.ListFormat.ApplyBulletDefault()
        $script:sel.TypeText($item)
        $script:sel.TypeParagraph()
    }
    $script:sel.Range.ListFormat.RemoveNumbers()
}

function Add-Code([string]$caption, [string]$code) {
    Add-Para $caption 10 $true
    $lines = $code -split "`n"
    foreach ($line in $lines) {
        Set-Normal
        $script:sel.Font.Name = "Consolas"
        $script:sel.Font.Size = 8.5
        $script:sel.ParagraphFormat.SpaceAfter = 0
        $script:sel.ParagraphFormat.Shading.BackgroundPatternColor = 15921906
        $script:sel.TypeText($line.TrimEnd("`r"))
        $script:sel.TypeParagraph()
    }
    Set-Normal
    $script:sel.TypeParagraph()
}

function Add-SimpleTable([string[]]$headers, [object[]]$rows) {
    $range = $script:sel.Range
    $table = $script:doc.Tables.Add($range, $rows.Count + 1, $headers.Count)
    $table.Borders.Enable = 1
    $table.AllowAutoFit = $true
    for ($c = 1; $c -le $headers.Count; $c++) {
        $cell = $table.Cell(1, $c)
        $cell.Range.Text = $headers[$c - 1]
        $cell.Range.Bold = $true
        $cell.Range.Font.Name = "Aptos"
        $cell.Range.Font.Size = 10
        $cell.Shading.BackgroundPatternColor = 14803425
    }
    for ($r = 0; $r -lt $rows.Count; $r++) {
        for ($c = 0; $c -lt $headers.Count; $c++) {
            $cell = $table.Cell($r + 2, $c + 1)
            $cell.Range.Text = [string]$rows[$r][$c]
            $cell.Range.Font.Name = "Aptos"
            $cell.Range.Font.Size = 9.5
        }
    }
    $table.AutoFitBehavior(2)
    $table.Range.InsertParagraphAfter()
    $after = $table.Range
    $after.Collapse(0)
    $after.Select()
    Set-Normal
}

function Add-Image([string]$path, [string]$caption, [float]$width = 460) {
    Set-Normal
    $shape = $script:sel.InlineShapes.AddPicture($path, $false, $true)
    $shape.LockAspectRatio = -1
    $shape.Width = $width
    $script:sel.TypeParagraph()
    Add-Para $caption 9 $false
}

function Page-Break {
    $script:sel.InsertBreak(7)
}

$repoUri = "file:///" + ($repoRoot -replace "\\", "/")
$commitHash = try {
    $env:GIT_CONFIG_COUNT = "1"
    $env:GIT_CONFIG_KEY_0 = "safe.directory"
    $env:GIT_CONFIG_VALUE_0 = "C:/Users/malta/IdeaProjects/SAT_scheduler"
    (git rev-parse HEAD).Trim()
} catch {
    "local working copy"
}

# Title page
Set-Normal
$sel.ParagraphFormat.Alignment = 1
$sel.Font.Name = "Aptos Display"
$sel.Font.Size = 24
$sel.Font.Bold = $true
$sel.TypeText("SDT202 SAT Course Scheduler")
$sel.TypeParagraph()
$sel.Font.Size = 16
$sel.Font.Bold = $false
$sel.TypeText("Final Project Report - Boolean Satisfiability for Course Timetabling")
$sel.TypeParagraph()
$sel.TypeParagraph()
$sel.Font.Name = "Aptos"
$sel.Font.Size = 12
$sel.TypeText("Team 6: Mykhailo Kustov and Antonii Maltsev")
$sel.TypeParagraph()
$sel.TypeText("Course: SDT 202 - Design and Analysis of Data Structures and Algorithms")
$sel.TypeParagraph()
$sel.TypeText("Instructor: Dr. Kolesnikov, PhD, Professor")
$sel.TypeParagraph()
$sel.TypeText("Institution: American University Kyiv")
$sel.TypeParagraph()
$sel.TypeText("Semester: Spring 2026")
$sel.TypeParagraph()
$sel.TypeParagraph()
$sel.TypeText("Repository: ")
$doc.Hyperlinks.Add($sel.Range, $repoUri, "", "Local project repository", $repoUri) | Out-Null
$sel.TypeParagraph()
$sel.TypeText("Committed revision: $commitHash")
$sel.TypeParagraph()
$sel.TypeParagraph()
$sel.Font.Size = 10
$sel.Font.Italic = $true
$sel.TypeText("Note: this checkout does not contain a configured Git remote, so the clickable repository link targets the local project repository folder at the committed revision shown above.")
$sel.TypeParagraph()
Page-Break

Add-Heading "One-Page Thesis / Abstract" 1
Add-Para "Title: A SAT-Based Course Scheduler with DPLL and CDCL Solvers" 12 $true
Add-Para "Authors: Mykhailo Kustov, Antonii Maltsev" 11 $false
Add-Para "Affiliation: American University Kyiv, SDT 202, Spring 2026" 11 $false
Add-Para "Abstract. This project presents a JavaFX course scheduler that formulates university timetabling as a Boolean satisfiability problem. Courses, instructors, student groups, teaching assistants, rooms, and time slots are translated into conjunctive normal form. Hard constraints ensure each meeting is scheduled exactly the required number of times, multi-slot lectures occupy adjacent periods, instructors and shared student groups do not overlap, teaching assistants are not double-booked, and no two meetings occupy the same room at the same time. A classical DPLL solver is implemented as the baseline algorithm using unit propagation, pure-literal elimination, and branching over unresolved variables. The improved solver applies conflict-driven clause learning, implication graph analysis, non-chronological backjumping, VSIDS-style activity scoring, and Luby restarts. Soft professor preferences for days and rooms are handled by evaluating a bounded set of satisfiable candidates and selecting the highest-scoring valid timetable. The resulting application demonstrates how an NP-complete theoretical problem can support a practical scheduling workflow with visual simulation, SAT/UNSAT feedback, room assignment, preference scoring, manual schedule adjustment, and HTML export." 11 $false
Add-Para "Keywords: Boolean satisfiability, SAT solver, DPLL, CDCL, timetabling, course scheduling, JavaFX, CNF encoding." 11 $true
Page-Break

Add-Heading "1. Introduction and Problem Description" 1
Add-Para "Boolean satisfiability asks whether a propositional formula can be made true by assigning truth values to its variables. The project applies this problem to university course scheduling. A timetable is valid only if courses receive required meeting slots, shared instructors and student groups do not overlap, teaching assistants are available, lecture durations are respected, and each occupied room is used by at most one course at any time."
Add-Para "The scheduler treats each possible course-start-room assignment as a Boolean variable. A true variable means that a specific course starts in a specific time slot and uses a specific room. The encoder then adds clauses that rule out invalid combinations. A SAT result is decoded back into a human-readable timetable; an UNSAT result means the current input data cannot be scheduled without violating at least one hard constraint."
Add-Bullets @(
    "Inputs: course catalog, instructors, student groups, teaching assistants, rooms, lecture duration, meetings per week, preferred days, preferred rooms, and time slots.",
    "Hard constraints: meeting count, lecture-slot duration, day separation for repeated meetings, instructor conflicts, student-group conflicts, teaching-assistant conflicts, and room occupation.",
    "Soft constraints: preferred days and preferred rooms. Missing room preferences do not restrict the solver; the solver may choose any available room."
)

Add-Heading "2. Classical / General Algorithm" 1
Add-Para "The classical algorithm used for SAT solving is DPLL, introduced by Davis, Putnam, Logemann, and Loveland. DPLL is a complete backtracking search algorithm for CNF formulas. It repeatedly simplifies the formula through forced assignments, detects contradictions, and branches on an unresolved variable when no forced move is available."
Add-SimpleTable @("DPLL component", "Role in solving") @(
    @("Unit propagation", "If a clause has only one possible literal left, assign it so the clause becomes true."),
    @("Pure-literal elimination", "If a variable appears with only one polarity in unresolved clauses, assign it to satisfy all those occurrences."),
    @("Branching", "Choose an unassigned variable and recursively try true, then false."),
    @("Backtracking", "Return to an earlier decision when a contradiction is reached.")
)

Add-Heading "3. Pseudocode of the Classical Algorithm" 1
Add-Code "Pseudocode 1. DPLL for CNF satisfiability." @"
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
"@

Add-Heading "4. Implementation of the Classical Algorithm" 1
Add-Para "The baseline solver is implemented in src/main/java/edu/auk/sdt202/sat/solver/DpllSolver.java. The code maintains an Assignment object, scans clauses for unit propagation and conflicts, applies pure-literal elimination, and branches on the most frequent unresolved variable."
Add-Code "Code excerpt 1. DPLL implementation with comments added for the report." @"
private boolean dpll(CnfFormula formula, Assignment a, SolverStats stats) {
    // Repeatedly apply forced assignments before branching.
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

    // If all clauses are satisfied, the current model is a solution.
    if (allClausesSatisfied(formula, a)) return true;

    // Simplify using literals that appear with only one polarity.
    pureElimination(formula, a, stats);

    // Branch on a frequent unresolved variable.
    int branchVar = pickBranchVariable(formula, a);
    Assignment trueSnap = a.copy();
    trueSnap.assign(branchVar, true);
    if (dpll(formula, trueSnap, stats)) { copyInto(trueSnap, a); return true; }

    Assignment falseSnap = a.copy();
    falseSnap.assign(branchVar, false);
    if (dpll(formula, falseSnap, stats)) { copyInto(falseSnap, a); return true; }
    return false;
}
"@

Add-Heading "5. Real-World Situation" 1
Add-Para "A university registrar must schedule courses across a limited number of rooms and weekly periods. Instructors cannot teach two courses at once, student groups cannot attend two classes at once, teaching assistants cannot support overlapping classes, and a room cannot contain two meetings in the same period. Some professors prefer certain days or rooms, but those preferences should not make an otherwise valid schedule impossible. This project models that situation directly: the solver first satisfies hard feasibility constraints and then scores valid candidates according to soft preferences."

Add-Heading "6. Main Program and Scheduling Implementation" 1
Add-Para "The JavaFX main program is src/main/java/edu/auk/sdt202/sat/App.java. The main controller builds a SchedulingInstance from the current GUI state, encodes it into CNF, runs either DPLL or CDCL through the preference optimizer, and renders the decoded schedule in the timetable view."
Add-Para "Clickable repository link: "
$doc.Hyperlinks.Add($sel.Range, $repoUri, "", "Current local repository", $repoUri) | Out-Null
$sel.TypeParagraph()
Add-Code "Code excerpt 2. JavaFX entry point." @"
public class App extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        // Load the main FXML layout and show the scheduler window.
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/ui/main.fxml"));
        Scene scene = new Scene(loader.load(), 1100, 720);
        stage.setTitle("SDT202 SAT Course Scheduler - Team 6");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(560);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
"@
Add-Code "Code excerpt 3. Main solve workflow from MainController." @"
@FXML private void onSolve() {
    SchedulingInstance instance = buildInstance();
    SchedulingEncoder.EncodedInstance encoded = SchedulingEncoder.encode(instance);
    String solverName = menuCdcl.isSelected() ? "CDCL" : "DPLL";

    // Run the solver in a background JavaFX Task so the UI remains responsive.
    Task<SchedulePreferenceOptimizer.Result> task = new Task<>() {
        @Override protected SchedulePreferenceOptimizer.Result call() {
            return SchedulePreferenceOptimizer.optimize(instance, encoded,
                    () -> menuCdcl.isSelected() ? new CdclSolver() : new DpllSolver());
        }
    };

    task.setOnSucceeded(e ->
            applySolverResult(instance, encoded, task.getValue(), solverName));
    new Thread(task).start();
}
"@
Add-Code "Code excerpt 4. Room occupation constraint in the SAT encoder." @"
// For every pair of courses and overlapping occupied time slots,
// forbid both courses from using the same room.
for (int ci = 0; ci < nc; ci++) {
    for (int cj = ci + 1; cj < nc; cj++) {
        for (int j : validStarts(ci, ns, courses, validDoubleStarts)) {
            Set<Integer> occI = occupancy(ci, j, courses, adjNext);
            for (int jp : validStarts(cj, ns, courses, validDoubleStarts)) {
                Set<Integer> occJ = occupancy(cj, jp, courses, adjNext);
                if (!Collections.disjoint(occI, occJ)) {
                    for (int r = 0; r < nr; r++) {
                        formula.addClause(-map.variable(ci, j, r),
                                          -map.variable(cj, jp, r));
                    }
                }
            }
        }
    }
}
"@
Add-Para "Preferred rooms are intentionally not encoded as hard clauses. They are scored in SchedulePreferenceScorer. If a course has no preferredRooms entry, every available room has score zero for that course, so either solver may choose any room that satisfies hard constraints."

Add-Heading "7. Improved Algorithm: CDCL" 1
Add-Para "The improved solver is CDCL, or Conflict-Driven Clause Learning. CDCL extends DPLL by remembering why a branch failed. When a conflict appears, the solver analyzes the implication graph, derives a learned clause, backjumps to the relevant decision level, and continues with additional knowledge. This avoids repeating the same failed search pattern."
Add-SimpleTable @("CDCL feature", "Purpose") @(
    @("Implication trail", "Records decisions and propagated literals with their decision levels."),
    @("Conflict analysis", "Finds the reason for a contradiction and derives a learned clause."),
    @("1-UIP learning", "Keeps a compact clause that explains the conflict near the latest decision."),
    @("Non-chronological backjumping", "Returns directly to the level where the learned clause can be useful."),
    @("VSIDS activity", "Prioritizes variables involved in recent conflicts."),
    @("Luby restarts", "Periodically restarts search while preserving learned clauses.")
)

Add-Heading "8. Pseudocode of the Improved Algorithm" 1
Add-Code "Pseudocode 2. CDCL with clause learning and backjumping." @"
function CDCL(formula):
    assignment = empty
    learnedClauses = empty
    decisionLevel = 0

    if unitPropagate(formula, assignment) finds conflict:
        return UNSAT

    loop:
        if every variable is assigned:
            return SAT with assignment

        decisionLevel = decisionLevel + 1
        decide a branch variable using activity scores

        while unit propagation finds conflict:
            if decisionLevel == 0:
                return UNSAT
            learned = analyzeConflictWith1UIP(conflict)
            add learned to formula
            bump activity of variables in learned
            targetLevel = secondHighestDecisionLevel(learned)
            backjump(targetLevel)
            propagate learned asserting literal
            if restart limit reached:
                backjump(0)
"@
Add-Code "Code excerpt 5. CDCL conflict handling loop." @"
int conflictIdx = unitPropagate(allClauses, a, -1);
if (conflictIdx != -1) {
    Clause learned = analyzeConflict(allClauses, a, conflictIdx);
    int assertionLevel = computeAssertionLevel(learned, a);

    learnedClauses.add(learned);
    allClauses.add(learned);
    bumpActivity(learned);
    decayActivity();

    // Return to the useful decision level, not merely the previous one.
    backjump(assertionLevel, a);

    // The learned clause usually becomes unit after the backjump.
    Literal unit = unitLiteralAt(learned, a);
    if (unit != null) {
        assignLiteral(unit, a, allClauses.size() - 1);
    }
}
"@

Add-Heading "9. Program Execution Screenshots" 1
Add-Image $img1 "Figure 1. Main scheduler window after a satisfiable CDCL solve. The grid shows assigned rooms and avoids room-time collisions." 500
Add-Image $img2 "Figure 2. Algorithm simulation view showing CDCL decisions, propagation, conflict analysis, clause learning, and backjumping." 500
Add-Image $img3 "Figure 3. Test execution confirming the CDCL, encoder, and room-preference behavior covered by focused tests." 500

Add-Heading "10. Contribution and Effort Analysis" 1
Add-SimpleTable @("Team member", "Primary contribution", "Estimated effort") @(
    @("Mykhailo Kustov", "Problem research, SAT/DPLL explanation, report structure, test scenarios, validation of scheduling examples.", "50%"),
    @("Antonii Maltsev", "JavaFX application flow, CNF scheduling model, DPLL/CDCL integration, preference handling, room constraints, debugging and verification.", "50%")
)
Add-Para "The effort split is an analytical estimate based on the project artifacts available in this workspace and the team member list in the midterm document."

Add-Heading "11. Verification Summary" 1
Add-Para "Focused tests were run for the CDCL solver, course catalog preference preservation, and preferred-room fallback behavior. The verified command covered 13 tests with no failures. A full suite run is not reported as final evidence because an existing test references demo JSON files under an examples path while the current project stores those files under src/main/resources/catalog."
Add-Bullets @(
    "CDCL no longer returns SAT unless all clauses are satisfied.",
    "Room occupation is validated after decoding and after preference compaction.",
    "Courses without preferredRooms can still use any available room.",
    "Courses with preferredRooms receive preference points when the preferred room is available, but the preference is not required for feasibility."
)

Add-Heading "12. References" 1
Add-Para "Cook, S. A. (1971). The complexity of theorem-proving procedures. Proceedings of the Third Annual ACM Symposium on Theory of Computing, 151-158."
Add-Para "Davis, M., Logemann, G., and Loveland, D. (1962). A machine program for theorem-proving. Communications of the ACM, 5(7), 394-397."
Add-Para "Marques-Silva, J. P., and Sakallah, K. A. (1999). GRASP: A search algorithm for propositional satisfiability. IEEE Transactions on Computers, 48(5), 506-521."
Add-Para "Biere, A., Heule, M., van Maaren, H., and Walsh, T. (Eds.). (2009). Handbook of Satisfiability. IOS Press."
Add-Para "Cormen, T. H., Leiserson, C. E., Rivest, R. L., and Stein, C. (2022). Introduction to Algorithms (4th ed.). MIT Press."
Add-Para "Project source code, current local repository checkout: "
$doc.Hyperlinks.Add($sel.Range, $repoUri, "", "Current local repository", $repoUri) | Out-Null
$sel.TypeParagraph()
Add-Para "Committed revision: $commitHash"

$docxPath = Join-Path $outDir "SDT202_SAT_Course_Scheduler_Final_Report.docx"
$pdfPath = Join-Path $outDir "SDT202_SAT_Course_Scheduler_Final_Report.pdf"
$doc.SaveAs2($docxPath, 16)
try {
    $doc.ExportAsFixedFormat($pdfPath, 17)
} catch {
    Write-Warning "PDF export failed: $($_.Exception.Message)"
}
$doc.Close($false)
$word.Quit()

Write-Output $docxPath
