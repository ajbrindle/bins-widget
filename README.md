# Bins Widget for Stockport MBC

An Android Home Screen Widget that displays upcoming bin collection dates and colours for residents of Stockport Metropolitan Borough Council (MBC).

## Features
* **At-a-glance information:** See exactly which bins are due for collection next, right on your home screen.
* **Pagination:** Tap the left (`<`) and right (`>`) arrows on the widget to view future collection weeks.
* **Material Design 3:** Config screen built using Jetpack Compose and Material 3 for a modern Android experience.
* **Powered by Jetpack Glance:** Built using Android's modern declarative UI framework for App Widgets.
* **Auto-Refreshing:** Background syncs ensure your bin collection data stays up to date. Tap the center of the widget to manually trigger a data refresh.

## Setup Instructions
1. Install the application on your Android device.
2. Long-press on an empty area of your Home Screen and select **Widgets**.
3. Find **BinsWidget** in the list and drag it to your Home Screen.
4. The Configuration screen will appear.
5. Enter your unique **Bins ID**.
    * *How to find your ID:* Go to the Stockport MBC bin collection page for your address (e.g., `https://myaccount.stockport.gov.uk/bin-collections/show/100011526226`). Your ID is the number at the end of the URL (e.g., `100011526226`).
6. Tap **Save Configuration**. The widget will automatically load your upcoming bin collections.

## Tech Stack
* **Language:** Kotlin
* **UI Framework:** Jetpack Compose & Jetpack Glance (App Widgets)
* **Background Processing:** Android WorkManager
* **Data Storage:** Jetpack DataStore (Preferences)
* **Networking:** Standard `java.net.HttpURLConnection`

## Building from source
This project uses Gradle. To build the project, open it in Android Studio or run the following command from the root directory:
```bash
./gradlew assembleDebug
```
