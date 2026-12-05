-- =====================================================================
-- BookNest - 04_test_queries.sql
-- Run these in MySQL Workbench during the demo to show the rows before and
-- after each use case (select one query and press Ctrl+Enter).
-- =====================================================================
USE booknest;

-- ---------------------------------------------------------------- overview
SHOW TABLES;                                                        -- 18 tables
SELECT 'MEMBER' AS tbl, COUNT(*) AS rows_ FROM MEMBER
UNION ALL SELECT 'TITLE', COUNT(*) FROM TITLE
UNION ALL SELECT 'BOOK_COPY', COUNT(*) FROM BOOK_COPY
UNION ALL SELECT 'LOAN', COUNT(*) FROM LOAN
UNION ALL SELECT 'RESERVATION', COUNT(*) FROM RESERVATION
UNION ALL SELECT 'CHARGE', COUNT(*) FROM CHARGE
UNION ALL SELECT 'PAYMENT', COUNT(*) FROM PAYMENT;

-- ---------------------------------------------------------------- UC-1 Register Member (INSERT)
SELECT membership_no, full_name, institutional_id, status, deposit_paid, registered_on, expiry_date, registered_by
FROM MEMBER ORDER BY membership_no DESC LIMIT 5;

-- ---------------------------------------------------------------- UC-2 Search Catalogue (SELECT + demand log INSERT)
SELECT t.title_id, t.name, t.author,
       SUM(bc.status IN ('AVAILABLE', 'ON_LOAN', 'ON_HOLD')) AS copies_held,
       SUM(bc.status = 'AVAILABLE') AS copies_free
FROM TITLE t JOIN BOOK_COPY bc ON bc.title_id = t.title_id
WHERE t.name LIKE '%uml%' OR t.author LIKE '%uml%'
GROUP BY t.title_id, t.name, t.author;
SELECT * FROM SEARCH_RECORD ORDER BY record_id DESC LIMIT 5;

-- ---------------------------------------------------------------- UC-3 Reserve Book (INSERT / DELETE on cancel)
SELECT r.reservation_id, r.membership_no, t.name, r.queue_position, r.status, r.hold_expiry_date, r.held_copy
FROM RESERVATION r JOIN TITLE t ON t.title_id = r.title_id
ORDER BY r.title_id, r.status, r.queue_position;

-- ---------------------------------------------------------------- UC-4 Issue Book (INSERT loan + UPDATE copy)
SELECT l.loan_id, l.membership_no, l.accession_no, l.issued_by, l.issued_on, l.due_date, bc.status
FROM LOAN l JOIN BOOK_COPY bc ON bc.accession_no = l.accession_no
WHERE l.returned_on IS NULL ORDER BY l.loan_id DESC LIMIT 8;

-- the member's state before issuing (BN-10002 = Fatima Noor)
SELECT m.membership_no, m.full_name, m.status, c.borrowing_limit,
       (SELECT COUNT(*) FROM LOAN l WHERE l.membership_no = m.membership_no AND l.returned_on IS NULL) AS on_loan,
       (SELECT COALESCE(SUM(amount), 0) FROM CHARGE ch WHERE ch.membership_no = m.membership_no AND ch.settled = FALSE) AS unpaid
FROM MEMBER m JOIN MEMBERSHIP_CATEGORY c ON c.category_id = m.category_id
WHERE m.membership_no IN ('BN-10002', 'BN-10003', 'BN-10004', 'BN-10005');

-- ---------------------------------------------------------------- UC-5 Return Book (UPDATE loan + copy, INSERT fine)
SELECT l.loan_id, l.membership_no, l.accession_no, l.due_date, l.returned_on,
       DATEDIFF(COALESCE(l.returned_on, CURDATE()), l.due_date) AS days_late, bc.status
FROM LOAN l JOIN BOOK_COPY bc ON bc.accession_no = l.accession_no
WHERE l.accession_no IN ('ACC-00014', 'ACC-00026', 'ACC-00001');
SELECT * FROM CHARGE ORDER BY charge_id DESC LIMIT 5;

-- ---------------------------------------------------------------- UC-6 Renew Loan (UPDATE due_date, renewal_count)
SELECT loan_id, membership_no, accession_no, due_date, renewal_count
FROM LOAN WHERE membership_no IN ('BN-10002', 'BN-10006', 'BN-10007') AND returned_on IS NULL;

-- ---------------------------------------------------------------- UC-7 Pay Fine (INSERT payment, UPDATE charges)
SELECT charge_id, membership_no, charge_type, amount, settled, payment_id FROM CHARGE
WHERE membership_no IN ('BN-10005', 'BN-10013') ORDER BY charge_id;
SELECT * FROM PAYMENT ORDER BY payment_id DESC LIMIT 5;

-- ---------------------------------------------------------------- UC-8 Report Lost or Damaged Book
SELECT r.report_id, r.accession_no, r.membership_no, r.kind, r.reported_on, r.verified, bc.status
FROM LOSS_DAMAGE_REPORT r JOIN BOOK_COPY bc ON bc.accession_no = r.accession_no;

-- ---------------------------------------------------------------- UC-9 Manage Book Catalogue (INSERT / UPDATE / DELETE)
SELECT * FROM TITLE ORDER BY title_id DESC LIMIT 3;
SELECT * FROM BOOK_COPY ORDER BY accession_no DESC LIMIT 5;

-- ---------------------------------------------------------------- UC-10 Manage Member Accounts (UPDATE + audit)
SELECT membership_no, full_name, category_id, status, expiry_date, deposit_paid
FROM MEMBER WHERE membership_no IN ('BN-10019', 'BN-10020');
SELECT * FROM AUDIT_ENTRY ORDER BY entry_id DESC LIMIT 8;
SELECT * FROM NOTIFICATION ORDER BY notification_id DESC LIMIT 8;

-- ---------------------------------------------------------------- UC-11 Process Book Acquisition (INSERT / UPDATE / DELETE draft)
SELECT o.order_id, o.status, s.name AS supplier, o.placed_on,
       ol.title_id, ol.copies_ordered, ol.copies_received, ol.estimated_price
FROM ACQUISITION_ORDER o LEFT JOIN BOOK_SUPPLIER s ON s.supplier_id = o.supplier_id
LEFT JOIN ORDER_LINE ol ON ol.order_id = o.order_id
ORDER BY o.order_id, ol.title_id;

-- ---------------------------------------------------------------- UC-12 Generate Library Reports
SELECT * FROM LIBRARY_REPORT ORDER BY report_id DESC LIMIT 5;
SELECT * FROM APP_SETTING;
