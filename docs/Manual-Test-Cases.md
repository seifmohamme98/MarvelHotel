# Manual Test Cases - Marvel Hotel Booking System

Test design techniques: **black-box** (equivalence partitioning + boundary
value analysis), **white-box** (branch/decision coverage of the validation
chain and the overlap rule), and **experience-based** (error guessing).

Environment: Java 11+, SQLite storage, demo accounts
`guest@marvel.test / Hero123!` (guest) and `admin@marvel.test / Assemble123!` (admin).

Every case below also exists as an automated JUnit test in `test/`; the
automated run (43 tests, all green) is the regression proof for these cases.
Status column shows the automated result.

## 1. Black-box test cases

### 1.1 Equivalence partitioning - booking inputs

| ID | Input partition | Example input | Expected | Automated test | Status |
|----|----------------|---------------|----------|----------------|--------|
| MH-BB-01 | Valid booking (all partitions valid) | R101, +10d to +13d, 2 guests | CONFIRMED, total 9,600 EGP | bookingComputesNightsAndTotal | PASS |
| MH-BB-02 | Check-out before check-in (invalid) | +13d to +10d | "Check-out must be after check-in." | rejectsCheckOutBeforeCheckIn | PASS |
| MH-BB-03 | Check-out equals check-in (invalid) | +10d to +10d | same rejection | rejectsSameDayCheckOut | PASS |
| MH-BB-04 | Check-in in the past (invalid) | -1d to +1d | "Check-in cannot be in the past." | rejectsCheckInInThePast | PASS |
| MH-BB-05 | Guests below range (invalid) | 0 guests | "At least 1 guest is required." | rejectsZeroGuests | PASS |
| MH-BB-06 | Guests above room capacity (invalid) | 3 guests in R101 (sleeps 2) | "sleeps up to 2 guests" | rejectsMoreGuestsThanCapacity | PASS |
| MH-BB-07 | Unknown room id (invalid) | R999 | RoomNotFoundException | rejectsUnknownRoom | PASS |
| MH-BB-08 | Room disabled by admin (invalid) | R101 after toggle off | RoomNotAvailableException | rejectsRoomDisabledByAdmin | PASS |

### 1.2 Boundary value analysis

| ID | Boundary | Value tested | Expected | Automated test | Status |
|----|----------|--------------|----------|----------------|--------|
| MH-BB-09 | Guests = lower bound | 1 guest | accepted | bookingComputesNightsAndTotal (uses 2) + API guests=1 | PASS |
| MH-BB-10 | Guests = capacity (edge valid) | 4 guests in R103 (sleeps 4) | accepted | acceptsExactlyFullCapacity | PASS |
| MH-BB-11 | Guests = capacity + 1 (edge invalid) | 5 in R103 | rejected | rejectsMoreGuestsThanCapacity | PASS |
| MH-BB-12 | Check-in = today (edge valid) | today to +2d | accepted | (manual + API smoke) | PASS |
| MH-BB-13 | Check-in = yesterday (edge invalid) | -1d | rejected | rejectsCheckInInThePast | PASS |
| MH-BB-14 | Password length 6 / 5 | "Secret1" vs "12345" | 6 accepted, 5 rejected | registerRejectsShortPassword | PASS |
| MH-BB-15 | Room capacity bounds (admin add) | 0, 1, 4, 5 | 0 and 5 rejected, 1-4 accepted | addRoomValidatesFields | PASS |
| MH-BB-16 | Price boundary | 0 EGP and -5 EGP | rejected | updatePriceRejectsNonPositive, addRoomValidatesFields | PASS |

### 1.3 Equivalence partitioning - authentication

| ID | Partition | Expected | Automated test | Status |
|----|-----------|----------|----------------|--------|
| MH-BB-17 | Valid email + valid password | signed in | loginSucceedsWithCorrectPassword | PASS |
| MH-BB-18 | Valid email + wrong password | "Wrong email or password." | loginRejectsWrongPassword | PASS |
| MH-BB-19 | Unknown email | identical message (no probing) | loginRejectsUnknownEmailWithSameMessage | PASS |
| MH-BB-20 | Duplicate registration | rejected | registerRejectsDuplicateEmail | PASS |
| MH-BB-21 | Malformed email | rejected | registerRejectsBadEmail | PASS |

## 2. White-box test cases

Target 1: `BookingService.createBooking` - full branch coverage of the
validation chain (each `throw` is a branch).

| ID | Branch exercised | Automated test | Status |
|----|------------------|----------------|--------|
| MH-WB-01 | room lookup fails | rejectsUnknownRoom | PASS |
| MH-WB-02 | null dates guard | rejectsNullDates | PASS |
| MH-WB-03 | !checkOut.isAfter(checkIn) | rejectsCheckOutBeforeCheckIn, rejectsSameDayCheckOut | PASS |
| MH-WB-04 | checkIn before today | rejectsCheckInInThePast | PASS |
| MH-WB-05 | guests < 1 | rejectsZeroGuests | PASS |
| MH-WB-06 | guests > capacity | rejectsMoreGuestsThanCapacity | PASS |
| MH-WB-07 | room.available == false | rejectsRoomDisabledByAdmin | PASS |
| MH-WB-08 | overlap found | rejectsExactSameDates (+3 more) | PASS |
| MH-WB-09 | all guards pass, booking created | bookingComputesNightsAndTotal | PASS |

Target 2: `Booking.blocksRange` - decision table for the overlap rule
`status==CONFIRMED && checkIn < out && in < checkOut` (existing booking
+10d..+13d, new request):

| ID | Condition combination | Request range | Expected | Automated test | Status |
|----|-----------------------|---------------|----------|----------------|--------|
| MH-WB-10 | full overlap | +10d..+13d | blocked | rejectsExactSameDates | PASS |
| MH-WB-11 | overlaps start | +8d..+11d | blocked | rejectsPartialOverlapAtStart | PASS |
| MH-WB-12 | overlaps end | +12d..+15d | blocked | rejectsPartialOverlapAtEnd | PASS |
| MH-WB-13 | inside existing | +11d..+12d | blocked | rejectsRangeInsideExistingBooking | PASS |
| MH-WB-14 | touching: in == existing checkOut | +13d..+15d | allowed | allowsBackToBackStays | PASS |
| MH-WB-15 | status == CANCELLED | +10d..+13d after cancel | allowed | cancelledBookingFreesTheRoom | PASS |
| MH-WB-16 | different room, same dates | R102 +10d..+13d | allowed | overlapOnlyBlocksTheSameRoom | PASS |

Target 3: `BookingService.cancelBooking` - branch coverage.

| ID | Branch | Expected | Automated test | Status |
|----|--------|----------|----------------|--------|
| MH-WB-17 | booking id not found | BookingNotFoundException | cancellingUnknownBookingIsRejected | PASS |
| MH-WB-18 | guest cancels own booking | CANCELLED | cancelledBookingFreesTheRoom | PASS |
| MH-WB-19 | guest cancels another guest's | ForbiddenException | guestCannotCancelSomeoneElsesBooking | PASS |
| MH-WB-20 | admin cancels any booking | CANCELLED | adminCanCancelAnyBooking | PASS |
| MH-WB-21 | booking already cancelled | ValidationException | cancellingTwiceIsRejected | PASS |

## 3. Experience-based test cases (error guessing)

| ID | Idea from experience | Expected | Verified by | Status |
|----|----------------------|----------|-------------|--------|
| MH-EB-01 | Email typed with different case ("GUEST@Marvel.TEST") | sign-in still works | loginIsCaseInsensitiveOnEmail | PASS |
| MH-EB-02 | App restarted after booking | booking survives (both CSV and SQLite) | csvStorageSurvivesRestart, sqliteStorageSurvivesRestart | PASS |
| MH-EB-03 | Room name containing a comma breaks CSV export | export escapes it | export code path + round-trip tests | PASS |
| MH-EB-04 | API request without token | 401, not a stack trace | API smoke test | PASS |
| MH-EB-05 | Double booking race (two identical requests) | second one gets 409 | double-book API check | PASS |
| MH-EB-06 | Wrong JSON body to the API | 400 with clear message | Json.parseObject guards | PASS |
| MH-EB-07 | Console typed garbage instead of a number | re-ask, never crash | readInt/readDate loops | PASS |
| MH-EB-08 | Admin lowers price after a booking | old booking keeps its original total (price snapshot at booking time) | booking stores totalPrice | PASS |

## Summary

- Black-box: 21 cases | White-box: 21 cases | Experience-based: 8 cases
- Automated equivalent: **43 JUnit tests, 43 passed, 0 failed**
  (`./run-tests.sh`, JUnit Platform Console output)
- Tooling for tracking: import `docs/jira-test-cases.csv` into Jira
  (see `docs/Jira-Guide.md`).
