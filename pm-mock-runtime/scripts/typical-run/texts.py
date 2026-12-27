#
# Copyright © 2026-present Oliver Wolff
#
# SPDX-License-Identifier: LicenseRef-Proprietary
#
# All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
# No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
# the root of this repository.
#
"""Every invented word of the scenario: a ferry company whose travellers book without a connection."""

PROJECT, EPIC, MACHINE = "ferry-booking", "offline-bookings", "harbour-laptop"
EPIC_TITLE = "Bookings without a connection"
PLAN, CONFLICT, SYNC, CACHE, DOCS = "offline-queue", "conflict-rules", "sync-status-view", "seat-cache", "offline-docs"
# A small plan of the project that belongs to no epic.
SMALL = "ticket-text"
TITLES = {
    PLAN: "Bookings survive a lost connection", CONFLICT: "Two devices, one seat", SYNC: "See what is not sent yet",
    CACHE: "Keep the seat map on the device", DOCS: "Handbook of the offline mode",
    SMALL: "Name the harbour on the ticket",
}
PULLS = {CACHE: 398, CONFLICT: 409, PLAN: 412, SYNC: 415, SMALL: 421}
PULL_REQUEST = "https://github.com/example/ferry-booking/pull/{}"

# The deliverables of each plan, each with its title and its tasks: (title, minutes).
DELIVERABLES = {
    PLAN: [
        ("Store a booking on the device", [
            ("Add the table of waiting bookings", 9), ("Test the table with a full device", 7)]),
        ("Send waiting bookings when the line is back", [
            ("Send the waiting bookings in their order", 12), ("Test a line that drops twice", 9)]),
        ("Show that a booking is waiting", [
            ("Mark a waiting booking in the list", 8), ("Say on the ticket that it is not confirmed", 6)]),
        ("Refuse a sailing that is full", [
            ("Give the seat back when the sailing is full", 10), ("Test two devices and one seat", 9)]),
        ("Keep payments out of the waiting list", [
            ("Hold the payment until the booking is confirmed", 11)]),
        ("Expire what waits too long", [
            ("Expire a waiting booking at departure", 7), ("Test the expiry over midnight", 6)]),
        ("Report the waiting bookings to the harbour", [
            ("Send the harbour the number of waiting bookings", 8), ("Test the harbour's report", 6)]),
        ("Describe the offline mode", [
            ("Write the page for travellers", 7), ("Write the page for the harbour", 5)]),
    ],
    CONFLICT: [
        ("Decide who holds the last seat", [
            ("Compare two bookings by the harbour's clock", 19), ("Test two bookings of the same second", 16)]),
        ("Tell the other traveller", [
            ("Write the refusal with its reason", 24), ("Offer the next sailing", 21)]),
    ],
    SYNC: [
        ("List what is not sent", [("Show the bookings that wait", 22), ("Say since when each one waits", 14)]),
        ("Send one booking by hand", [
            ("Add the button that sends a booking", 18), ("Test the button without a line", 13)]),
        ("Say what was sent", [("Show the last sending", 26), ("Test a sending that stops half way", 17)]),
    ],
    CACHE: [
        ("Keep the seat map", [("Store the seat map of a sailing", 21), ("Test a map of two decks", 14)]),
        ("Renew the seat map", [("Ask for the map every hour", 17), ("Test a map that is too old", 12)]),
    ],
    SMALL: [("Name the harbour on the ticket", [("Print the name of the harbour", 6)])],
}

# The rounds of the landing that failed: what stopped each one, and the tasks it made, each as (deliverable, title,
# minutes). A round without tasks was repaired in the branch.
ROUNDS = {
    1: ("2 checks failed: the Android build, the test of the ferry list", [
        (1, "Raise the schema version for Android", 6), (3, "Sort waiting bookings after confirmed ones", 5),
        (3, "Test the order of the ferry list", 5)]),
    2: ("5 comments of the reviewers", [
        (2, "Stop sending after the third refusal", 7), (2, "Test three refusals", 5),
        (4, "Name the sailing in the refusal", 4), (1, "Close the statement in every path", 4),
        (8, "Say what happens to a refused booking", 3)]),
    3: ("6 comments of the reviewers", [
        (2, "Send in one transaction", 8), (2, "Test a crash between two bookings", 7),
        (6, "Take the time zone of the harbour", 5), (6, "Test the change to summer time", 5),
        (7, "Leave out names in the harbour's report", 4),
        (5, "Split the method that holds the payment", 6)]),
    4: ("3 findings of the analysis", []),
    5: ("2 checks failed: the end-to-end test of the ticket, the build of the handbook", [
        (3, "Wait for the ticket before it is read", 5), (3, "Test the ticket on a slow device", 6),
        (8, "Correct the picture of the ticket", 3), (8, "Mend two links of the handbook", 3)]),
    6: ("2 findings of the analysis", []),
    7: ("6 comments of the reviewers", [
        (5, "Say why a payment is held", 5), (5, "Test the text of a held payment", 4),
        (4, "Give a seat back only once", 6), (4, "Test a seat that is given back twice", 6),
        (7, "Remove the unused harbour code", 3),
        (8, "Link the page of the payments", 3)]),
    8: ("coverage of new code below the limit", []),
    9: ("the merge queue dropped the change, 1 check failed on the merged state", [
        (4, "Follow the new rule for the last seat", 7), (4, "Test the rule with a waiting booking", 6),
        (1, "Follow the renamed column", 4), (1, "Test the move to the renamed column", 5),
        (3, "Show the seat the rule gave", 4)]),
}
FAILED_BUILD = ("build of deliverable 2: 1 test failed", [(2, "Mend the order after the second drop", 4)])

# The questions, by the order they were asked in: the question, its short header and its options, the chosen one first.
QUESTIONS = {
    "Q-022": ("How old may a seat map on the device be?", "Age of the map", [
        ("One hour", "The map is seldom wrong"),
        ("Until the next sailing", "Fewer requests; a seat shown free may be taken")]),
    "Q-033": ("Which sailings can be booked without a connection?", "Sailings", [
        ("Those of today and tomorrow", "Their seat maps are on the device"),
        ("Every sailing", "Needs the seat map of the whole season on the device")]),
    "Q-036": ("How long may a booking wait for the line?", "Waiting time", [
        ("Until its sailing departs", "No booking is lost that could still be made"),
        ("Until the end of the day", "The harbour knows its evening load earlier")]),
    "Q-037": ("Does the terminal in the harbour count as a device?", "Devices", [
        ("Yes", "One rule for every booking"), ("No", "The harbour always wins; the rule needs an exception")]),
    "Q-038": ("Where is it decided who holds the last seat?", "Place", [
        ("In the harbour", "One place and one clock"), ("On the device", "Answers without a line, and can be wrong")]),
    "Q-041": ("Which booking wins when two devices took the last seat?", "Seat conflict", [
        ("The first one the harbour received",
         "Fair by the harbour's clock; a traveller may lose a seat already shown"),
        ("The first one a traveller made", "Follows the traveller; needs the clocks of the devices to agree"),
        ("Ask the harbour each time", "Always right; a booking then waits for a person")]),
    "Q-042": ("Where does the list of unsent bookings stand?", "Place of the list", [
        ("On the start page", "Seen at once"), ("Below the tickets", "Quieter, found later")]),
    "Q-043": ("Does the harbour's report count a refused booking?", "Report", [
        ("No", "The number is what still waits"), ("Yes", "The number is what was tried")]),
    "Q-045": ("May the harbour refuse a booking that was confirmed offline?", "Refusal", [
        ("Yes, with a reason", "The traveller is told why"), ("No", "The sailing can be overbooked by one seat")]),
    "Q-047": ("A test file holds what looks like a real phone number. What shall happen to it?", "Phone number", [
        ("Keep it, it is invented", "The check goes on"), ("Replace it", "One more commit")]),
    "Q-052": ("May the change be merged although 1 check fails on the merged state?", "Waiver", [
        ("No", "The plan is handed back and you go on with the change"),
        ("Yes, this once", "The check stays red on main")]),
    "Q-054": ("Which name of the harbour stands on the ticket?", "Name", [
        ("The one of the timetable", "The name travellers search for"),
        ("The one on the sign", "The name they see when they arrive")]),
}

# What each plan decided on its own, for its report; a shortcut comes first, as the runtime gives them.
OWN_CALLS = {
    PLAN: [
        {"kind": "shortcut", "description": "the report to the harbour is sent once a minute",
         "limit": "a minute of delay", "ends_when": "the harbour can be told at once", "judgment": "consistent"},
        {"kind": "design", "description": "a waiting booking has no number until the harbour gives one",
         "judgment": "consistent"}],
    CONFLICT: [
        {"kind": "design", "description": "the harbour's clock counts, not the one of the device",
         "judgment": "consistent"}],
    CACHE: [], SMALL: [],
}
