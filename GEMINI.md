# Motorsport Stats - Project Context

## Project Overview
**Motorsport Stats** is a native Android application developed in Kotlin, designed to provide statistics and information about motorsport events (likely Formula 1, given the `f1` package). The app utilizes modern Android development practices, including Jetpack Compose for the UI and Hilt for dependency injection.

## Technology Stack

*   **Language:** Kotlin
*   **UI Framework:** Jetpack Compose (Material3)
*   **Architecture:** MVVM (Model-View-ViewModel)
*   **Dependency Injection:** Dagger Hilt
*   **Networking:** Retrofit with Gson converter
*   **Image Loading:** Coil
*   **Local Storage:** Room Database, DataStore Preferences
*   **Authentication:** Firebase Auth, Google Identity, Biometric Authentication
*   **Navigation:** Jetpack Navigation Compose
*   **Asynchronous Processing:** Kotlin Coroutines & Flow

## Key Directories & Structure

The project follows a standard Android project structure with feature-based packaging:

*   **`app/src/main/java/com/example/motorsportstats/`**: Main source code.
    *   **`apiManager/`**: Network layer handling API requests (`ApiService`, `ApiServiceImpl`).
    *   **`components/`**: Reusable UI components (Carousel, Loaders, specialized result views).
    *   **`data/`**: Data layer including Room DAOs, Entities, and data models (`f1`, `notifications`, `wikipedia`).
    *   **`di/`**: (Implied) Dependency Injection modules (likely present or integrated within `MotorsportStatsApplication`).
    *   **`driver/`, `constructor/`, `raceWeekend/`, `standings/`, `home/`, `season/`, `user/`**: Feature-specific packages containing Screens and ViewModels.
    *   **`functions/`**: Utility functions (`hasDateTimePassed`, `nationalityToCountryCode`).
    *   **`navigation/`**: Navigation configuration (`NavHost`, `BottomBar`).
    *   **`notification/`**: Notification handling logic.
    *   **`security/`**: Security features like `BiometricAuthManager`.
    *   **`storage/`**: Data persistence logic (`DataStorage`).
    *   **`ui/theme/`**: Compose theming (Color, Type, Theme).

## Building and Running

The project uses Gradle (Kotlin DSL) for build management.

### Prerequisites
*   JDK 17 or higher (Java 1.8 target compatibility configured).
*   Android SDK (Compile SDK 35, Min SDK 26, Target SDK 34).

### Key Commands
*   **Build Project:**
    ```bash
    ./gradlew build
    ```
*   **Run Unit Tests:**
    ```bash
    ./gradlew test
    ```
*   **Run Instrumented Tests:**
    ```bash
    ./gradlew connectedAndroidTest
    ```
*   **Install Debug APK:**
    ```bash
    ./gradlew installDebug
    ```

## Development Conventions

*   **Code Style:** Follows official Kotlin coding conventions.
*   **UI Pattern:** declarative UI using Jetpack Compose.
*   **State Management:** ViewModels expose state (likely via `StateFlow` or `LiveData`) to Composable functions.
*   **Asynchrony:** Coroutines are used for background tasks (network calls, database operations).
*   **Permissions:** Handled via Accompanist Permissions library.

## Notes
*   **API:** The app interacts with an external API (likely defined in `ApiService.kt`).
*   **Security:** Includes Biometric authentication and Firebase Auth integration.
*   **Notifications:** Supports scheduling and receiving notifications for sessions.
