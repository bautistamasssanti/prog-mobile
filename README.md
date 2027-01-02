# Motorsport Stats 

Motorsport Stats is a native Android application built with Kotlin and Jetpack Compose. It provides comprehensive real-time and historical statistics for Formula 1, serving as a pocket companion for motorsport enthusiasts.

## Note
> This project was developed for educational purposes as part of a mobile programming course.

## Application Overview

The app is structured around three main navigation areas:

*   **Home:** Your dashboard for the current season. Check upcoming race weekends, latest results, and current driver/constructor standings.
*   **Seasons:** Dive into the archives. Browse historical data, race results, and standings from past F1 seasons.
*   **User:** Manage your profile, view your favorite drivers and teams, and configure app settings like notifications and security.

## Key Features

*   **Live Data Integration:** Fetches up-to-date data using the [Jolpica/Ergast F1 API](http://api.jolpi.ca/ergast/f1/).
*   **Detailed Insights:**
    *   **Race Weekends:** View schedules for Practice, Qualifying, Sprint, and Race sessions.
    *   **Results:** Detailed breakdown of race, qualifying, and sprint results.
    *   **Profiles:** Rich driver and constructor profiles with summaries fetched from Wikipedia.
*   **Personalization:**
    *   **Favorites:** Save your favorite drivers, constructors, and specific race weekends for quick access.
    *   **Notifications:** Schedule local notifications to get reminded before race sessions start.
*   **Security:**
    *   **Biometric Authentication:** Optional fingerprint/face unlock to secure your user data.
    *   **Firebase Integration:** Robust authentication and user management.

## Tech Stack

*   **Language:** Kotlin
*   **UI Framework:** [Jetpack Compose](https://developer.android.com/jetpack/compose) (Material 3 Design)
*   **Architecture:** MVVM (Model-View-ViewModel) with Clean Architecture principles.
*   **Dependency Injection:** [Dagger Hilt](https://dagger.dev/hilt/)
*   **Networking:** [Retrofit](https://square.github.io/retrofit/) & [OkHttp](https://square.github.io/okhttp/)
*   **Local Storage:**
    *   [Room Database](https://developer.android.com/training/data-storage/room) for caching favorites and notifications.
*   **Image Loading:** [Coil](https://coil-kt.github.io/coil/)
*   **Async Operations:** Kotlin Coroutines & Flow

### Wikipedia Visuals
For driver and constructor profiles, the app fetches summary data from the Wikipedia API. If available, the thumbnail or original image URL from the Wikipedia response is used to display profile pictures.

#### Wikipedia Image Fetch Flow
The app follows this sequence to retrieve and display profile images from Wikipedia:

graph TD
A[UI Component] -->|Requests Image| B[ApiServiceImpl]
B -->|getWikipediaSummary| C[/Wikipedia API/]
C -->|Returns JSON| B

    B --> D{Has Image URL?}
    
    D -->|Yes| E[Extract URL]
    E -->|Pass to Coil| F[SubcomposeAsyncImage]
    F -->|Renders| G((Profile Picture))
    
    D -->|No / Error| H[Default Placeholder]

1.  **Request:** The `ApiServiceImpl` makes a call to `https://en.wikipedia.org/api/rest_v1/page/summary/{id}` using the driver or constructor's Wikipedia ID.
2.  **Extraction:** It parses the JSON response to find the `thumbnail` object and extracts the `source` URL.
3.  **Display:** This URL is passed to a Coil `SubcomposeAsyncImage` composable to fetch and display the image.

### Track Layouts
Each race weekend shows the layout of its own season. The drawings come from [f1-circuits-svg](https://github.com/julesr0y/f1-circuits-svg) by julesr0y, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); their coordinates were rounded. They are stored in `app/src/main/assets/tracks.json`.

### Circuits
The pole and the fastest lap of every race since 1950 come from [F1DB](https://github.com/f1db/f1db), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). They are stored in `app/src/main/assets/laps.json`. The laps of newer races come from the API, so a new record appears without updating the file.

When a layout changes or there is a new circuit, run `python tools/update_tracks.py`. It writes both files, checks that every race has exactly one layout, and writes nothing if one does not.

Nobody has to do it after each race: a [workflow](.github/workflows/update-circuits.yml) runs it every Tuesday and leaves the files in the branch `circuit-data`. The app looks for them there once a week, checks them, and keeps the ones it has if something is wrong.

## Getting Started

### Prerequisites
*   **Android Studio:** Ladybug or newer recommended.
*   **JDK:** Version 17 or higher.
*   **Android SDK:** Target SDK 34, Min SDK 26.

### Installation

1.  **Clone the repository:**
    ```bash
    git clone https://github.com/bautistamasssanti/prog-mobile.git
    ```
2.  **Open in Android Studio:**
    Open the project folder (`prog-mobile`) in Android Studio.
3.  **Add the Firebase configuration:**
    Two files are not in the repository, and the project does not build without them.
    1.  In the [Firebase console](https://console.firebase.google.com/), create a project with an Android app for the package `com.example.motorsportstats`. To use the login, also add your debug SHA-1 and enable Google under **Authentication > Sign-in method**.
    2.  Download `google-services.json` and place it in `app/`.
    3.  Create `app/src/main/res/values/tokens.xml` with the **Web client ID** shown in the Google sign-in provider settings:
        ```xml
        <resources>
            <string name="google" translatable="false">YOUR_WEB_CLIENT_ID</string>
        </resources>
        ```
4.  **Sync Gradle:**
    Allow Android Studio to download dependencies and sync the project.
5.  **Run the App:**
    Select a connected device or emulator and click **Run**.

### Data Sources
*   **F1 Data:** Provided by the [Jolpica/Ergast API](http://api.jolpi.ca/ergast/f1/).
*   **Summaries:** Provided by the [Wikipedia API](https://en.wikipedia.org/api/rest_v1/).

---
