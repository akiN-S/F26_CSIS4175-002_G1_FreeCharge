## 9.1 Test Environment

| Item | Configuration |
|---|---|
| Primary emulator | Proposed Pixel 7 Android Virtual Device with a Google Play system image |
| Android API level | Proposed API 36 (Android 16) for the main run. Repeat notification permission cases on API 33 and, if available, basic flows on API 26, the app’s minimum supported level. |
| Android Studio version | Record the installed version and build number from **About Android Studio** when running the tests. |
| Backend | Use a configured Firebase test project with email/password authentication, Firestore rules and indexes, Cloud Storage, and the feedback notification function. Configure the Maps SDK key for the test build. |
| Second device | Use a second Google Play emulator or an Android phone to keep the contributor and finder signed in at the same time for notification and synchronization tests. |

The device and API levels are proposed test targets. All runtime results are pending.

## 9.2 Sample Data

Use two dedicated test accounts with email addresses controlled by the team. Account A creates and owns the locations. Account B signs in as a finder and submits feedback. Use fictional outlet details and a test image without personal information.

| Place name | Address | Neighbourhood | Seat | Available | Photo |
|---|---|---|---|---|---|
| River Market Study Outlet | 810 Quayside Dr, New Westminster, BC | Quayside | Yes | Yes | `study-outlet.jpg`, 850 KB |
| Uptown Lobby Outlet | 610 Sixth St, New Westminster, BC | Uptown | No | Yes | None |
| Pier Park Bench Outlet | 1 Sixth St, New Westminster, BC | Downtown | Yes | No | None |

Choose each approximate location using the map picker. Use a second JPEG as a replacement photo. For feedback, use `NOT_WORKING` with the comment “The outlet beside the study table did not charge my laptop.” Submit a second report with type `WRONG_INFORMATION` and leave the optional comment blank.

## 9.3 Manual Test Cases

Begin with the app signed out. Create the sample locations before running finder cases, keep both accounts signed in on separate devices for notification tests, and run the deletion case last.

| ID | Feature | Steps | Expected result | Result |
|---|---|---|---|---|
| M01 | Registration and sign-in | Register Account A with a valid email and matching passwords. Sign out and sign back in with the same credentials. | Registration and sign-in each open Mode Selection. Signing out returns to the signed-out flow. | Pending |
| M02 | Form validation | Enter a malformed email on the login screen. On Add Location, attempt to save with the place name, address, or map position missing. | The app shows validation feedback and prevents submission until the required input is valid. | Pending |
| M03 | Create location with a photo | Sign in as A, enter the River Market sample, pick its map position, attach the JPEG, and save. | The location appears in My Locations. Its detail page displays the saved fields and photo. | Pending |
| M04 | Create locations without photos | Add the Uptown and Pier Park samples without attaching images. | Both locations appear in My Locations with their saved availability and seating values. | Pending |
| M05 | Finder list, map, and filters | As B, search for `qUaYsIdE` in Finder, clear the search, enable both seating and availability filters, and open River Market from its map marker. | The search finds River Market. Among the sample locations, only River Market meets both filters. The map opens details for the selected outlet. | Pending |
| M06 | Favourites and synchronization | As B, favourite River Market from the Finder list. Open its details and check its saved state. Sign in as B on another device, confirm the favourite appears, and remove it. | The saved state is shared across Finder screens and devices for Account B. Removing it clears that state. | Pending |
| M07 | Edit and replace a photo | As A, change River Market’s description and select the replacement JPEG. Save, then reopen details from both modes. | The updated description and replacement photo appear in the location details. | Pending |
| M08 | Submit feedback | As B, submit the prepared `NOT_WORKING` report for River Market. Submit the second report without a comment. | Each report appears in Account A’s pending feedback list with the correct location name and type. The second report can be submitted with an empty comment. | Pending |
| M09 | Feedback notification | Grant notification permission on A’s device and put FreeCharge in the background. As B, submit feedback on A’s location. Tap the notification on A’s device. | Account A receives the feedback notification, and tapping it opens Feedback Management. | Pending |
| M10 | Review feedback | As A, resolve one pending report and dismiss another. | Each reviewed report leaves the pending list, and the dashboard’s pending count decreases accordingly. | Pending |
| M11 | Offline cache and reconnect | As B, load the Finder list online. Disconnect, reopen the list, and favourite a cached location. Reconnect and confirm the saved state from another device signed in as B. | Cached locations remain visible offline. The favourite synchronizes after connectivity returns. | Pending |
| M12 | Delete location and clean up a stale favourite | Favourite River Market as B and leave feedback under it. As A, delete the location. Reopen Finder as B while online. Check the test backend for the feedback documents and photo. | The location disappears, its feedback documents are removed, and the stale favourite is cleared after server snapshots arrive. Photo cleanup is checked separately. | Pending |

**Total manual test cases** — 12.

## 9.4 Automated Tests

| Test class | Type | Coverage | Result |
|---|---|---|---|
| `OutletFeedbackTest` | Local JUnit, 4 tests | Checks that new feedback copies location details and starts pending, that reviewed feedback is no longer pending, that missing or unknown Firestore enum values return null, and that only removed-outlet and wrong-information feedback count as problem reports. | Pending |
| `FeedbackItemTest` | Local JUnit, 3 tests | Checks that feedback IDs reused under different locations produce distinct row keys, that changing the source model leaves an existing row unchanged, and that a row can represent an unknown type and missing comment. | Pending |
| `AuthFlowTest` | Android instrumentation with Espresso, 11 tests | Checks Welcome navigation to Login and Register and back. Tests rejected submissions for missing or malformed email, missing password, a short registration password, and missing or mismatched password confirmation. | Pending |

Run the two local JUnit classes in Android Studio, then run `AuthFlowTest` on a configured emulator or device. Successful registration, Firebase sign-in, and notification delivery are covered by the manual cases.

## 9.5 Known Limitations

- Offline Finder results depend on documents already in the Firestore cache. Uploading or replacing a photo requires connectivity to Cloud Storage.
- Location deletion commits the Firestore batch before attempting Storage cleanup. If photo deletion fails, an unused file can remain.
- Search and filters run on the device after loading location documents. This can increase data usage and loading time as the collection grows.
- The checked-in Firestore rules can be reviewed locally. The deployed Storage policy and end-to-end notification behaviour still require verification against the test Firebase project.

## 9.6 Future Improvements

- Add Firebase Emulator Suite tests for cross-account write restrictions, feedback status updates, and per-user favourite access.
- Add UI automation for location creation, filtering, favourites, and feedback review using repeatable test data.
- Expand device coverage for notification permission denial, account switching, and reconnecting after an offline write.
- Add a way to log and retry failed photo cleanup, then verify that a failed first attempt leaves the location deleted and can be recovered.


