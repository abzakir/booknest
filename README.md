<div align="center">

<img src="docs/readme/banner.svg" alt="BookNest: a library system, designed with GRASP and GoF" width="100%">

<p>
  <img src="https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17">
  <img src="https://img.shields.io/badge/JavaFX-21-2b6cb0?style=for-the-badge&logo=java&logoColor=white" alt="JavaFX 21">
  <img src="https://img.shields.io/badge/MySQL-8-4479A1?style=for-the-badge&logo=mysql&logoColor=white" alt="MySQL 8">
  <img src="https://img.shields.io/badge/Maven-wrapper-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white" alt="Maven wrapper">
  <img src="https://img.shields.io/badge/JUnit_5-23_passing-25A162?style=for-the-badge&logo=junit5&logoColor=white" alt="23 JUnit tests passing">
  <img src="https://img.shields.io/badge/pair_programmer-Claude-D97757?style=for-the-badge&logo=claude&logoColor=white" alt="Pair programmer: Claude">
</p>

**A desktop library system for a university library, built for CS-3004 Software Design &amp; Analysis.**<br>
Twelve use cases, three roles, one MySQL database, and a design you can follow from the use case down to the line of code.

[App tour](#app-tour) · [Architecture](#architecture) · [Inside one click](#inside-one-click) · [Patterns](#design-patterns) · [Run it](#run-it) · [Diagrams](#the-diagrams) · [How it was built](#how-this-was-really-built)

</div>

<br>

<table align="center">
  <tr>
    <td align="center" width="150"><h2>12</h2>use cases</td>
    <td align="center" width="150"><h2>3</h2>roles</td>
    <td align="center" width="150"><h2>530</h2>titles, Dostoevsky to Iqbal</td>
    <td align="center" width="150"><h2>14</h2>GRASP + GoF patterns</td>
    <td align="center" width="150"><h2>23</h2>unit tests</td>
  </tr>
</table>

## App tour

<p align="center">
  <img src="docs/readme/tour.gif" alt="A tour of ten BookNest screens: sign in, librarian dashboard, issue book, return book with the Observer pop-up, search, acquisitions, reports, the administrator in dark mode, the member home page and recommendations" width="900">
</p>

<details>
<summary><b>See every screen full size</b></summary>
<br>

| | |
|:---:|:---:|
| <img src="docs/screenshots/login.png" width="420"><br>**Sign in** | <img src="docs/screenshots/librarian_home.png" width="420"><br>**Librarian dashboard** |
| <img src="docs/screenshots/issue_book.png" width="420"><br>**Issue Book** with its SSD strip | <img src="docs/screenshots/return_book_observer.png" width="420"><br>**Return Book**: the Observer pop-up |
| <img src="docs/screenshots/search_catalogue.png" width="420"><br>**Search Catalogue** | <img src="docs/screenshots/acquisition.png" width="420"><br>**Acquisitions** within budget |
| <img src="docs/screenshots/reports.png" width="420"><br>**Library Reports** (PDF and CSV) | <img src="docs/screenshots/admin_home_dark.png" width="420"><br>**Administrator** in dark mode |
| <img src="docs/screenshots/member_home.png" width="420"><br>**My Library** (member) | <img src="docs/screenshots/member_recommendations.png" width="420"><br>**Recommended for you** |

</details>

## What it does

<table>
  <tr>
    <th width="33%">Librarian</th>
    <th width="33%">Member</th>
    <th width="33%">Library Administrator</th>
  </tr>
  <tr valign="top">
    <td>
      <ul>
        <li>Register members, take the deposit</li>
        <li>Issue and return books, with fines worked out by the fine rule</li>
        <li>Verify lost and damaged books</li>
        <li>Add titles and copies, move or withdraw copies</li>
        <li>Order the books members ask for, within the budget</li>
      </ul>
    </td>
    <td>
      <ul>
        <li>Search 530 titles, see every copy and its shelf</li>
        <li>Reserve a book and join the queue</li>
        <li>Renew loans (unless someone is waiting)</li>
        <li>Pay fines by card, wallet or bank</li>
        <li>Get book recommendations</li>
      </ul>
    </td>
    <td>
      <ul>
        <li>Suspend, reinstate or change a member's category</li>
        <li>Waive charges, always with a reason</li>
        <li>Seven reports, saved as PDF or CSV</li>
        <li>Switch the fine rule at run time</li>
        <li>Payroll for library staff</li>
      </ul>
    </td>
  </tr>
</table>

> [!NOTE]
> The payment gateway and the email/SMS service are simulated, so no real money moves and nobody gets a text at 3 AM about their overdue copy of *Introduction to Algorithms*.

## Architecture

Three layers, three packages, and a rule that each layer talks only to the one below it.

```mermaid
flowchart LR
    UI["🖥️ <b>ui</b><br/>JavaFX screens"]
    C["🎛️ <b>bl.controller</b><br/>one controller<br/>per use case"]
    D["📚 <b>bl.domain + bl.service</b><br/>Member · Loan · LoanPolicy<br/>LoanRegister · FinePolicy"]
    X["🌐 <b>bl.external</b><br/>«interface» PaymentGateway<br/>«interface» Notifier"]
    I["🔌 <b>db.dao</b><br/>17 DAO interfaces"]
    M["🗄️ <b>db.mysql</b><br/>17 MySQL DAOs"]
    DB[("MySQL 8<br/>18 tables")]
    UI -->|"button calls<br/>enterCopyId()"| C
    C -->|delegates| D
    D -.->|"talks to outside<br/>systems through"| X
    D -->|"save(loan)"| I
    I -->|implemented by| M
    M -->|"PreparedStatement<br/>in one transaction"| DB
```

- **The UI never sees SQL.** Every button calls one controller method with the same name as the SSD event.
- **The business layer never sees MySQL.** It only knows DAO interfaces; `DAOFactory` picks the vendor.
- **Business rules are Java**, not database triggers, so the 23 unit tests can check them.

<details>
<summary><b>Prove it</b> (both commands print nothing)</summary>

```powershell
Select-String -Path src\main\java\booknest\ui\*.java -Pattern "import java.sql|import booknest.db"
Select-String -Path src\main\java\booknest\bl\domain\*.java -Pattern "import javafx|import java.sql"
```

</details>

## Inside one click

This is **SD-04 Issue Book** from our Deliverable 5, redrawn. The Java method makes the same calls in the same order, and each line carries the message number as a comment: see [`IssueBookController.enterCopyId()`](src/main/java/booknest/bl/controller/IssueBookController.java#L85-L118).

```mermaid
sequenceDiagram
    actor L as Librarian
    participant UI as :IssueBookUI
    participant C as :IssueBookController
    participant TC as :TitleCatalogue
    participant CP as cp:BookCopy
    participant P as :LoanPolicy
    participant R as :LoanRegister
    participant LN as l:Loan
    loop for each copy being borrowed
        L->>UI: scans ACC-00004
        UI->>C: 2: enterCopyId(accessionNo)
        C->>TC: 2.1: cp := findCopy(accessionNo)
        C->>CP: 2.2: available := isAvailable()
        C->>P: 2.3: allowed := canBorrow(m, issuedSoFar)
        C->>P: 2.4: due := dueDateFor(m.category, today)
        C->>R: 2.5: l := issue(m, cp, due)
        R->>LN: 2.5.1: «create»(m, cp, due)
        C->>CP: 2.6: markOnLoan()
        C-->>UI: title, dueDate
    end
```

## Design patterns

Every class names its pattern in a comment. Search the code for `GRASP:` or `GoF:`.

<details open>
<summary><b>GRASP</b>, with the line that proves each one</summary>
<br>

| Pattern | Where | In one sentence |
|---|---|---|
| **Controller** | [`IssueBookController.java#L86`](src/main/java/booknest/bl/controller/IssueBookController.java#L86) | One controller per use case receives each system event and only delegates. |
| **Information Expert** | [`Member.remainingLimit()`](src/main/java/booknest/bl/domain/Member.java#L78), [`Title.copiesFree()`](src/main/java/booknest/bl/domain/Title.java#L65), [`Loan.daysLate()`](src/main/java/booknest/bl/domain/Loan.java#L61) | The class that has the data does the sum. |
| **Creator** | [`LoanRegister.issue()`](src/main/java/booknest/bl/service/LoanRegister.java#L30), [`AcquisitionOrder.addLine()`](src/main/java/booknest/bl/domain/AcquisitionOrder.java#L44) | Whoever records or contains the objects creates them. |
| **Pure Fabrication** | [`MemberRegistry`](src/main/java/booknest/bl/service/MemberRegistry.java), `LoanRegister`, `ReservationQueue`, `AccountLedger` | Not library concepts. We made them up so Member and Loan stay small. |
| **Low Coupling** | [`LibraryContext.java#L39`](src/main/java/booknest/bl/service/LibraryContext.java#L39), [`DAOFactory.java#L34`](src/main/java/booknest/db/DAOFactory.java#L34) | Controllers get interfaces, never JDBC classes or concrete vendors. |
| **High Cohesion** | [`FinePolicy`](src/main/java/booknest/bl/service/FinePolicy.java#L48), [`LoanPolicy`](src/main/java/booknest/bl/service/LoanPolicy.java#L46), [`AuditTrail`](src/main/java/booknest/bl/service/AuditTrail.java#L77) | Fines, lending rules, logging: one job each. |
| **Polymorphism** | [`Charge.getReason()`](src/main/java/booknest/bl/domain/Charge.java#L64) | One `List<Charge>`, two kinds of charge, each explains itself. |
| **Protected Variations** | [`PaymentGateway`](src/main/java/booknest/bl/external/PaymentGateway.java#L10), [`Notifier`](src/main/java/booknest/bl/external/Notifier.java#L16) | Swap the card service or Email for SMS without touching a controller. |

</details>

<details>
<summary><b>GoF</b>, and where you can see each one in the app</summary>
<br>

| Pattern | Code | See it in the app |
|---|---|---|
| **Singleton** | [`DBConnection.getInstance()`](src/main/java/booknest/db/DBConnection.java#L48) | One shared connection manager |
| **Factory** | [`DAOFactory`](src/main/java/booknest/db/DAOFactory.java#L34), [`NotifierFactory`](src/main/java/booknest/bl/external/NotifierFactory.java#L17) | Fine &amp; Settings → notification channel |
| **Strategy** | [`FinePolicy.setStrategy()`](src/main/java/booknest/bl/service/FinePolicy.java#L81), recommendation rules, CSV/PDF exporters | Fine &amp; Settings → "Per working day" |
| **Observer** | [`ReservationQueue.addObserver()`](src/main/java/booknest/bl/service/ReservationQueue.java#L32) | Return `ACC-00002` → "held for Maryam Javed" pop-up |
| **Adapter** | [`CardPaymentGateway`](src/main/java/booknest/bl/external/CardPaymentGateway.java#L22), [`SmsNotifier`](src/main/java/booknest/bl/external/SmsNotifier.java#L25) | Pay Fines → card `4111 1111 1111 1111` |
| **Template Method** | [`Screen.view()`](src/main/java/booknest/ui/Screen.java#L48) calls each page's `buildContent()` | Every page has the same header and SSD strip |

</details>

### OOP in one picture

```mermaid
classDiagram
    direction LR
    class Staff {
        <<abstract>>
        +getRole() String*
    }
    class Charge {
        <<abstract>>
        +getReason() String*
    }
    class PaymentGateway {
        <<interface>>
        +requestAuthorisation(amount, details) String
    }
    class Notifier {
        <<interface>>
        +notify(member, message) boolean
    }
    Staff <|-- Librarian
    Staff <|-- LibraryAdministrator
    Charge <|-- OverdueFine
    Charge <|-- ReplacementCharge
    PaymentGateway <|.. CardPaymentGateway
    Notifier <|.. EmailNotifier
    Notifier <|.. SmsNotifier
    AcquisitionOrder "1" *-- "1..*" OrderLine : contains
    LoanRegister o-- "0..*" Loan : holds
```

Abstract classes, interfaces, inheritance, composition (filled diamond) and aggregation (hollow diamond) in one place. The code behind each one is in [docs/TECHNICAL.md](docs/TECHNICAL.md#6-oop).

## Recommended for you

A rule-based engine (the proposal ruled out machine learning, and honestly, so did our GPU). Every rule is a `RecommendationRule`, so adding one is adding a class.

```text
score(title) = 4 x books you borrowed or reserved by that author     AuthorInterestRule
             + 3 x books you borrowed or reserved on that subject    SubjectInterestRule
             + 2 x loans by your membership category this year       CategoryPopularityRule
             + 1 x loans across the library this year                LibraryPopularityRule
```

> [!TIP]
> Reserve *Crime and Punishment* and "Recommended for you" fills up with the rest of Dostoevsky. Your own choices always rank above what is merely popular.

## Run it

> [!IMPORTANT]
> You need **JDK 17 or newer** and **MySQL 8**. Maven is not needed: the wrapper downloads it.

**1. Create the database** (MySQL Workbench or the `mysql` command line, as `root`):

```sql
CREATE DATABASE IF NOT EXISTS booknest;
CREATE USER IF NOT EXISTS 'booknest'@'localhost' IDENTIFIED BY 'booknest123';
GRANT ALL PRIVILEGES ON booknest.* TO 'booknest'@'localhost';
```

**2. Load the tables and the demo data:** run [`database/01_create_tables.sql`](database/01_create_tables.sql), then [`database/02_seed_data.sql`](database/02_seed_data.sql). The last line says `Seed data loaded`.

**3. Start the app** from the repository folder:

```bash
./mvnw clean javafx:run        # macOS / Linux
.\mvnw.cmd clean javafx:run    # Windows
```

The connection settings are in [`db.properties`](db.properties). The full walkthrough is in [`database/DATABASE_GUIDE.md`](database/DATABASE_GUIDE.md).

<details>
<summary><b>Demo accounts</b></summary>
<br>

| Role | Login | Password | Good for |
|---|---|---|---|
| Librarian | `LIB-01` | `librarian123` | Issue, return, catalogue, acquisitions |
| Administrator | `ADM-01` | `admin123` | Member accounts, reports, fine rules, payroll |
| Member, clean record | `BN-10002` | `member123` | Search, reserve, renew, recommendations |
| Member, owes Rs 600 | `BN-10005` | `member123` | Pay Fine, Report Lost |
| Member, suspended | `BN-10019` | `member123` | Reinstate it as the admin |

Test cards: `4111 1111 1111 1111` is approved, `4000 0000 0000 0002` is refused, `4000 0000 0009 0003` never answers.

</details>

<details>
<summary><b>Demo cheat sheet: all 12 use cases</b></summary>
<br>

| UC | Login → screen | Main path | Extension worth showing |
|---|---|---|---|
| 1 Register Member | LIB-01 → Register Member | Sana Javed, `26I-1234`, Undergraduate, deposit 2000 | Uni ID `23I-0101`: already a member |
| 2 Search Catalogue | Search Catalogue | `design` → Refine → click a title | `Larmen`: closest matches (Larman) |
| 3 Reserve Book | BN-10002 → Reserve Book | `uml` → Select → Confirm | `refactoring`: already on loan to you |
| 4 Issue Book | LIB-01 → Issue Book | `BN-10002` → `ACC-00004`, `ACC-00010` → End issue | `BN-10005`: blocked by unpaid fines |
| 5 Return Book | Return Book | `ACC-00014`: 10 days late, Rs 200 | `ACC-00002`: held for the next member |
| 6 Renew Loan | BN-10002 → Renew Loans | Show my loans → Renew | `BN-10007`: someone reserved it |
| 7 Pay Fine | BN-10005 → Pay Fines | Pay Rs 340 by card | Card ending `0002`: refused |
| 8 Lost / Damaged | BN-10005 → Report Lost / Damaged | `ACC-00028` → Lost → Accept | Librarian verifies the report |
| 9 Manage Catalogue | LIB-01 → Manage Catalogue | Add ISBN `9780132350884`, 2 copies | ISBN `9789300145178`: already there |
| 10 Member Accounts | ADM-01 → Member Accounts | `BN-10019` → Reinstate | `BN-10008` → smaller category: over the limit |
| 11 Acquisition | LIB-01 → Acquisitions | Review requests → order → Confirm | Order #1: partial delivery |
| 12 Reports | ADM-01 → Library Reports | Most borrowed → Generate → Export PDF | Physics, last 3 days: empty report |

</details>

## Tests

```bash
./mvnw test
```

23 JUnit 5 tests: 15 on the domain and the lending and fine policies, 8 on the recommendation engine and the PDF/CSV exporters.

<details>
<summary><b>Project structure</b></summary>

```text
booknest/
├── ui/              30 JavaFX screens and dashboards (no SQL allowed)
├── bl/
│   ├── controller/  one controller per use case
│   ├── domain/      Member, Title, BookCopy, Loan, Charge, ...
│   ├── service/     registers, policies, reports, recommendations
│   ├── external/    PaymentGateway, Notifier and their adapters
│   └── exception/   ValidationException, BusinessRuleException
├── db/
│   ├── dao/         17 DAO interfaces
│   └── mysql/       17 MySQL implementations + DAOFactory
└── payroll/         Employee -> Faculty, Staff, ResearchAssistant
database/            create, seed, drop and test-query scripts
docs/                report, diagrams, screenshots, technical guide
```

</details>

## The diagrams

Before a single line of Java there were five deliverables: a proposal, twelve fully dressed use cases, a domain model with twelve SSDs, and a class diagram with twelve sequence diagrams. The code follows them name for name.

<details>
<summary><b>Use case diagram</b></summary>
<br>
<img src="docs/diagrams/use_case_diagram.png" alt="BookNest use case diagram" width="560">
</details>

<details>
<summary><b>Domain model</b> (17 conceptual classes, 20 associations)</summary>
<br>
<img src="docs/diagrams/domain_model.png" alt="BookNest domain model">
</details>

<details>
<summary><b>Class diagram</b> with GRASP stereotypes</summary>
<br>
<img src="docs/diagrams/class_diagram.png" alt="BookNest class diagram">
</details>

<details>
<summary><b>SSD and SD for Issue Book</b>: black box, then white box</summary>
<br>
<img src="docs/diagrams/ssd04_issue_book.png" alt="System sequence diagram for UC-4 Issue Book" width="520">
<br><br>
<img src="docs/diagrams/sd04_issue_book.png" alt="Sequence diagram SD-04 Issue Book">
</details>

<details>
<summary><b>SD-06 Renew Loan</b>: loop and alt fragments</summary>
<br>
<img src="docs/diagrams/sd06_renew_loan.png" alt="Sequence diagram SD-06 Renew Loan with loop and alt fragments">
</details>

📄 The full report with all 27 diagrams: [docs/BookNest_Project_Report.pdf](docs/BookNest_Project_Report.pdf) · 🔍 Design-to-code walkthrough: [docs/TECHNICAL.md](docs/TECHNICAL.md)

## How this was really built

Full disclosure: **Claude wrote most of the Java.** We did the part that doesn't compile.

| Job | Who |
|---|---|
| Twelve fully dressed use cases, the domain model, 12 SSDs, the class diagram, 12 SDs | Us |
| Typing about 180 Java files | Claude |
| Deciding that `MemberRegistry` is a **Pure Fabrication** | Us |
| Explaining to the TA why it's a Pure Fabrication | Us, sweating |
| Learning that a GRASP **Controller** is not a JavaFX controller | Us, eventually |
| Making "Les Misérables" stop showing up as "Les MisÃ©rables" | Claude |
| Noticing, the day before the viva, that our class diagram's composition has no filled diamond | Claude (thanks, we hate it) |

What we actually walked away with: **Controller, Information Expert, Creator, Pure Fabrication, Low Coupling, High Cohesion, Protected Variations**, six GoF patterns, why an SSD is a black box and an SD is a white box, and the difference between a hollow diamond and a filled one. Claude can write a `for` loop. It can't sit our viva.

## Team

<table>
  <tr>
    <td align="center" width="260"><b>Usman Asmatullah</b><br><sub>25I-0624</sub><br>Circulation: issue, return, reserve, renew, pay, lost &amp; damaged</td>
    <td align="center" width="260"><b>Abdul Zakir</b><br><sub>25I-0563 · <a href="https://github.com/abzakir">@abzakir</a></sub><br>Catalogue &amp; admin: register, search, catalogue, accounts, acquisitions, reports</td>
  </tr>
</table>

<div align="center">
<sub>CS-3004 Software Design &amp; Analysis · Section H · Instructor: Sir Furqan Nasir</sub><br>
<sub>If this README made you smile, a ⭐ makes us smile back.</sub>
</div>
