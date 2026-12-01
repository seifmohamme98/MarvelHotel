# Jira Test Tracking - Setup Guide

The Jira site itself lives on your own (free) account at
`https://www.atlassian.com/software/jira` (free for up to 10 users, no card
needed). This guide sets it up in about 10 minutes.

## 1. Create the project

1. Jira -> **Projects -> Create project -> Scrum** -> name: `Marvel Hotel`.
2. Project key: `MH`.

## 2. Create the structure

- **Epic** `MH-1` "Hotel Booking System - testing"
  - **Story** `MH-2` "Rooms: catalog, pricing, availability"
  - **Story** `MH-3` "Bookings: create, cancel, overlap protection"
  - **Story** `MH-4` "Accounts: register, login, roles"
  - **Story** `MH-5` "Persistence: SQLite + CSV"
  - **Story** `MH-6` "API and UI automation"

## 3. Import the manual test cases

1. **Settings (gear) -> System -> External System Import -> CSV**.
2. Use `docs/jira-test-cases.csv` from this project.
3. Map: `Summary` -> Summary, `Description` -> Description,
   `Issue Type` -> Issue Type, `Labels` -> Labels.
4. Result: one **Test** issue per manual test case (50 issues), each linked
   by label to its technique (`black-box`, `white-box`, `experience-based`).

## 4. Track execution

- Create a **Test Execution** task per run, e.g. "Unit test run 2026-11-24".
- Paste the JUnit summary line (`43 tests successful, 0 failed`) into it and
  link the test issues with "is tested by".
- For Selenium runs: one task per run with the Maven/JUnit summary and a
  screenshot of the green build.
- For the code review: create issues from
  `docs/Static-Testing-Report.md` (keys MH-CR-001..010), set severity via
  priority, move fixed ones to Done with a link to the test that covers them.

## 5. Suggested board columns

`To Do -> In Progress -> In Review -> Done` (default Scrum board is fine).
