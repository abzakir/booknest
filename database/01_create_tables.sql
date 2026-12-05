-- =====================================================================
-- BookNest - Library Resource Management System
-- 01_create_tables.sql  (MySQL 8.0.16 or newer, InnoDB)
-- CS-3004 Software Design & Analysis - Usman Asmatullah (25I-0624), Abdul Zakir (25I-0563)
--
-- DDL for the 18 tables. Parents are created before children.
-- Business rules (limits, fines, eligibility) live in the Java business layer;
-- these keys and CHECK constraints are only safeguards.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS booknest;
USE booknest;

-- Stores domain class: MembershipCategory
CREATE TABLE MEMBERSHIP_CATEGORY (
    category_id       INT AUTO_INCREMENT PRIMARY KEY,
    name              VARCHAR(40)   NOT NULL,
    borrowing_limit   INT           NOT NULL,
    loan_period_days  INT           NOT NULL,
    deposit_amount    DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    max_renewals      INT           NOT NULL,
    max_reservations  INT           NOT NULL,
    CONSTRAINT uq_category_name   UNIQUE (name),
    CONSTRAINT ck_category_limit  CHECK (borrowing_limit > 0),
    CONSTRAINT ck_category_period CHECK (loan_period_days > 0),
    CONSTRAINT ck_category_renew  CHECK (max_renewals > 0),
    CONSTRAINT ck_category_resv   CHECK (max_reservations > 0),
    CONSTRAINT ck_category_dep    CHECK (deposit_amount >= 0)
) ENGINE = InnoDB;

-- Stores domain classes: Staff (abstract), Librarian, LibraryAdministrator
-- (single table for the hierarchy; role decides the subclass)
CREATE TABLE STAFF (
    staff_id         VARCHAR(10)  PRIMARY KEY,
    full_name        VARCHAR(80)  NOT NULL,
    email            VARCHAR(100) NOT NULL,
    role             VARCHAR(10)  NOT NULL,
    counter_desk     VARCHAR(20)  NULL,
    authority_level  VARCHAR(20)  NULL,
    password_hash    VARCHAR(100) NOT NULL,
    is_active        BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_staff_email UNIQUE (email),
    CONSTRAINT ck_staff_role  CHECK (role IN ('LIBRARIAN', 'ADMIN'))
) ENGINE = InnoDB;

-- Stores domain class: Member
CREATE TABLE MEMBER (
    membership_no     VARCHAR(12)  PRIMARY KEY,
    category_id       INT          NOT NULL,
    full_name         VARCHAR(80)  NOT NULL,
    institutional_id  VARCHAR(20)  NOT NULL,
    email             VARCHAR(100) NOT NULL,
    status            VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    registered_on     DATE         NOT NULL,
    expiry_date       DATE         NOT NULL,
    registered_by     VARCHAR(10)  NULL,
    deposit_paid      BOOLEAN      NOT NULL DEFAULT FALSE,
    password_hash     VARCHAR(100) NOT NULL,
    CONSTRAINT uq_member_instid  UNIQUE (institutional_id),
    CONSTRAINT ck_member_status  CHECK (status IN ('ACTIVE', 'SUSPENDED', 'EXPIRED', 'DEPOSIT_PENDING')),
    CONSTRAINT ck_member_expiry  CHECK (expiry_date >= registered_on),
    CONSTRAINT fk_member_category FOREIGN KEY (category_id) REFERENCES MEMBERSHIP_CATEGORY (category_id),
    CONSTRAINT fk_member_staff    FOREIGN KEY (registered_by) REFERENCES STAFF (staff_id)
) ENGINE = InnoDB;

-- Stores domain class: Title
CREATE TABLE TITLE (
    title_id          INT AUTO_INCREMENT PRIMARY KEY,
    isbn              VARCHAR(13)   NOT NULL,
    name              VARCHAR(200)  NOT NULL,
    author            VARCHAR(120)  NOT NULL,
    subject           VARCHAR(60)   NOT NULL,
    course_code       VARCHAR(10)   NULL,
    publication_year  INT           NULL,
    replacement_cost  DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    reference_only    BOOLEAN       NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_title_isbn  UNIQUE (isbn),
    CONSTRAINT ck_title_cost  CHECK (replacement_cost >= 0),
    CONSTRAINT ck_title_year  CHECK (publication_year IS NULL OR publication_year BETWEEN 1450 AND 2100)
) ENGINE = InnoDB;

-- Stores domain class: BookCopy
CREATE TABLE BOOK_COPY (
    accession_no    VARCHAR(15) PRIMARY KEY,
    title_id        INT         NOT NULL,
    shelf_location  VARCHAR(20) NOT NULL,
    status          VARCHAR(10) NOT NULL DEFAULT 'AVAILABLE',
    copy_condition  VARCHAR(20) NOT NULL DEFAULT 'GOOD',
    acquired_on     DATE        NOT NULL,
    CONSTRAINT ck_copy_status CHECK (status IN ('AVAILABLE', 'ON_LOAN', 'ON_HOLD', 'WITHDRAWN', 'LOST', 'DAMAGED')),
    CONSTRAINT fk_copy_title  FOREIGN KEY (title_id) REFERENCES TITLE (title_id)
) ENGINE = InnoDB;

-- Stores domain class: Loan
CREATE TABLE LOAN (
    loan_id         INT AUTO_INCREMENT PRIMARY KEY,
    membership_no   VARCHAR(12) NOT NULL,
    accession_no    VARCHAR(15) NOT NULL,
    issued_by       VARCHAR(10) NULL,
    issued_on       DATE        NOT NULL,
    due_date        DATE        NOT NULL,
    returned_on     DATE        NULL,          -- NULL = the copy is still out
    renewal_count   INT         NOT NULL DEFAULT 0,
    CONSTRAINT ck_loan_dates   CHECK (due_date >= issued_on),
    CONSTRAINT ck_loan_renew   CHECK (renewal_count >= 0),
    CONSTRAINT fk_loan_member  FOREIGN KEY (membership_no) REFERENCES MEMBER (membership_no),
    CONSTRAINT fk_loan_copy    FOREIGN KEY (accession_no) REFERENCES BOOK_COPY (accession_no),
    CONSTRAINT fk_loan_staff   FOREIGN KEY (issued_by) REFERENCES STAFF (staff_id)
) ENGINE = InnoDB;

-- Stores domain class: Reservation
CREATE TABLE RESERVATION (
    reservation_id    INT AUTO_INCREMENT PRIMARY KEY,
    membership_no     VARCHAR(12) NOT NULL,
    title_id          INT         NOT NULL,
    placed_on         DATE        NOT NULL,
    queue_position    INT         NOT NULL,
    status            VARCHAR(10) NOT NULL DEFAULT 'WAITING',
    hold_expiry_date  DATE        NULL,
    held_copy         VARCHAR(15) NULL,
    CONSTRAINT ck_resv_status   CHECK (status IN ('WAITING', 'READY', 'FULFILLED', 'LAPSED', 'CANCELLED')),
    CONSTRAINT ck_resv_position CHECK (queue_position > 0),
    CONSTRAINT fk_resv_member   FOREIGN KEY (membership_no) REFERENCES MEMBER (membership_no),
    CONSTRAINT fk_resv_title    FOREIGN KEY (title_id) REFERENCES TITLE (title_id),
    CONSTRAINT fk_resv_copy     FOREIGN KEY (held_copy) REFERENCES BOOK_COPY (accession_no)
) ENGINE = InnoDB;

-- Stores domain class: Payment
CREATE TABLE PAYMENT (
    payment_id         INT AUTO_INCREMENT PRIMARY KEY,
    membership_no      VARCHAR(12)   NOT NULL,
    amount             DECIMAL(10,2) NOT NULL,
    paid_on            DATETIME      NOT NULL,
    method             VARCHAR(10)   NOT NULL,
    authorisation_ref  VARCHAR(40)   NULL,
    status             VARCHAR(10)   NOT NULL,
    CONSTRAINT ck_pay_method  CHECK (method IN ('CARD', 'WALLET', 'BANK', 'CASH')),
    CONSTRAINT ck_pay_status  CHECK (status IN ('APPROVED', 'PENDING', 'FAILED')),
    CONSTRAINT ck_pay_amount  CHECK (amount > 0),
    CONSTRAINT fk_pay_member  FOREIGN KEY (membership_no) REFERENCES MEMBER (membership_no)
) ENGINE = InnoDB;

-- Stores domain classes: Charge (abstract), OverdueFine, ReplacementCharge
-- (one table for the Charge hierarchy; charge_type decides the subclass)
CREATE TABLE CHARGE (
    charge_id       INT AUTO_INCREMENT PRIMARY KEY,
    membership_no   VARCHAR(12)   NOT NULL,
    loan_id         INT           NULL,
    charge_type     VARCHAR(12)   NOT NULL,
    amount          DECIMAL(10,2) NOT NULL,
    raised_on       DATE          NOT NULL,
    settled         BOOLEAN       NOT NULL DEFAULT FALSE,
    payment_id      INT           NULL,       -- NULL with settled = TRUE means waived
    days_late       INT           NULL,       -- OverdueFine only
    daily_rate      DECIMAL(10,2) NULL,       -- OverdueFine only
    copy_condition  VARCHAR(20)   NULL,       -- ReplacementCharge only
    assessed_by     VARCHAR(10)   NULL,       -- ReplacementCharge only
    CONSTRAINT ck_charge_type    CHECK (charge_type IN ('OVERDUE', 'REPLACEMENT')),
    CONSTRAINT ck_charge_amount  CHECK (amount >= 0),
    CONSTRAINT fk_charge_member  FOREIGN KEY (membership_no) REFERENCES MEMBER (membership_no),
    CONSTRAINT fk_charge_loan    FOREIGN KEY (loan_id) REFERENCES LOAN (loan_id),
    CONSTRAINT fk_charge_payment FOREIGN KEY (payment_id) REFERENCES PAYMENT (payment_id),
    CONSTRAINT fk_charge_staff   FOREIGN KEY (assessed_by) REFERENCES STAFF (staff_id)
) ENGINE = InnoDB;

-- Stores domain class: LossDamageReport
CREATE TABLE LOSS_DAMAGE_REPORT (
    report_id       INT AUTO_INCREMENT PRIMARY KEY,
    accession_no    VARCHAR(15)  NOT NULL,
    membership_no   VARCHAR(12)  NOT NULL,
    kind            VARCHAR(10)  NOT NULL,
    damage_details  VARCHAR(255) NULL,
    reported_on     DATE         NOT NULL,
    verified        BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT ck_ldr_kind    CHECK (kind IN ('LOST', 'DAMAGED')),
    CONSTRAINT fk_ldr_copy    FOREIGN KEY (accession_no) REFERENCES BOOK_COPY (accession_no),
    CONSTRAINT fk_ldr_member  FOREIGN KEY (membership_no) REFERENCES MEMBER (membership_no)
) ENGINE = InnoDB;

-- Stores domain class: BookSupplier
CREATE TABLE BOOK_SUPPLIER (
    supplier_id  INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    contact      VARCHAR(120) NULL,
    CONSTRAINT uq_supplier_name UNIQUE (name)
) ENGINE = InnoDB;

-- Stores domain class: AcquisitionOrder
CREATE TABLE ACQUISITION_ORDER (
    order_id     INT AUTO_INCREMENT PRIMARY KEY,
    supplier_id  INT         NULL,          -- chosen when the draft is confirmed
    placed_by    VARCHAR(10) NOT NULL,
    placed_on    DATE        NOT NULL,
    status       VARCHAR(10) NOT NULL DEFAULT 'DRAFT',
    CONSTRAINT ck_order_status   CHECK (status IN ('DRAFT', 'PLACED', 'PARTIAL', 'COMPLETE', 'CANCELLED')),
    CONSTRAINT fk_order_supplier FOREIGN KEY (supplier_id) REFERENCES BOOK_SUPPLIER (supplier_id),
    CONSTRAINT fk_order_staff    FOREIGN KEY (placed_by) REFERENCES STAFF (staff_id)
) ENGINE = InnoDB;

-- Stores domain class: OrderLine (part of AcquisitionOrder - composition, so ON DELETE CASCADE)
CREATE TABLE ORDER_LINE (
    order_id         INT           NOT NULL,
    title_id         INT           NOT NULL,
    copies_ordered   INT           NOT NULL,
    copies_received  INT           NOT NULL DEFAULT 0,
    estimated_price  DECIMAL(10,2) NOT NULL,
    invoiced_price   DECIMAL(10,2) NULL,
    PRIMARY KEY (order_id, title_id),
    CONSTRAINT ck_line_ordered  CHECK (copies_ordered >= 1),
    CONSTRAINT ck_line_received CHECK (copies_received >= 0 AND copies_received <= copies_ordered),
    CONSTRAINT ck_line_price    CHECK (estimated_price >= 0),
    CONSTRAINT fk_line_order    FOREIGN KEY (order_id) REFERENCES ACQUISITION_ORDER (order_id) ON DELETE CASCADE,
    CONSTRAINT fk_line_title    FOREIGN KEY (title_id) REFERENCES TITLE (title_id)
) ENGINE = InnoDB;

-- Stores domain class: SearchRecord (the demand log)
CREATE TABLE SEARCH_RECORD (
    record_id      INT AUTO_INCREMENT PRIMARY KEY,
    membership_no  VARCHAR(12)  NULL,         -- NULL for a search made without logging in
    search_terms   VARCHAR(200) NOT NULL,
    result_count   INT          NOT NULL,
    searched_on    DATETIME     NOT NULL,
    CONSTRAINT fk_search_member FOREIGN KEY (membership_no) REFERENCES MEMBER (membership_no)
) ENGINE = InnoDB;

-- Stores domain class: LibraryReport
CREATE TABLE LIBRARY_REPORT (
    report_id     INT AUTO_INCREMENT PRIMARY KEY,
    report_type   VARCHAR(30) NOT NULL,
    period_from   DATE        NOT NULL,
    period_to     DATE        NOT NULL,
    generated_on  DATETIME    NOT NULL,
    generated_by  VARCHAR(10) NOT NULL,
    CONSTRAINT ck_report_period CHECK (period_to >= period_from),
    CONSTRAINT fk_report_staff  FOREIGN KEY (generated_by) REFERENCES STAFF (staff_id)
) ENGINE = InnoDB;

-- Stores AuditTrail.Entry (who did what, to which record, and when)
CREATE TABLE AUDIT_ENTRY (
    entry_id   INT AUTO_INCREMENT PRIMARY KEY,
    staff_id   VARCHAR(10)  NULL,             -- NULL when a member did it (e.g. a renewal)
    action     VARCHAR(40)  NOT NULL,
    target     VARCHAR(200) NOT NULL,
    logged_at  DATETIME     NOT NULL,
    CONSTRAINT fk_audit_staff FOREIGN KEY (staff_id) REFERENCES STAFF (staff_id)
) ENGINE = InnoDB;

-- Stores domain class: Notification (simulated email / SMS / app messages)
CREATE TABLE NOTIFICATION (
    notification_id  INT AUTO_INCREMENT PRIMARY KEY,
    membership_no    VARCHAR(12)  NOT NULL,
    channel          VARCHAR(5)   NOT NULL,
    message          VARCHAR(500) NOT NULL,
    sent_at          DATETIME     NOT NULL,
    CONSTRAINT ck_notif_channel CHECK (channel IN ('EMAIL', 'SMS', 'APP')),
    CONSTRAINT fk_notif_member  FOREIGN KEY (membership_no) REFERENCES MEMBER (membership_no)
) ENGINE = InnoDB;

-- Stores the settings the Administrator can change (fine strategy, limits, budget)
CREATE TABLE APP_SETTING (
    setting_key    VARCHAR(40)  PRIMARY KEY,
    setting_value  VARCHAR(100) NOT NULL
) ENGINE = InnoDB;

-- Indexes for the catalogue search (UC-2: first page in about 2 seconds) and circulation
CREATE INDEX ix_title_name     ON TITLE (name);
CREATE INDEX ix_title_author   ON TITLE (author);
CREATE INDEX ix_title_subject  ON TITLE (subject);
CREATE INDEX ix_loan_open      ON LOAN (accession_no, returned_on);
CREATE INDEX ix_loan_member    ON LOAN (membership_no, returned_on);
CREATE INDEX ix_resv_queue     ON RESERVATION (title_id, status, queue_position);
CREATE INDEX ix_charge_member  ON CHARGE (membership_no, settled);
