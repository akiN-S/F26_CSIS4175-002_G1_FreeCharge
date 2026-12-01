# FreeCharge – Free Electrical Outlet Finder

FreeCharge is a native Android application that helps users find publicly accessible electrical outlets. Users can discover nearby charging locations, save favourites, get walking directions, and share feedback about outlet conditions.

The application was developed collaboratively as a final project for CSIS 4175 – Mobile Application Development II at Douglas College.

## 1. Key Features

### Finder Mode

- Browse charging locations using RecyclerView and Google Maps.
- Search by location name, address, or neighbourhood.
- Filter locations by availability, seating, and favourites.
- View detailed location information and photos.
- Save and manage personal favourites.
- Get walking directions through Google Maps.
- Submit feedback about outlet conditions.

### Contributor Mode

- Create, edit, and delete charging locations.
- Select location coordinates using an interactive map.
- Capture photos using the camera or select existing images.
- Manage outlet availability and seating information.
- Review, resolve, or dismiss user feedback.
- Receive push notifications when feedback is submitted.

### Shared Features

- User registration and authentication.
- Switching between Finder and Contributor modes.
- Real-time data synchronization.
- Offline data caching through Firestore.
- Light and dark theme support.

## Screenshots

### Sign-in and mode selection

| Welcome | Log in | Register | Mode selection |
| --- | --- | --- | --- |
| <img src="screenshots/welcome.png" alt="Welcome screenshot" width="190"> | <img src="screenshots/login.png" alt="Log in screenshot" width="190"> | <img src="screenshots/register.png" alt="Register screenshot" width="190"> | <img src="screenshots/mode-selection.png" alt="Mode selection screenshot" width="190"> |

### Finder Mode

| Find locations | Map | Location details | Submit feedback |
| --- | --- | --- | --- |
| <img src="screenshots/find-location.png" alt="Find locations screenshot" width="190"> | <img src="screenshots/map.png" alt="Map screenshot" width="190"> | <img src="screenshots/location-detail.png" alt="Location details screenshot" width="190"> | <img src="screenshots/submit-feedback.png" alt="Submit feedback screenshot" width="190"> |

### Contributor Mode

| Contributor dashboard | My locations | Add or edit a location | Map picker |
| --- | --- | --- | --- |
| <img src="screenshots/contributor-dashboard.png" alt="Contributor dashboard screenshot" width="190"> | <img src="screenshots/my-location.png" alt="My locations screenshot" width="190"> | <img src="screenshots/add-edit-location.png" alt="Add or edit a location screenshot" width="190"> | <img src="screenshots/map-picker.png" alt="Map picker screenshot" width="190"> |

### Feedback and notifications

| Feedback management | Feedback notification |
| --- | --- |
| <img src="screenshots/feedback.png" alt="Feedback management screenshot" width="190"> | <img src="screenshots/notification.png" alt="Feedback notification screenshot" width="190"> |

## 2. Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Java |
| Mobile Framework | Android SDK |
| UI | XML, Material Design |
| Navigation | Android Jetpack Navigation |
| View Management | Fragments, ViewBinding |
| List Rendering | RecyclerView |
| Database | Firebase Cloud Firestore |
| Authentication | Firebase Authentication |
| File Storage | Firebase Storage |
| Push Notifications | Firebase Cloud Messaging |
| Backend Functions | Firebase Cloud Functions |
| Maps | Google Maps SDK for Android |
| Image Loading | Glide |
| Testing | JUnit, Espresso |
| Build System | Gradle |
| Version Control | Git, GitHub |
| IDE | Android Studio |

## 3. Application Architecture

The application follows a single-Activity architecture with multiple Fragments and a repository-based data layer.

```text
Presentation Layer
├── MainActivity
├── BaseFragment
├── Authentication Fragments
├── Contributor Fragments
├── Finder Fragments
├── Map Fragments
└── Feedback Fragments
          │
          ▼
Data Layer
├── AuthRepository
├── LocationRepository
├── FavoriteRepository
├── FeedbackRepository
├── FcmTokenRepository
└── PhotoStorageRepository
          │
          ▼
Firebase Services
├── Authentication
├── Cloud Firestore
├── Cloud Storage
└── Cloud Messaging
```

### BaseFragment

`BaseFragment` is an abstract class that uses a generic ViewBinding type to centralize common Fragment operations.

Its responsibilities include:

- Creating and clearing ViewBinding instances.
- Managing the Fragment view lifecycle.
- Providing shared navigation methods.
- Checking authentication state.
- Providing reusable UI helper methods.

This approach reduces duplicate code and maintains consistency across feature Fragments.

### Repository Pattern

The repository layer separates Firebase operations from UI components.

| Repository | Responsibility |
|---|---|
| AuthRepository | User registration, authentication, and sign-out |
| LocationRepository | Location CRUD operations and real-time observation |
| FavoriteRepository | User-specific favourite management |
| FeedbackRepository | Feedback submission, observation, and review |
| FcmTokenRepository | Device notification token management |
| PhotoStorageRepository | Photo uploads and deletion |

Repositories use Firebase Task objects, asynchronous callbacks, and snapshot listeners to communicate with Firebase services.

## 4. Project Structure

```text
app/src/main/
├── java/
│   └── com.example.f26_csis4175_002_g1_freecharge/
│       ├── data/
│       │   └── firebase/
│       ├── model/
│       │   ├── ChargingLocation.java
│       │   └── OutletFeedback.java
│       ├── notification/
│       │   ├── FreeChargeMessagingService.java
│       │   └── NotificationHelper.java
│       ├── ui/
│       │   ├── auth/
│       │   ├── contributor/
│       │   ├── feedback/
│       │   ├── finder/
│       │   ├── map/
│       │   ├── BaseFragment.java
│       │   └── ModeSelectionFragment.java
│       ├── util/
│       │   ├── LocationFilter.java
│       │   ├── PhotoLoader.java
│       │   └── PhotoValidator.java
│       └── MainActivity.java
└── res/
    ├── drawable/
    ├── layout/
    ├── navigation/
    └── values/
```

## 5. Database Design

FreeCharge uses Firebase Cloud Firestore as its primary NoSQL database instead of SQLite or Room.

The database is designed around application requirements and query patterns rather than traditional relational tables.

### Firestore Structure

```text
locations/
└── {locationId}
    ├── createdByUid
    ├── placeName
    ├── address
    ├── neighbourhood
    ├── latitude
    ├── longitude
    ├── description
    ├── hasSeat
    ├── isAvailable
    ├── photoUrl
    ├── photoPath
    ├── createdAt
    ├── updatedAt
    └── feedback/
        └── {feedbackId}
            ├── submittedByUid
            ├── locationOwnerUid
            ├── locationName
            ├── feedbackType
            ├── comment
            ├── reviewStatus
            └── submittedAt

users/
└── {uid}
    ├── favorites/
    │   └── {locationId}
    │       └── addedAt
    └── fcmTokens/
        └── {token}
            └── updatedAt
```

### Firebase Storage

Location photos are stored separately from Firestore documents.

```text
locations/
└── {locationId}/
    └── photo1.jpg
```

Firestore stores the photo download URL and storage path.

### Database Operations

| Operation | Implementation |
|---|---|
| Create | Add locations, submit feedback, and save favourites |
| Read | Retrieve location details and observe real-time data |
| Update | Edit location information and feedback status |
| Delete | Remove locations, associated feedback, and favourites |

Firestore security rules restrict location modifications to their owners and protect user-specific favourites and notification tokens.

## 6. Technical Challenges and Solutions

### Combining Multiple Data Sources

One of the main technical challenges was combining location filtering with user-specific favourite filtering.

Location properties, such as availability and seating, belong to each location document. However, favourites belong to individual user accounts and are stored in a separate subcollection.

Both data sources must be synchronized before displaying the filtered results.

```mermaid
flowchart TD
    A[Firestore Locations] --> C[LocationRepository]
    B[Firestore Favourites] --> D[FavoriteRepository]
    C --> E[Fragment]
    D --> E
    E --> F[LocationFilter]
    F --> G[RecyclerView]
    F --> H[Google Maps]
```

The solution includes:

- Separate Firestore snapshot listeners for locations and favourites.
- Combining the latest data inside the feature Fragments.
- Centralizing filtering logic in the LocationFilter utility.
- Applying consistent filtering behaviour to the list and map screens.
- Removing snapshot listeners when Fragment views are destroyed.

### Asynchronous Operations and Lifecycle Management

Firebase operations are asynchronous, which requires careful management of UI updates.

The application uses:

- Task objects and completion listeners.
- Firestore snapshot listeners.
- Fragment view lifecycle checks.
- RecyclerView adapter callbacks.
- TextWatchers and checked-change listeners.

This approach allows the application to respond dynamically to database changes and user interactions without manually managing background threads.

### Feedback and Notifications

When a Finder submits feedback, a Firebase Cloud Function processes the new feedback document and sends a notification to the location contributor.

```mermaid
flowchart LR
    A[Finder] --> B[Submit Feedback]
    B --> C[Firestore]
    C --> D[Cloud Function]
    D --> E[Firebase Cloud Messaging]
    E --> F[Contributor]
```

Contributors can review the feedback and update its status through the application.

## 7. Getting Started

### Prerequisites

- Android Studio
- Java development environment
- Firebase project
- Google Maps API key
- Android emulator or physical Android device

### Installation

1. Clone this repository.
2. Open the project in Android Studio.
3. Create or configure a Firebase project.
4. Register the Android application using its application ID.
5. Enable Email/Password authentication.
6. Configure Cloud Firestore, Firebase Storage, and Firebase Cloud Messaging.
7. Download the Firebase configuration file and place it at:

```text
app/google-services.json
```

8. Enable Maps SDK for Android in Google Cloud Console.
9. Configure the Google Maps API key in the project's local secrets configuration.
10. Configure the required Firestore security rules, indexes, and Cloud Functions.
11. Synchronize the Gradle project.
12. Build and run the application.

### Security Configuration

Firebase configuration files and local API key configurations must be supplied separately when required.

Do not commit private credentials, service account keys, or local secrets to the repository.

Google Maps API keys should be restricted to authorized Android applications.

## 8. Testing

### Test Environment

| Device | Type | Android Version | API Level |
|---|---|---|---|
| Google Pixel 4 | Emulator | Android 17 | 37 |
| Samsung Galaxy S8 | Physical Device | Android 10 | 29 |

### Manual Testing

The application was tested using 20 realistic sample locations around Douglas College and New Westminster, British Columbia.

Testing covered:

- Registration and authentication.
- Form validation.
- Location CRUD operations.
- Photo upload and replacement.
- Search and combined filtering.
- Favourite synchronization across devices.
- Google Maps marker interaction.
- Feedback submission and review.
- Push notifications.
- Offline caching and reconnection.
- Associated data cleanup.

### Automated Testing

| Test Class | Framework | Tests |
|---|---|---:|
| OutletFeedbackTest | JUnit | 4 |
| FeedbackItemTest | JUnit | 3 |
| AuthFlowTest | Espresso | 11 |
| **Total** | | **18** |

## 9. Collaborative Development

The project was developed collaboratively using a structured Git and GitHub workflow.

Our development process included:

- Maintaining project design documentation.
- Defining roles and responsibilities.
- Establishing development priorities.
- Following Java and XML naming conventions.
- Implementing features in separate Git branches.
- Writing descriptive commit messages.
- Reviewing and merging pull requests.
- Resolving merge conflicts.
- Maintaining shared contribution guidelines.
- Integrating and testing features across development environments.

This process provided practical experience in collaborative software development, version control, and application integration.

## 10. Team Contributions

### Akito Nakajima

- Contributor dashboard.
- Location creation, editing, and deletion.
- Interactive map picker.
- Photo capture, validation, and storage.
- Location repository implementation.
- Firebase Cloud Messaging and notification delivery.
- Cloud Function integration.

### Alex Kim

- Authentication and mode selection.
- Finder list and Google Maps integration.
- Search and combined filtering.
- User-specific favourite management.
- Feedback submission and review.
- Walking directions using Android Intents.
- Location detail screen and photo presentation.

### Shared Responsibilities

- Application architecture.
- Shared Fragment design.
- Firestore database schema.
- Security requirements.
- Navigation structure.
- GitHub workflow.
- Integration testing.
- Project documentation.

## 11. Known Limitations

- Offline results depend on previously cached Firestore documents.
- Photo uploads require an active network connection.
- Client-side filtering may become less efficient as the dataset grows.
- Failed photo cleanup may leave unused files in Firebase Storage.
- Deployed Storage security policies require further verification.

## 12. Future Improvements

- Introduce ViewModel for centralized UI state management.
- Improve separation between UI components and application logic.
- Reduce duplicated state-management logic between Finder screens.
- Optimize Firestore queries for larger datasets.
- Expand automated UI and integration testing.
- Implement Firebase Emulator Suite tests for security rules.
- Improve error recovery and failed storage operation handling.
- Expand device and Android version compatibility testing.

## 13. Learning Outcomes

This project provided hands-on experience in:

- Android application architecture and Fragment lifecycle management.
- Generic ViewBinding and reusable abstract classes.
- Repository-based architecture and separation of concerns.
- NoSQL database design.
- Asynchronous programming and event-driven UI updates.
- Real-time data synchronization across multiple data sources.
- RecyclerView adapters and callback functions.
- Google Maps integration and location-based services.
- Cloud-based authentication, storage, and notifications.
- Collaborative software development using Git and GitHub.

## 14. Project Information

| Item | Description |
|---|---|
| Project | FreeCharge – Free Electrical Outlet Finder |
| Institution | Douglas College |
| Course | CSIS 4175 – Mobile Application Development II |
| Term | Fall 2026 |
| Team | Group 1 |
| Platform | Android |
| Language | Java |
| Development Type | Collaborative academic software project |

---

Developed as part of the Post-Baccalaureate Diploma in Computer and Information Systems program at Douglas College.
