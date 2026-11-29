# The 7 graded scenarios (condensed from Sujet1.pdf)

Dates are in 2027. Notice-period checks are relative to the day of the test, so tests use a fixed `Clock`.
Team **Support**: min staff 4, 5 employees. Holidays: 25 Jul (Fête de la République), 13 Aug (Fête de la Femme).

| Person | Role | Paid balance | Seniority |
|---|---|---|---|
| Omar | HR | n/a | n/a |
| Nadia | Manager | 18 | 8 y |
| Léa | Employee | 10 | 2 y |
| Karim | Employee | 20 | 6 y |
| Sonia | Employee | 12 | 3 y |
| Paul | Employee | 5 | 1 y |

Approved paid leave in Aug 2026: Karim 10-14 Aug, Paul 17-21 Aug (they make rotation = 0 for August 2027).

## 1. Entities
- Create team, Omar's HR account, 5 employees, the two holidays, the two 2026 leaves.
- Edit Léa's balance then restore 10; delete a holiday added by mistake.
- Log in with each role; as Léa, open a manager/HR screen directly.
- [x] create/update/delete recorded  [x] each role sees only its screens  [x] no readable password in DB

## 2. Create and validate
- Léa: paid leave Mon 9 - Fri 13 Aug. Karim: paid leave Fri 6 - Tue 10 Aug, checks duration, cancels. Nadia approves Léa.
- [ ] Léa = 4 days (13th is a holiday)  [ ] Karim = 3 days  [ ] Nadia gets a mail on arrival
- [ ] Léa gets a mail on decision  [ ] Léa balance 10 -> 6  [ ] cancelled request deducts nothing

## 3. Conflicts
- Paul (5 days) asks Mon 9 - Fri 20 Aug (9 days). Léa asks Thu 12 - Mon 16 Aug.
- Karim asks Mon 26 - Fri 30 Jul, Nadia approves; Sonia then asks Wed 28 Jul - Mon 2 Aug.
- [ ] Paul refused: 5 available, 9 requested  [ ] Léa refused: overlaps her 9-13 Aug request
- [ ] Nadia alerted for 28, 29, 30 Jul (3 present of 4 required), NOT for 2 Aug
- [ ] Nadia confirms, Sonia's request (4 days) approved

## 4. Business rules
- Léa: paid leave starting in 3 days. Paul: sick Mon 5 - Wed 7 Jul (already started), first without proof, then with proof reference.
- Nadia: paid leave Mon 20 Sep, tries to approve it herself. Karim: birth leave Mon 6 Sep without then with proof.
  Léa: bereavement Tue 7 Sep without then with proof.
- [ ] Léa refused (7-day notice)  [ ] Paul sick refused without proof, accepted with proof, no notice, balance stays 5
- [ ] colleagues see "absent" only; reason visible to team manager and HR only  [ ] Nadia cannot self-approve; Omar does
- [ ] birth and bereavement refused without proof, accepted with proof, no balance change
- [ ] proof reference visible only to team manager and HR

## 5. Optimization
- Paul, Karim, Léa, Sonia (in this order) each ask paid leave Mon 16 - Fri 20 Aug (5 days). Nadia runs the optimization, then validates.
- Scores: Sonia 5*1+3 = 8, Léa 5*1+2 = 7, Karim 6 (rotation 0, seniority 6), Paul 1 (rotation 0, seniority 1).
- [ ] only Sonia granted (value 8*5 = 40)  [ ] Léa, Karim, Paul refused  [ ] min staff never violated
- [ ] app shows the first-come-first-served comparison: only Paul granted (value 1*5 = 5)

## 6. Calendar and statistics
- Team calendar July + August; dashboards for July.
- [ ] each absence shows employee, dates, type, status  [ ] holidays highlighted
- [ ] July: 8 paid days (Karim 5, Sonia 3), 3 sick days (Paul), absence rate 10% (11 days / (5 x 22 working days))
- [ ] balances: Karim 15, Léa 6

## 7. Update and re-optimize
- Léa cancels her approved 9-13 Aug leave. Karim asks Mon 23 - Fri 27 Aug; Nadia re-runs the optimization on that week.
- [ ] Léa balance back to 10, status CANCELLED, gone from the active calendar, Nadia gets a mail
- [ ] plan recalculated for 23-27 Aug, Karim's request granted (no conflict), calendar updated
