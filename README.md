# نفیس اللہ کتب خانہ — Home Library Management System v2.1.3

A **professional, fully offline** home library desktop application built in Java Swing.  
Modern, premium UI with dark sidebar navigation, stat cards, charts, and full book management.

---

## ✨ Features

| Feature | Details |
|---|---|
| **Dashboard** | Live stat cards, recent books, active loans, quick statistics |
| **Library** | Full CRUD, sortable table, context menu, book details view |
| **Digital Books** | Upload / open / replace / remove PDF per book |
| **Book Covers** | Attach JPG / PNG covers; displayed in detail view |
| **Advanced Search** | Filter by title, author, genre, language, status, owner, availability |
| **Lending** | Lend, return, overdue tracking, full history |
| **Statistics** | Custom bar charts + pie chart (no external library) |
| **Reports** | HTML summary report, export to file, print |
| **Settings** | Light / Dark mode, font size, backup ZIP, restore, change password, update checks, update URL |
| **Password Recovery** | Security question (offline) + Admin reset — no internet required |
| **Import & Share** | Export a books-only TSV bundle and import it again from a Drive link or local file |
| **Reviews & Comments** | Users can submit feedback; admin can read every review in one place |
| **Reading Progress** | Track personal progress for each book with a saved percentage |
| **User Roles** | Admin (full access) · Family Member (browse + borrow) · Guest (view only) |

---

## 📋 Requirements

- **Java 17** or higher (JDK, not just JRE)
- Windows 10/11 (also works on Linux / macOS)
- No internet connection required
- No external dependencies / libraries

Check your Java version:
```
java -version
```

---

## 🚀 Quick Start

### Windows

```bat
compile.bat      ← builds HomeLibraryApp.jar
run.bat          ← launches the app
```

### Linux / macOS

```bash
chmod +x compile.sh run.sh
./compile.sh
./run.sh
```

### Manual Compile & Run

```bash
# Compile
javac -encoding UTF-8 -d out \
    src/library/models/*.java \
    src/library/services/*.java \
    src/library/utils/*.java \
    src/library/dialogs/*.java \
    src/library/panels/*.java \
    src/library/ui/*.java \
    src/library/HomeLibraryApp.java

# Create JAR
echo "Main-Class: library.HomeLibraryApp" > manifest.txt
jar cfm HomeLibraryApp.jar manifest.txt -C out .

# Run
java -jar HomeLibraryApp.jar
```

---

## 📦 Import, Share, and Personalize

- Export your library as a TSV bundle from **Settings → Import & Share**.
- For updates, paste a GitHub Releases API URL or a public JSON manifest into **Settings → Updates**.
- `update-manifest.example.json` shows the custom manifest format.
- Share that file through Google Drive, Dropbox, or any direct download link.
- Import it again to merge or replace books in another copy of the app.
- Track each book with a saved **progress percentage** and keep the data local to your profile.
- For Urdu typography, add `assets/fonts/JameelNooriNastaleeq.ttf` to your repo, or install the font system-wide; the app will use it automatically when available.

---

## 🔐 Default Login Credentials

| Username | Password | Role |
|---|---|---|
| `nafees` | `admin123` | Admin (full access) |
| `family` | `family123` | Family Member |
| `guest` | `guest123` | Guest (read only) |

> ⚠️ **Change passwords** after first login via **Settings → Security → Change Password**.

> Demo login credentials are documented here only, not shown on the login screen.

---

## 📁 Project Structure

```
HomeLibraryApp/
│
├── src/library/
│   ├── HomeLibraryApp.java          ← Entry point
│   │
│   ├── models/                      ← Data models
│   │   ├── Book.java                  Abstract book base class
│   │   ├── PurchasedBook.java         Purchased subclass
│   │   ├── GiftBook.java              Gift/donation subclass
│   │   ├── BookFactory.java           Factory for correct subclass
│   │   ├── OwnershipType.java         Enum: PURCHASED, GIFT, etc.
│   │   ├── Person.java                Abstract user role
│   │   ├── Admin.java                 Full access role
│   │   ├── FamilyMember.java          Borrow + browse role
│   │   ├── Friend.java                Read-only guest role
│   │   ├── LendingRecord.java         Active & returned records
│   │   ├── LendingRecordFactory.java  Factory for lending records
│   │   └── UserAccount.java           Credentials + security Q
│   │
│   ├── services/
│   │   ├── LibraryManager.java        Core CRUD, search, lending, stats
│   │   └── AuthService.java           Login, password recovery, users
│   │
│   ├── utils/
│   │   ├── Theme.java                 Light/Dark colors + fonts
│   │   ├── UIUtils.java               Component factory (cards, buttons, table)
│   │   └── FileUtil.java              Backup, restore, PDF/cover I/O
│   │
│   ├── ui/
│   │   └── MainFrame.java             Main window + animated Sidebar
│   │
│   ├── panels/
│   │   ├── DashboardPanel.java        Stat cards + recent activity
│   │   ├── LibraryPanel.java          Book table + CRUD toolbar
│   │   ├── DigitalBooksPanel.java     PDF management
│   │   ├── SearchPanel.java           Multi-filter search
│   │   ├── LendingPanel.java          Lend / return / history
│   │   ├── StatisticsPanel.java       Bar charts + pie chart
│   │   ├── ReportsPanel.java          HTML report viewer
│   │   └── SettingsPanel.java         Theme, backup, security
│   │
│   └── dialogs/
│       ├── LoginDialog.java           Professional login screen
│       ├── AddBookDialog.java         Add / edit book form
│       ├── BookDetailsDialog.java     Read-only detail view
│       └── ForgotPasswordDialog.java  Security Q + Admin reset
│
├── data/
│   ├── books.txt                    ← Book database (tab-separated, UTF-8)
│   └── users.dat                    ← User accounts (auto-created)
│
├── assets/
│   ├── covers/                      ← Book cover images (auto-managed)
│   └── pdfs/                        ← PDF files (auto-managed)
│
├── backup/                          ← ZIP backups (created by app)
│
├── compile.bat / compile.sh         ← Build scripts
├── run.bat / run.sh                 ← Launch scripts
└── README.md
```

---

## 📖 Book Data Format (books.txt)

Tab-separated, UTF-8. Columns:

```
Book_id  Title  Author  Language  Genre  Volumes  Copies  Price(Rs)
Cupboard#  ShelfName  Buyer/Owner  Rating  ReadingStatus
BorrowedBy  BorrowDate  Ownership  CoverPath  PdfPath
```

**Reading Status** values: `Pending` · `Reading` · `Completed` · `Abandoned`  
**Ownership** values: `PURCHASED` · `GIFT` · `INHERITED` · `DONATED`

---

## 🎨 Design Language

| Element | Value |
|---|---|
| Sidebar | Deep Navy `#1a2744` |
| Active item | Blue accent `#3b82f6` |
| Content BG (Light) | `#f0f4f8` |
| Card BG | White / `#1e293b` (dark) |
| Success green | `#22c55e` |
| Warning amber | `#f59e0b` |
| Danger red | `#ef4444` |
| Font | Segoe UI (Windows system font) |

---

## 📦 Packaging as Windows EXE (Optional)

After building `HomeLibraryApp.jar`, use **Launch4j** or **jpackage**:

### Using jpackage (JDK 14+)
```bat
jpackage ^
  --input . ^
  --name "HomeLibrary" ^
  --main-jar HomeLibraryApp.jar ^
  --main-class library.HomeLibraryApp ^
  --type exe ^
  --win-shortcut ^
  --win-menu ^
  --win-menu-group "HomeLibrary" ^
  --app-version 2.0
```

### Using Launch4j
1. Set **Main class**: `library.HomeLibraryApp`  
2. Set **Jar**: `HomeLibraryApp.jar`  
3. Set **Min JRE**: `17`  
4. Build → `HomeLibrarySetup.exe`

---

## 🛡️ Password Recovery (Offline)

1. **Security Question** — Set a question in **Settings → Security**.  
   On login screen → **Forgot password?** → answer to reset.

2. **Admin Reset** — Admin can reset any user's password  
   via **Forgot password? → Admin Reset tab**.

No email, OTP, or internet required.

---

## 📊 Statistics & Reports

- **Statistics page**: Bar charts for genre, language, reading status; pie chart for availability; top authors.
- **Reports page**: Full HTML report — exportable as `.html` file, printable.

---

*Built with pure Java Swing — no external libraries, no internet, no cloud.*
