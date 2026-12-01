# Static Testing Report - Code Review (Jira-ready)

Static testing technique: **formal code review** of the whole
`src/com/marvelhotel` code base against the checklist below. No code was
executed for this report; findings come from reading the source.

Review session: single reviewer, checklist-based, ~26 classes.
Copy each finding into Jira as an issue of type **Bug** or **Task**
(labels suggested in the last column). Statuses reflect this code drop.

## Review checklist applied

1. Naming, package structure, single responsibility per class
2. Correct use of OOP: inheritance, polymorphism, encapsulation
3. Exception handling: no swallowed exceptions, checked vs unchecked
4. Resource handling: connections, statements and files always closed
5. Collections: right type for the job, no concurrent-modification hazards
6. Security: password storage, SQL injection, token handling
7. Persistence: data integrity on save (transactions / atomicity)
8. Input validation consistency between console, API and services

## Findings

| Jira key | Severity | Status | Finding | File | Label |
|----------|----------|--------|---------|------|-------|
| MH-CR-001 | Medium | Fixed | Plain-text password risk: passwords now stored as PBKDF2 hash with per-user salt; constant-time comparison on verify | `service/AuthService.java` | security |
| MH-CR-002 | Medium | Fixed | SQL injection risk removed: all JDBC access uses PreparedStatement with bound parameters, no string-concatenated SQL | `storage/SQLiteStorage.java` | security |
| MH-CR-003 | High | Fixed | Partial-save corruption: multi-row saves now run inside a transaction with rollback on failure | `storage/SQLiteStorage.java` | reliability |
| MH-CR-004 | Low | Open | Booking ids combine a millisecond timestamp with an in-memory sequence; the sequence restarts at 1 on app start, so two bookings created in the same millisecond across restarts could theoretically collide | `service/BookingService.java` (`newBookingId`) | reliability |
| MH-CR-005 | Low | Open | API auth tokens never expire and are kept in memory only; restarting the API signs everyone out | `api/ApiServer.java` (`tokenToEmail`) | security |
| MH-CR-006 | Low | Open | `ConsoleApp.run` catches generic `Exception` as a last resort; acceptable for a CLI demo but hides programming errors during development | `ConsoleApp.java` | maintainability |
| MH-CR-007 | Info | Open | `CsvStorage` and `SQLiteStorage` rewrite the full data set on every save; fine at this scale, revisit if booking volume grows | `storage/*` | performance |
| MH-CR-008 | Info | Fixed | Role checks scattered as string comparisons were replaced by a polymorphic `User.role()` with `Guest`/`Admin` subclasses | `model/User.java` | design |
| MH-CR-009 | Low | Fixed | Overlap rule ambiguous at boundaries; now explicit and documented: back-to-back stays (check-out day == next check-in day) do not overlap | `model/Booking.java` (`blocksRange`) | correctness |
| MH-CR-010 | Info | Open | The JSON parser in `util/Json` supports flat objects only; nested request bodies would need a real JSON library | `util/Json.java` | maintainability |

## Review conclusion

- 4 findings fixed before this drop, 6 open (all Low/Info - documented
  limitations, none blocking).
- The two High/Medium-risk areas (password storage, SQL injection,
  transactional saves) are covered by automated tests
  (`StorageRoundTripTest`, `AuthServiceTest`).
- Recommended Jira workflow: keep MH-CR-004..007 and MH-CR-010 in the
  backlog as known limitations; link MH-CR-003 and MH-CR-009 to the
  white-box test issues that prove them (see `docs/jira-test-cases.csv`).
