# BookNest technical guide

> The full design-to-code walkthrough we used for marking. The friendly overview is the [README](../README.md).

CS-3004 Software Design & Analysis, Section H. Usman Asmatullah (25I-0624), Abdul Zakir (25I-0563).

A JavaFX desktop application for a university library, built from our Deliverable 3 use cases,
Deliverable 4 domain model and SSDs, and Deliverable 5 class diagram and sequence diagrams.

- **Java 17+** (tested on JDK 21), **JavaFX 21**, Maven (wrapper included, no install needed)
- **MySQL 8** through **JDBC** (MySQL Connector/J), our own SQL scripts in `database/`
- Three layers in three packages: `booknest.ui` -> `booknest.bl` -> `booknest.db`
- All 12 use cases with their extensions, light and dark theme, payroll module from our H-2 submission
- The two "smart" features promised in our proposal:
  - a rule-based **recommendation engine** for members (objective 6)
  - analytical reports saved as **PDF and CSV**, including **category distribution** and **acquisition
    recommendations**, which are the demand analysis of extra copies and dead stock (objective 7)

![Librarian dashboard](screenshots/librarian_home.png)

---

## 1. Setup and run

1. **Database** - see [`database/DATABASE_GUIDE.md`](../database/DATABASE_GUIDE.md).
   - On the laptop where it is already set up (`C:\Users\ASUS\BookNestDB`) there is nothing to do: the app starts its
     own MySQL server by itself when you log in (`db.server.home` in `db.properties`).
   - On another computer: install MySQL 8, create the `booknest` database and user, run `01_create_tables.sql`
     and `02_seed_data.sql`.
2. **Connection** - `db.properties` in this folder points at `jdbc:mysql://localhost:3306/booknest`
   with user `booknest` / `booknest123`. Change it if your MySQL is different.
3. **Run** (from this `BookNest` folder, in PowerShell or cmd):

   ```
   .\mvnw.cmd clean javafx:run
   ```

   The first run downloads Maven and the libraries (JavaFX, Connector/J, jBCrypt) once. If Maven is installed,
   `mvn clean javafx:run` works too.
4. **IntelliJ IDEA** - File > Open > choose the `BookNest` folder (it is a Maven project). Run the class
   `booknest.ui.Launcher` (or the Maven goal `javafx:run`). Keep the working directory = the `BookNest` folder so
   `db.properties` is found.
5. **Tests** - `.\mvnw.cmd test` runs the 23 JUnit tests of the domain classes, policies, recommendation engine
   and PDF / CSV exporters.

## 2. Login accounts

| Role | User ID | Password | Dashboard |
|---|---|---|---|
| Librarian | `LIB-01` (Ayesha Khan, Counter A) | `librarian123` | Issue, Return, Pay Fine (cash), Lost/Damaged, Register, Search, Catalogue, Acquisitions |
| Librarian | `LIB-02` (Bilal Ahmed, Counter B) | `librarian123` | same |
| Administrator | `ADM-01` (Dr. Sana Malik) | `admin123` | Member Accounts, Reports, Fine & Settings, Payroll, Search |
| Member | `BN-10001` ... `BN-10020` | `member123` | My Library, Search, Reserve, Renew, Pay Fines, Report Lost/Damaged |

Useful seed members: `BN-10002` Fatima (clean account), `BN-10003` Hamza (overdue book), `BN-10004` Zainab
(limit full), `BN-10005` Usman (unpaid Rs 600, blocked), `BN-10006` Ayesha (renewals used), `BN-10007` Bilal
(his book is reserved by others), `BN-10008` Dr. Sara (4 books), `BN-10013` Danish (small fine),
`BN-10014` Nimra (lost book), `BN-10015` Saad (overdue), `BN-10019` Fahad (suspended), `BN-10020` Laiba
(deposit pending). Passwords are stored as BCrypt hashes.

## 3. Architecture

```
booknest
├── ui                 JavaFX only - talks to bl.controller (never imports java.sql or booknest.db)
│   ├── BookNestApp, Launcher, Navigator, Theme, Icons, Ui, Banner, InputCheck
│   ├── Screen (base page), DashboardShell (base window)
│   ├── LoginUI, LibrarianDashboard, AdminDashboard, MemberDashboard, StaffHomeUI, MemberHomeUI
│   └── RegisterMemberUI, SearchCatalogueUI, ReserveBookUI, IssueBookUI, ReturnBookUI, RenewLoanUI,
│       PayFineUI, LossDamageUI, CatalogueUI, MemberAccountUI, AcquisitionUI, ReportUI, PayrollUI, SettingsUI
├── bl                 business logic - no JavaFX, no SQL
│   ├── controller     12 use-case controllers (+ Login, Dashboard, Settings, Payroll)
│   ├── domain         Member, MembershipCategory, Staff, Librarian, LibraryAdministrator, Title, BookCopy, Loan,
│   │                  Reservation, Charge, OverdueFine, ReplacementCharge, Payment, LossDamageReport,
│   │                  AcquisitionOrder, OrderLine, BookSupplier, SearchRecord, LibraryReport + enums + value objects
│   ├── service        MemberRegistry, TitleCatalogue, LoanRegister, ReservationQueue, AccountLedger,
│   │                  AcquisitionRegister, LoanPolicy, FinePolicy (+ strategies), ReportGenerator, AuditTrail,
│   │                  RecommendationEngine (+ 3 RecommendationRules), ReportExporter (CSV / PDF) ...
│   ├── external       Notifier, EmailNotifier, SmsNotifier, PaymentGateway, CardPaymentGateway (simulated)
│   └── exception      ValidationException, BusinessRuleException, DataAccessException
├── db                 persistence only (JDBC)
│   ├── DBConnection   Singleton, reads db.properties
│   ├── DAOFactory     Factory; DBType
│   ├── dao            17 DAO interfaces
│   └── mysql          17 MySQL DAO classes + MySQLDAOFactory
└── payroll            Employee, Faculty, Staff, ResearchAssistant, PayrollMenu (our H-2 Part 3 module)
```

Every request follows: **UI -> Controller -> domain objects + services (registries / policies) -> DAO interface
-> JDBC -> MySQL**. Business rules (limits, fines, eligibility) are Java code in `bl`; the database only stores
data with keys and constraints.

Checks you can run in the demo (all return nothing):

```
Select-String -Path src\main\java\booknest\ui\*.java -Pattern "import java.sql|import booknest.db"
Select-String -Path src\main\java\booknest\bl\domain\*.java -Pattern "import javafx|import java.sql"
```

## 4. Traceability: use case -> SSD event -> UI -> controller -> domain / service -> DAO -> tables

| UC | SSD system event | UI control | Controller method | Domain / service calls (SD message) | DAO | Tables |
|---|---|---|---|---|---|---|
| 1 Register Member | startMemberRegistration() | "Start registration" | RegisterMemberController.startMemberRegistration | MemberRegistry.getCategories (1.2) | CategoryDAO | MEMBERSHIP_CATEGORY |
| | enterApplicantDetails(details, categoryId) | form + "Check details" | enterApplicantDetails | findCategory (2.1), getBorrowingLimit (2.2), getLoanPeriodDays (2.3), findByInstitutionalId (ext 1a) | CategoryDAO, MemberDAO | MEMBER |
| | recordSecurityDeposit(amount) | "Record deposit & register" | recordSecurityDeposit | MemberRegistry.register -> create Member (3.1, 3.1.1), AuditTrail.record (3.2) | MemberDAO.insert, AuditDAO | MEMBER, AUDIT_ENTRY |
| 2 Search Catalogue | searchCatalogue(criteria) | search box + "Search" | SearchCatalogueController.searchCatalogue | TitleCatalogue.search (1.2), Title.copiesHeld / copiesFree (1.2.1-2), logSearch -> create SearchRecord (1.3) | TitleDAO, BookCopyDAO, SearchRecordDAO | TITLE, BOOK_COPY, SEARCH_RECORD |
| | refineSearch(criteria) | subject / sort / free-only + "Refine" | refineSearch | TitleCatalogue.search | TitleDAO | TITLE |
| | selectTitle(titleId) | click a row | selectTitle | findTitle (3.1), Title.earliestReturnDate (3.2) | TitleDAO, BookCopyDAO | TITLE, BOOK_COPY, LOAN |
| 3 Reserve Book | selectTitle(titleId) | "Select title" | ReserveBookController.selectTitle | findTitle (1.2), copiesFree (1.3), queueLengthFor (1.4), earliestReturnDate (1.5), Member.hasLoanOf / reservationsLeft | TitleDAO, ReservationDAO | RESERVATION |
| | confirmReservation() | "Confirm reservation" | confirmReservation | ReservationQueue.enqueue -> create Reservation (2.1), fulfil (2.2), Notifier.notifyCopyReady (2.3) | ReservationDAO, NotificationDAO | RESERVATION, NOTIFICATION |
| 4 Issue Book | enterMembershipId(membershipNo) | "Find member" | IssueBookController.enterMembershipId | findByMembershipNo (1.2), isActive (1.3), remainingLimit (1.4), hasOverdue (1.5) | MemberDAO, LoanDAO, ChargeDAO | MEMBER, LOAN, CHARGE |
| | enterCopyId(accessionNo) loop | "Issue copy" | enterCopyId | findCopy (2.1), isAvailable (2.2), canBorrow (2.3), dueDateFor (2.4), LoanRegister.issue -> create Loan (2.5), markOnLoan (2.6) - one transaction | BookCopyDAO, LoanDAO | LOAN (INSERT), BOOK_COPY (UPDATE) |
| | endIssue() / requestLoanReceipt() | "End issue" / "Loan receipt" | endIssue / requestLoanReceipt | Receipt | - | - |
| 5 Return Book | enterCopyId(accessionNo) loop | "Return copy" (+ condition) | ReturnBookController.enterCopyId | findCopy (1.2), activeLoanFor (1.3), isOverdue (1.4), overdueFineFor (1.5), AccountLedger.raise -> create OverdueFine (1.6), close (1.7), markReturned (1.8), nextFor (1.9) + ReservationQueue.hold (Observer) - one transaction | BookCopyDAO, LoanDAO, ChargeDAO, ReservationDAO | LOAN, BOOK_COPY, CHARGE, RESERVATION |
| | endReturn() / requestReturnReceipt() | "End return" / "Return receipt" | endReturn / requestReturnReceipt | Receipt | - | - |
| 6 Renew Loan | requestCurrentLoans() | "Show my loans" | RenewLoanController.requestCurrentLoans | activeLoansFor (1.2), isOverdue (1.3), canRenew (1.4) | LoanDAO | LOAN |
| | selectLoansToRenew(loanIds) | tick boxes + "Renew selected" | selectLoansToRenew | canRenew (2.1), queueLengthFor (2.2), dueDateFor (2.3), Loan.renew (2.4), save (2.5) | LoanDAO, ReservationDAO | LOAN (UPDATE) |
| 7 Pay Fine | requestOutstandingCharges() | "Show charges" | PayFineController.requestOutstandingCharges | AccountLedger.outstandingFor (1.2), Charge.isOutstanding (1.2.1) | ChargeDAO | CHARGE |
| | selectCharges(chargeIds, amount) | tick boxes + amount + "Confirm selection" | selectCharges | - (validation) | - | - |
| | providePayment(paymentDetails) | method + details + "Pay" | providePayment | PaymentGateway.requestAuthorisation (3.1), AccountLedger.settle -> create Payment (3.2, 3.2.1), Charge.settle (3.2.2) - one transaction | PaymentDAO, ChargeDAO | PAYMENT (INSERT), CHARGE (UPDATE) |
| 8 Lost / Damaged | reportCopy(accessionNo) | "Report copy" | LossDamageController.reportCopy | findCopy (1.2), activeLoanFor (1.3), daysLate (1.4) | BookCopyDAO, LoanDAO | BOOK_COPY, LOAN |
| | stateCondition(kind, damageDetails) | Lost / Damaged + "Work out the charge" | stateCondition | create LossDamageReport (2.1), FinePolicy.replacementChargeFor (2.2) | - | - |
| | acceptCharge() | "Accept the charge" | acceptCharge | AccountLedger.raise (3.1), BookCopy.withdraw (3.2), Loan.close (3.3) | ChargeDAO, BookCopyDAO, LoanDAO, LossDamageReportDAO | CHARGE, BOOK_COPY, LOAN, LOSS_DAMAGE_REPORT |
| | verifyReport(reportId) | "Verify and close case" | verifyReport | LossDamageReport.verify (4.1) | LossDamageReportDAO | LOSS_DAMAGE_REPORT (UPDATE) |
| 9 Manage Catalogue | stateChange(changeType, target) | change combo + target + "Load record" | CatalogueController.stateChange | findTitle (1.2) / findCopy | TitleDAO, BookCopyDAO | TITLE, BOOK_COPY |
| | supplyNewDetails(details) | details form + "Check change" | supplyNewDetails | copiesHeld (2.1), activeLoansForTitle (2.2), queueLengthFor (2.3), findByIsbn (ext 1a) | LoanDAO, ReservationDAO | LOAN, RESERVATION |
| | confirmChange() | "Confirm change" | confirmChange | create Title (3.1), Title.addCopy -> create BookCopy (3.2), withdraw (3.3), save (3.4), AuditTrail.record (3.5) | TitleDAO, BookCopyDAO, AuditDAO | TITLE / BOOK_COPY (INSERT, UPDATE, DELETE), AUDIT_ENTRY |
| 10 Member Accounts | identifyMember(membershipNo) | "Identify member" | MemberAccountController.identifyMember | findByMembershipNo (1.2), AuditTrail.historyOf | MemberDAO, AuditDAO | MEMBER, AUDIT_ENTRY |
| | stateChange(changeType) | change combo + "Select change" | stateChange | - | - | - |
| | supplyNewValue(value, reason) | value + reason + "Check change" | supplyNewValue | activeLoansFor (3.1), reservationsFor (3.2) | LoanDAO, ReservationDAO | LOAN, RESERVATION |
| | confirmChange() | "Confirm change" | confirmChange | setStatus (4.1) / extendExpiry (4.2) / changeCategory (4.3), save (4.4), Notifier.notifyMember (4.5), AuditTrail.record (4.6) | MemberDAO, ChargeDAO, AuditDAO, NotificationDAO | MEMBER (UPDATE), AUDIT_ENTRY, NOTIFICATION |
| 11 Acquisition | reviewAcquisitionRequests() | "Review requests" | AcquisitionController.reviewAcquisitionRequests | AcquisitionRegister.candidateTitles (1.2) | TitleDAO, LoanDAO, ReservationDAO, SearchRecordDAO | TITLE, LOAN, RESERVATION, SEARCH_RECORD |
| | selectTitles(titleIds, copies) | tick + copies + "Work out the cost" | selectTitles | create AcquisitionOrder (2.1), addLine -> create OrderLine (2.2), totalCommitted (2.3) | AcquisitionOrderDAO | ACQUISITION_ORDER |
| | confirmOrder(supplierId) | supplier + "Confirm order" | confirmOrder | save (3.1), BookSupplier.sendOrder (3.2) | AcquisitionOrderDAO | ACQUISITION_ORDER, ORDER_LINE (INSERT) |
| | recordDelivery(orderId, copies) | "Arrived now" + "Record delivery" | recordDelivery | findOrder (4.1), receive (4.2), TitleCatalogue.addCopy -> create BookCopy (4.3), isComplete (4.4) | AcquisitionOrderDAO, BookCopyDAO | ORDER_LINE (UPDATE), BOOK_COPY (INSERT) |
| 12 Reports | selectReport(reportType) | report buttons | ReportController.selectReport | - | - | - |
| | statePeriodAndFilters(from, to, filters) | dates + filters + "Check period" | statePeriodAndFilters | ReportGenerator.countMatching (2.1) | LoanDAO, ChargeDAO | LOAN, CHARGE |
| | confirmRequest() | "Generate report" | confirmRequest | generate (3.1): loansIn (3.1.1), chargesIn (3.1.2), create LibraryReport (3.1.3), getSummary (3.2) | LoanDAO, ChargeDAO, PaymentDAO, ReportDAO | LOAN, CHARGE, PAYMENT, LIBRARY_REPORT (INSERT) |
| | requestExport() | "Export CSV" / "Export PDF" | requestExport() / requestExport(format) | ReportGenerator.export (4.1) -> CsvReportExporter / PdfReportExporter | - | (file in `exports/`) |
| Home (objective 6) | - | "Recommended for you" on My Library | DashboardController.recommendationsForMe | RecommendationEngine.recommendFor -> RecommendationRule.score (x3) -> create Recommendation | LoanDAO, TitleDAO, BookCopyDAO | LOAN, BOOK_COPY, TITLE, MEMBER |

Each controller method has the SD message numbers as comments, e.g. `// SD-04 2.5 (2.5.1 create)`.

## 5. Design patterns

| Pattern | Where | Why |
|---|---|---|
| **GRASP Controller** | the 12 `bl.controller.*Controller` classes | each SSD system event is one public method; it only delegates (no calculations) |
| **GRASP Information Expert** | `ReaderProfile.alreadyHas/booksOnSubject/booksByAuthor/loansByCategory`, `Recommendation.isOnShelf`, `Member.isActive/remainingLimit/hasOverdue/outstandingTotal`, `Title.copiesHeld/copiesFree/earliestReturnDate`, `BookCopy.isAvailable/markOnLoan/markReturned/withdraw`, `Loan.isOverdue/daysLate/renew/close`, `Reservation.fulfil/lapse`, `Charge.isOutstanding/settle`, `AcquisitionOrder.totalCommitted/isComplete/receive`, `OrderLine.outstandingCopies/lineCost`, `Payment.total`, `Receipt` | behaviour sits with the data it needs |
| **GRASP Creator** | `MemberRegistry.register` -> Member, `LoanRegister.issue` -> Loan, `ReservationQueue.enqueue` -> Reservation, `TitleCatalogue.logSearch` -> SearchRecord, `TitleCatalogue.addTitle` -> Title, `Title.addCopy` -> BookCopy, `AccountLedger.raise/settle` -> Charge / Payment, `AcquisitionRegister.newOrder` -> AcquisitionOrder, `AcquisitionOrder.addLine` -> OrderLine, `ReportGenerator.generate` -> LibraryReport, `RecommendationEngine.rank` -> Recommendation | the class that records / contains the object creates it (as the SDs show `<<create>>`) |
| **GRASP Low Coupling** | UI knows only controllers; controllers get services, DAO interfaces, `Notifier`, `PaymentGateway` through constructors (`LibraryContext` wires them) | changing one part does not ripple |
| **GRASP High Cohesion** | `FinePolicy` (only fines), `LoanPolicy` (only lending rules), `AuditTrail` (only records actions), `ReportGenerator` (only report figures), `PdfReportExporter` (only draws the PDF), `RecommendationEngine` (only recommends), `LibrarySettings` (only settings) | one job per class |
| **GRASP Pure Fabrication** | registries, policies, `ReportGenerator`, `RecommendationEngine`, the exporters, `AuditTrail`, all DAOs | not domain concepts, invented to keep the domain clean |
| **GRASP Protected Variations** | `PaymentGateway`, `Notifier`, DAO interfaces + `DAOFactory`, `FineCalculationStrategy`, `RecommendationRule`, `ReportExporter` | stable interfaces around the parts that may change (bank, SMS provider, database vendor, fine rule, recommendation rules, file format) |
| **GoF Singleton** | `DBConnection.getInstance()` (synchronized), also `MySQLDAOFactory`, `LibraryContext` | one connection manager |
| **GoF Factory / Abstract Factory** | `DAOFactory.getDAOFactory(DBType)` -> `MySQLDAOFactory` creates every DAO; `NotifierFactory.create(channel)` | the vendor / channel is chosen in one place |
| **GoF Strategy** | `FinePolicy` + `FineCalculationStrategy` (`PerDayFineStrategy`, `WorkingDayFineStrategy`); the Administrator switches it on "Fine & Settings" (saved in `APP_SETTING`) | the fine rule changes at run time without touching any controller |
| **GoF Strategy** (2) | `RecommendationEngine` + `RecommendationRule` (`AuthorInterestRule`, `SubjectInterestRule`, `CategoryPopularityRule`, `LibraryPopularityRule`) | each rule scores a title its own way; the engine adds the scores, so a new rule is a new class (`AuthorInterestRule` was added this way) |
| **GoF Strategy** (3) | `ReportGenerator.export(report, format)` + `ReportExporter` (`CsvReportExporter`, `PdfReportExporter`) | the chosen format picks the exporter; a new format is a new class |
| **GoF Observer** | `ReservationQueue` (subject) -> `ReservationObserver`s: every `Notifier` and the Librarian dashboard (toast "copy held for ...") | when a returned copy is kept for the next member, both are told |
| **GoF Adapter** | `CardPaymentGateway` adapts `SimulatedCardProcessor.submitCharge(merchant, paisa, ...)` to `PaymentGateway.requestAuthorisation(amount, details)`; `SmsNotifier` adapts `SimulatedSmsApi.sendText(...)` to `Notifier.notify(...)` | third-party APIs with different names fit our interfaces |
| **GoF Template Method** (UI) | `Screen.view()` builds header, SSD strip, banner and calls the abstract `buildContent()` | every page looks the same and shows its SSD events |

## 6. OOP

| Principle | Where |
|---|---|
| Encapsulation | every field is `private` (or `protected` in the payroll classes, as in H-2); setters validate (`Member.setStatus` needs a reason, `Title.setReplacementCost` >= 0, `BookCopy.markOnLoan` checks the state); collections are returned unmodifiable; `OrderLine` constructors are package-private so only `AcquisitionOrder` creates them |
| Inheritance | `Staff` -> `Librarian`, `LibraryAdministrator`; `Charge` -> `OverdueFine`, `ReplacementCharge`; `BookNestException` -> `ValidationException`, `BusinessRuleException`; `Screen` -> 16 pages; `DashboardShell` -> 3 dashboards; `MySQLBaseDAO` -> 17 DAOs; payroll `Employee` -> `Faculty`, `Staff`, `ResearchAssistant`. Constructors call `super(...)` |
| Abstraction | abstract classes `Staff` (`getRole()`), `Charge` (`getReason()`, `getChargeType()`), `Screen`, `DashboardShell`, `DAOFactory`, `Employee`; interfaces `Notifier`, `PaymentGateway`, `FineCalculationStrategy`, `ReservationObserver`, `RecommendationRule`, `ReportExporter`, 17 DAO interfaces |
| Polymorphism (run time) | a `List<Charge>` shows a different `getReason()` per subclass (Pay Fine table); `Staff.getRole()` / `describeDuty()` decide the dashboard; `Notifier` / `PaymentGateway` / DAO implementations used through interfaces; `MySQLChargeDAO` and `MySQLStaffDAO` build the right subclass from a row; `RecommendationRule.score()` (4 rules in one list); `ReportExporter.render()` (CSV or PDF); `Employee.grossSalary()` / `netSalary()` in Payroll |
| Polymorphism (compile time, overloading) | `TitleCatalogue.search(String)` / `search(SearchCriteria)`; `ReturnBookController.enterCopyId(acc)` / `enterCopyId(acc, condition)`; `BookCopy.withdraw()` / `withdraw(LossKind)`; `Reservation.fulfil()` / `fulfil(BookCopy)`; `Charge.settle()` / `settle(Payment)`; `AccountLedger.raise(Charge)` / `raise(fine, loan)` / `raise(amount, kind, loan)` and `settle(charges, amount, ref, method)` / `settle(charges, payment)`; `ReportGenerator.export(report)` / `export(report, format)`; `ReportController.requestExport()` / `requestExport(format)`; `RecommendationEngine.recommendFor(member)` / `recommendFor(member, howMany)` |
| `@Override`, constants, enums | every override is annotated; limits are `static final` (`Reservation.HOLD_DAYS`, `Member.MEMBERSHIP_YEARS`, `LibrarySettings.DEFAULT_*`); statuses are enums (`MemberStatus`, `CopyStatus`, `ReservationStatus`, `PaymentStatus`, ...) |
| Associations -> fields | `1` = single reference (`Loan.member`, `Loan.copy`), `*` = `List` (`Member.loans`, `Title.copies`), composition = `AcquisitionOrder` creates and owns its `OrderLine`s (ON DELETE CASCADE), aggregation = parts passed in (`Member.category`), dependency = parameters only |

## 7. Database: CRUD, transactions, exceptions, validation

- **INSERT**: register member, issue (loan), add title / copies, reservation, payment, charge, order + lines, search record, report, audit, notification.
- **SELECT**: search, loans, charges, reports, dashboards.
- **UPDATE**: return, renew, edit title, move / withdraw copy, suspend / reinstate / category, settle charge, order delivery, settings.
- **DELETE**: cancel a reservation (Reserve Book > My reservations), delete an unused copy (Catalogue), delete a draft order (Acquisitions; ORDER_LINE rows cascade).
- **Transactions** (`TransactionScope` -> `DAOFactory.beginTransaction/commit/rollback` -> `setAutoCommit(false)`): Issue Book, Return Book, Pay Fine, plus Register, Reserve, Catalogue changes, Member Accounts, Lost/Damaged, Acquisition. Any error rolls everything back.
- **PreparedStatement** everywhere (`grep createStatement` finds nothing), try-with-resources on every statement and result set.
- **Exceptions**: DAOs turn `SQLException` into `DataAccessException` with a readable message (duplicate, foreign key, check constraint, "Cannot connect to database"). Controllers throw `ValidationException` (bad input) or `BusinessRuleException` (a rule refused it - the message names the rule). The UI catches everything in `Ui.runSafely` and shows a coloured banner; no stack trace is ever shown.
- **Validation twice**: `ui.InputCheck` marks fields red while typing; `bl.service.Validator` checks again (required fields, ISBN-10/13 check digit, BN-nnnnn, ACC-nnnnn, email, amounts > 0 with 2 decimals, quantities >= 1, sensible dates, card Luhn check, reasons).

## 8. Simulated external services

No money moves and no message leaves the computer.

- **Payment gateway** (`CardPaymentGateway` + `SimulatedCardProcessor`): card `4111 1111 1111 1111` is approved,
  `4000 0000 0000 0002` is refused (UC-7 ext 1b), `4000 0000 0009 0003` gets no reply -> PENDING (ext 1c). Any future
  expiry (e.g. `12/29`) and any 3-digit CVV. Wallet numbers `03xxxxxxxxx`, bank references of 6+ characters.
  Only the authorisation reference is stored, never the card number.
- **Notifications** (`EmailNotifier` / `SmsNotifier`): stored in the `NOTIFICATION` table and shown in the member's
  "Messages from the library".

## 9. Proposal features beyond the 12 use cases

**Recommendation engine (objective 6).** It appears as "Recommended for you" on the member's My Library page. The
proposal says the engine is rule-based on purpose, and the rule is Java code in `RecommendationEngine`:

```
score(title) = 4 x books the member borrowed or reserved by that author   (AuthorInterestRule, up to 3 books)
             + 3 x books the member borrowed or reserved on that subject  (SubjectInterestRule, up to 4 books)
             + 2 x loans by members of the same category this year        (CategoryPopularityRule)
             + 1 x loans across the library this year                     (LibraryPopularityRule)
```

- **Reservations count:** a reservation shows interest like a loan. Reserving *Crime and Punishment* brings the
  other Dostoevsky books to the top.
- **Skipped:** titles the member already borrowed or reserved, reference-only titles, and titles with no copy.
- **Order:** titles with a personal reason (the author or subject rule) come before titles that are only
  popular, so the member's own choices are not pushed out by what everybody borrows. Then the higher score;
  on a tie, a title with a copy on the shelf comes first.
- **Reasons:** each suggestion shows its two strongest reasons.
- **New members:** a member with no loans or reservations gets what their category reads most (cold start).
- **Data:** two new `LoanDAO` queries, `findTitleIdsBorrowedBy` and `countLoansByTitleForCategory`.

**Reports (objective 7).** UC-12 now has 7 reports and two export formats:

- **Category distribution:** members, borrowers, loans and share per membership category.
- **Acquisition recommendations:** the proposal's demand analysis.
  - Buy more copies when members are waiting or a title had 3+ loans per copy in the period.
  - Dead stock: no loans in the period, with how many copies to withdraw.
- **Export PDF:** `PdfReportExporter` writes the PDF in plain Java (built-in Helvetica fonts, no library). It is an
  A4 landscape page with a bar chart, a table whose header repeats on every page, the total line and "Page x of y".
- **Export CSV:** unchanged, as SD-12 shows.

![Recommended for you](screenshots/member_recommendations.png)

## 10. Classes beyond Deliverable 5 (and why)

| Class | Why it was needed |
|---|---|
| enums `MemberStatus`, `CopyStatus`, `ReservationStatus`, `PaymentStatus`, `PaymentMethod`, `ChargeType`, `LossKind`, `OrderStatus`, `ReportType`, `CatalogueChange`, `AccountChange` | statuses and change types as enums instead of free strings |
| `ApplicantDetails`, `TitleDetails`, `SearchCriteria`, `PaymentDetails`, `ReportPeriod` | the `details`, `criteria`, `paymentDetails`, `period` parameters of the SSD events |
| `Receipt`, `Notification`, `Document`, `AuditTrail.Entry` | loanReceipt / returnReceipt / paymentReceipt, stored messages, reportDocument, audit entries (`entries : List<Entry>` in D5) |
| `FineCalculationStrategy`, `PerDayFineStrategy`, `WorkingDayFineStrategy` | GoF Strategy |
| `ReservationObserver` | GoF Observer |
| `NotifierFactory`, `SimulatedSmsApi`, `SimulatedCardProcessor`, `GatewayTimeoutException` | GoF Factory and the adaptees of the two Adapters; no-reply case of the gateway |
| `DBConnection`, `DBType`, `DAOFactory`, `MySQLDAOFactory`, 17 DAO interfaces + 17 MySQL DAOs, `MySQLBaseDAO`, `Rows` | the persistence layer |
| `LocalDatabaseServer` | starts the laptop's own MySQL server when nothing answers, so the app always connects |
| `LibraryContext`, `Session`, `TransactionScope`, `LibrarySettings`, `Validator`, `PasswordHasher`, `AuthService` | wiring of shared services, logged-in user, transactions, APP_SETTING access, validation, BCrypt, login |
| `LoginController`, `DashboardController`, `SettingsController`, `PayrollController` | login / dashboards (not use cases), the Strategy switch, the payroll screen |
| `booknest.payroll.*` | the payroll module from our H-2 submission (Part 3) |
| `RecommendationEngine`, `RecommendationRule`, `AuthorInterestRule`, `SubjectInterestRule`, `CategoryPopularityRule`, `LibraryPopularityRule`, `ReaderProfile`, `Recommendation` | proposal objective 6: the rule-based recommendation engine (GoF Strategy) |
| `ReportExporter`, `CsvReportExporter`, `PdfReportExporter`, `ExportFormat` | proposal objective 7: save reports as CSV and PDF (GoF Strategy) |

## 11. Where the code follows the SD rather than the class diagram (or extends it)

The rule was "if the use case text and the sequence diagram disagree, follow the sequence diagram":

- **AcquisitionOrder** uses `totalCommitted()` from the class diagram (the build prompt called it `total()`).
- **AccountLedger.settle**: SD-07 calls `settle(selectedCharges, amount, ref)` and the class diagram has
  `settle(charges, payment)`. Both exist: the first creates the Payment and calls the second.
- **SD-08 3.1 `raise(amount, kind)`** is `raise(amount, kind, loan)` - the loan tells the charge whose account it is.
- **Controllers with an extra collaborator** where the SD has a lifeline that the controller box in the class diagram
  omits: `IssueBookController.catalogue` (SD-04 findCopy), `ReturnBookController.catalogue/queue` (SD-05),
  `RenewLoanController.queue` (SD-06 2.2), `LossDamageController.catalogue` (SD-08), `CatalogueController.loans/queue`
  (SD-09 2.2-2.3), `MemberAccountController.loans/queue` (SD-10 3.1-3.2).
- **UC-9 change types**: SD-09 has AddTitle / AddCopy / WithdrawCopy; the use case text adds "correct details" and
  "move a copy", and the rubric asks for full CRUD, so EditTitle, MoveCopy and DeleteCopy were added.
- **UC-10 change types**: SD-10 has Suspend-or-Reinstate / ExtendMembership / ChangeCategory; the use case text adds
  "settle a disputed charge" (WaiveCharge), and UC-1 ext 1c needs ConfirmDeposit.
- **MembershipCategory** has `maxRenewals` and `maxReservations` (the renewal and reservation limits the use cases use).
- The proposal planned PL/SQL triggers in Oracle; the build prompt moved the rules into Java (`LoanPolicy`,
  `FinePolicy`) and the database to MySQL. Oracle is still possible through `DAOFactory`.
- **UC-12** has two more report types than SD-12 (Category distribution, Acquisition recommendations) and an
  overload `requestExport(format)` for PDF; `requestExport()` still writes the CSV exactly as SD-12 4.1 shows.
