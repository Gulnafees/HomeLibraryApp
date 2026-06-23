# نفیس اللہ کتب خانہ — Home Library Management System
## PROJECT HANDOFF DOCUMENT — v2.1.3 FINAL
### For bug fixes, new features, and improvements in any new chat

---

## SECTION 1 — PROJECT SNAPSHOT

| Property | Value |
|---|---|
| **App Name** | Nafees Ullah Home Library (نفیس اللہ کتب خانہ) |
| **Version** | 2.1.3 |
| **Language** | Java 17+ |
| **UI Framework** | Pure Java Swing (zero external libraries) |
| **Data Storage** | Tab-separated .txt files, UTF-8 encoded |
| **Platform** | Windows primary (also runs Linux/Mac) |
| **Internet Required** | Only for optional "Check for Updates" button |
| **Total Java Files** | 40+ files across 7 packages |
| **Total Lines of Code** | ~6,500+ lines |
| **Entry Point** | library.HomeLibraryApp |
| **Run Command** | java -cp out library.HomeLibraryApp |

---

## SECTION 2 — COMPLETE FILE STRUCTURE

```
HomeLibraryApp/
├── src/library/
│   ├── HomeLibraryApp.java              Entry point: boots services, shows login, launches MainFrame
│   ├── models/
│   │   ├── Book.java                    Abstract book — 19 fields incl. coverImagePath, pdfPath, pdfDriveUrl
│   │   ├── PurchasedBook.java           Concrete subclass — sourceLabel() = "Purchased"
│   │   ├── GiftBook.java                Concrete subclass — sourceLabel() = "Gift / Donation"
│   │   ├── BookFactory.java             Static factory — creates correct subclass from OwnershipType
│   │   ├── OwnershipType.java           Enum: PURCHASED, GIFT, INHERITED, DONATED, BORROWED_FROM_FRIEND
│   │   ├── Person.java                  Abstract user role — canEditBooks(), canBorrowBooks(), canViewPrices()
│   │   ├── Admin.java                   All permissions true — 16 table columns including price
│   │   ├── FamilyMember.java            canBorrowBooks=true, canEditBooks=false — 11 columns
│   │   ├── Friend.java                  All false (read-only guest) — 5 columns
│   │   ├── LendingRecord.java           Abstract + inner: ActiveLendingRecord, ReturnedLendingRecord
│   │   ├── LendingRecordFactory.java    Static factory for active/returned records
│   │   ├── UserAccount.java             Credentials: username, SHA-256 hash, role, displayName, securityQ
│   │   └── BookRequest.java             NEW — borrow/PDF request with enum Status: PENDING/APPROVED/DECLINED
│   ├── services/
│   │   ├── LibraryManager.java          All book CRUD, search/filter, lending, stats, HTML report builder
│   │   ├── AuthService.java             Login, createUser, deleteUser, adminForceReset, password recovery
│   │   └── RequestService.java          NEW — manages BookRequests, persists to data/requests.txt
│   ├── utils/
│   │   ├── Theme.java                   Light/Dark colors + fonts — static fields, apply(dark) + listeners
│   │   ├── UIUtils.java                 Component factory: RoundedCard, buttons, tables, badges, text fields
│   │   ├── FileUtil.java                Backup ZIP, restore ZIP, saveCoverImage, savePdf, openFile
│   │   └── UpdateChecker.java           GitHub releases / manifest checker — config URL, manual trigger, download
│   ├── ui/
│   │   └── MainFrame.java               Main window + SidebarPanel (inner class) — role-aware, request badge
│   ├── panels/
│   │   ├── DashboardPanel.java          6 stat cards, recent books, active loans, mini stats
│   │   ├── LibraryPanel.java            Book table CRUD, toolbar, context menu, Request Book button
│   │   ├── DigitalBooksPanel.java       Local PDF + Google Drive link — upload, open, set, clear per book
│   │   ├── SearchPanel.java             6 simultaneous filters + sort + TSV export
│   │   ├── LendingPanel.java            Lend/Return form, Active Loans tab, Returned History tab
│   │   ├── StatisticsPanel.java         Bar charts + donut pie + top-authors — pure Graphics2D, no libs
│   │   ├── ReportsPanel.java            HTML report viewer — Generate / Export / Print
│   │   ├── ReviewsPanel.java            NEW — submit comments + admin review inbox
│   │   ├── SettingsPanel.java           Theme, font, backup, restore, password, security Q, update checker
│   │   ├── BookRequestsPanel.java       NEW — Admin: approve/decline; Family/Guest: submit requests
│   │   └── UserManagementPanel.java     NEW — Admin only: add/remove users, reset passwords
│   └── dialogs/
│       ├── LoginDialog.java             Split-panel login + shake animation + Forgot Password link
│       ├── ForgotPasswordDialog.java    Tab1: security question; Tab2: admin reset — fully offline
│       ├── AddBookDialog.java           Add/Edit: cover image, local PDF, Google Drive URL, all fields
│       ├── BookDetailsDialog.java       Read-only view — Open Local PDF + Open from Drive + Edit/Lend
│       └── AddUserDialog.java           NEW — Admin creates FamilyMember/Guest with username/password/role
│
├── data/
│   ├── books.txt                        19-column, tab-separated, UTF-8
│   ├── users.dat                        Pipe-separated, SHA-256 passwords — auto-created
│   └── requests.txt                     Tab-separated requests — auto-created
├── assets/
│   ├── covers/                          Cover images — auto-copied by app
│   ├── pdfs/                            Local PDF files — auto-copied by app
│   └── icons/                           Reserved for future icons
├── backup/                              ZIP backups created by Settings panel
├── compile.bat / compile.sh             Compile: javac -d out (NO jar needed)
├── run.bat / run.sh                     Run: java -cp out library.HomeLibraryApp
├── package.bat                          Create .exe installer (needs JDK + WiX Toolset 3.11)
├── .gitignore
├── README.md
└── PROJECT_HANDOFF.md                   This file
```

---

## SECTION 3 — DATA FILE FORMATS

### books.txt — 19 columns, tab-separated, UTF-8

| # | Header | Notes |
|---|---|---|
| 0 | Book_id | B_1, B_2 … |
| 1 | Title | Required |
| 2 | Author | |
| 3 | Language | Urdu, English, Arabic … |
| 4 | Genre | Islamic, Fiction … |
| 5 | Volumes | Integer |
| 6 | Copies | Integer — NEW in v2 |
| 7 | Price (Rs) | Decimal |
| 8 | Cupboard # | |
| 9 | Shelf Name | |
| 10 | Buyer/Owner | |
| 11 | Rating | |
| 12 | Reading Status | Pending / Reading / Completed / Abandoned |
| 13 | Borrowed By | Empty if available |
| 14 | Borrow Date | yyyy-mm-dd or empty |
| 15 | Ownership | PURCHASED / GIFT / INHERITED / DONATED |
| 16 | CoverPath | Absolute path or empty — NEW in v2 |
| 17 | PdfPath | Absolute path or empty — NEW in v2 |
| 18 | PdfDriveUrl | Full https:// URL or empty — NEW in v2 |

Rules: UTF-8 only. "In Reading" auto-fixed to "Reading". Missing columns = empty string.

### users.dat — pipe-separated
```
username|sha256hash|role|displayName|securityQuestion|securityAnswerHash
```
Roles: Admin / FamilyMember / Guest
Passwords: SHA-256 via AuthService.hash(String)

### requests.txt — tab-separated
```
id[TAB]bookId[TAB]bookTitle[TAB]requesterUsername[TAB]requesterName[TAB]date[TAB]type[TAB]status[TAB]adminNote
```
type: BORROW or PDF_ACCESS
status: PENDING / APPROVED / DECLINED

---

## SECTION 4 — ROLE PERMISSIONS

| Permission | Admin | FamilyMember | Guest |
|---|---|---|---|
| View books | YES | YES | YES |
| See prices | YES | NO | NO |
| Add/Edit/Remove books | YES | NO | NO |
| Lend/Return directly | YES | YES | NO |
| Submit book requests | YES | YES | YES |
| Approve/Decline requests | YES | NO | NO |
| Upload local PDFs | YES | NO | NO |
| Set Drive links | YES | NO | NO |
| Open Drive PDFs | YES | YES | YES |
| User Management panel | YES | HIDDEN | HIDDEN |
| Add/Remove users | YES | NO | NO |

---

## SECTION 5 — SIDEBAR NAVIGATION

| Item | Key | Who Sees | Badge |
|---|---|---|---|
| Dashboard | dashboard | All | — |
| Library | library | All (limited by role) | — |
| Digital Books | digital | All (limited by role) | — |
| Search | search | All | — |
| Lending | lending | All | — |
| Statistics | statistics | All | — |
| Reports | reports | All | — |
| Book Requests | requests | All | RED number = pending count |
| Users | users | Admin ONLY | — |
| Settings | settings | All | — |

---

## SECTION 6 — COLOR SCHEME

### Sidebar (always dark):
- Background: #1a2744 | Active item: #3b82f6 | Text: #94a3b8 | Active text: #ffffff

### Light Mode (default):
- Content BG: #f0f4f8 | Card BG: #ffffff | Text: #1e293b | Border: #e2e8f0

### Dark Mode (toggle in Settings):
- Content BG: #0f172a | Card BG: #1e293b | Text: #f1f5f9 | Border: #334155

### Accent Colors:
- Blue: #3b82f6 | Green: #22c55e | Amber: #f59e0b | Red: #ef4444 | Purple: #8b5cf6
- Google Drive blue: #1a73e8 (Drive buttons only)

---

## SECTION 7 — KEY METHODS REFERENCE

### LibraryManager:
- loadFromFile(Path) — parse 19 cols, build index
- saveToFile(Path) — write all books back
- addBook / updateBook / removeBook — CRUD
- lendBook(id, borrower, borrowDate, dueDate) — marks lent
- returnBook(id, returnDate) — clears borrow fields
- searchAndFilter(query, genre, lang, status, avail, owner, shelf, sort) — multi-filter
- buildReportHtml(Person) — returns HTML string
- nextBookId() — returns "B_N+1"

### AuthService:
- authenticate(user, pass) — returns Person or null
- createUser(user, pass, role, displayName) — false if taken
- deleteUser(user, requestedBy) — refuses self-delete + last-admin
- adminForceReset(user, newPass) — no current pass needed
- changePassword(user, currentPass, newPass) — requires current
- setSecurityQuestion / resetWithSecurityAnswer / adminReset

### RequestService:
- submit(bookId, bookTitle, user, name, type) — creates PENDING
- approve(requestId, note) / decline(requestId, note)
- getPending() / getByUser(username) / pendingCount()

### UpdateChecker:
- check(updateUrl) — returns UpdateInfo from a GitHub release API or JSON manifest
- isNewerVersion(remote, current) — numeric comparison
- openDownloadPage(url) — Desktop.browse()
- downloadUpdate(info) / launchDownloaded(path) — one-click installer download and launch

---

## SECTION 8 — BUILD & RUN

### Windows:
```
compile.bat    →  javac -encoding UTF-8 -d out src\library\**\*.java
run.bat        →  java -cp out library.HomeLibraryApp
package.bat    →  jpackage → installer\HomeLibrary-2.1.3.exe (needs WiX 3.11)
```

### Why no JAR:
Oracle javapath has javac but not jar.exe. Running from class files works identically.
Fix: install Eclipse Temurin JDK 17 from adoptium.net.

### Default logins:
- nafees / admin123 (Admin)
- family / family123 (Family Member)
- guest / guest123 (Guest)

---

## SECTION 9 — WHAT IS DONE vs PENDING

### Done:
- All 10 panels, all 5 dialogs
- 19-column book format with cover + local PDF + Drive URL
- Full lending system with history and overdue detection
- User management (add, remove, reset password)
- Book request system (submit, approve, decline, auto-lend)
- Red badge on sidebar showing pending request count
- Google Drive PDF link per book
- GitHub update checker (manual, Settings panel)
- Light/Dark theme, backup/restore, password recovery
- Role-aware sidebar, role-based data views
- Custom bar charts + pie chart (pure Graphics2D)
- HTML report export + print

### Possible next features:
- One-click updates from GitHub Releases or a JSON manifest
- PDF sync button (download all Drive PDFs in one click)
- Reading progress tracker (page number / percentage)
- Grid/cover view in Library panel
- Print book catalogue
- CSV/Excel export
- Notification when request is actioned
- Keyboard shortcuts (Ctrl+N, Ctrl+F etc.)
- Drag-and-drop PDF onto book row
- Book borrowing history per individual book
- Multi-language Urdu UI option

---

## SECTION 10 — QUICK REFERENCE: WHICH FILE TO EDIT

| Task | Files |
|---|---|
| New book field | Book.java + LibraryManager.java + AddBookDialog.java + BookDetailsDialog.java |
| Colors/fonts | Theme.java |
| Button/card/table style | UIUtils.java |
| New sidebar panel | MainFrame.java + new Panel class |
| Login screen | LoginDialog.java |
| New setting | SettingsPanel.java |
| Report content | LibraryManager.buildReportHtml() |
| Search filter | SearchPanel.java + LibraryManager.searchAndFilter() |
| Dashboard cards | DashboardPanel.java |
| Charts | StatisticsPanel.java |
| Lending rules | LendingPanel.java + LibraryManager.java |
| New user role | Person.java + AuthService.java + AddUserDialog.java |
| Request flow | BookRequestsPanel.java + RequestService.java |
| User management | UserManagementPanel.java + AuthService.java |
| Update checker | UpdateChecker.java + SettingsPanel.java |
| File paths/folders | FileUtil.java |
| Drive PDF logic | DigitalBooksPanel.java + Book.java |

---

## SECTION 11 — HOW TO CONTINUE IN A NEW CHAT

### Paste this at the start:
"I have a Java Swing home library app — HomeLibraryApp v2.1.3.
Here is the complete project handoff document: [paste this file]
I want to: [describe your need]"

### When reporting a bug:
Share the exact error text from the black CMD window.
Error will show file name + line number — that tells exactly which file to fix.

### When adding a feature:
Describe which panel it belongs to + what happens on user interaction.
AI provides only the changed file(s) — you replace and recompile.

### Files given to new AI:
Upload HomeLibraryApp_FINAL.zip and reference PROJECT_HANDOFF.md inside it.

---

*PROJECT_HANDOFF.md — HomeLibraryApp v2.1.3 FINAL*
*Covers every file, format, feature, and decision made during development.*

  - Font upgrade: `Theme.java` now prefers `Jameel Noori Nastaleeq` when the font is installed or when `assets/fonts/JameelNooriNastaleeq.ttf` is present.
