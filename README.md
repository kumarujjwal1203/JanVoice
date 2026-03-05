**JanVoice** is a community-driven Android application designed to empower citizens by providing a platform to report and track local infrastructure and civic issues. Whether it's a pothole, a water leakage, or a power outage, JanVoice ensures your voice is heard and the progress is visible.

---

## 🚀 Features

### 👤 User Authentication
*   **Secure Sign-up & Login:** Built with Firebase Authentication.
*   **Forgot Password:** Integrated email-based password recovery.
*   **Profile Management:** Custom profiles with stats, bios, and editable profile pictures.

### 📝 Problem Reporting
*   **Create Reports:** Easily post issues with titles, descriptions, categories, and locations.
*   **Image Uploads:** Attach real-time photos of the problem using Firebase Storage.
*   **Edit/Delete:** Full control over your own reports.

### 🤝 Community Interaction
*   **Voting System:** Support reports, mark them as urgent, or indicate non-support.
*   **Comments:** Discuss issues directly on the post to provide more context or updates.
*   **Priority Meter:** Issues are ranked based on community urgency and support.

### 📊 Real-time Tracking
*   **Status Updates:** Track if a report is `Pending`, `In Progress`, or `Resolved`.
*   **Timeline View:** A detailed history of every action taken on a report.
*   **Notifications:** Get notified instantly when your report status changes or someone comments.

---

## 🛠 Tech Stack

*   **Language:** [Kotlin](https://kotlinlang.org/)
*   **Architecture:** MVVM (Model-View-ViewModel)
*   **Database:** [Firebase Firestore](https://firebase.google.com/docs/firestore) (Real-time NoSQL)
*   **Storage:** [Firebase Storage](https://firebase.google.com/docs/storage) (For images)
*   **Auth:** [Firebase Authentication](https://firebase.google.com/docs/auth)
*   **UI Components:** Material Design 3, ViewBinding, Navigation Component.
*   **Image Loading:** [Glide](https://github.com/bumptech/glide)
*   **Async Processing:** Kotlin Coroutines & Flow.

---

## 📸 Screenshots

| Splash Screen | Home Feed | Report Details | Profile |
|---|---|---|---|
| <img src="https://via.placeholder.com/200x400?text=Splash+Screen" width="200"/> | <img src="https://via.placeholder.com/200x400?text=Home+Feed" width="200"/> | <img src="https://via.placeholder.com/200x400?text=Details" width="200"/> | <img src="https://via.placeholder.com/200x400?text=Profile" width="200"/> |

*(Note: Replace placeholders with your actual app screenshots after hosting them)*

---

## ⚙️ Installation & Setup

1.  **Clone the repository:**
    ```bash
    git clone https://github.com/YOUR_USERNAME/JanVoice.git
    ```
2.  **Open in Android Studio:**
    Open the cloned folder and let Gradle sync.
3.  **Firebase Setup:**
    *   Create a project on [Firebase Console](https://console.firebase.google.com/).
    *   Add an Android App with package name `com.example.janvoice`.
    *   Download `google-services.json` and place it in the `app/` directory.
    *   Enable **Email/Password** Auth, **Firestore**, and **Storage**.
4.  **Run the App:**
    Connect your device or emulator and click **Run**.

---

## 📂 Project Structure

```text
com.example.janvoice
├── adapter        # RecyclerView Adapters (Problems, Comments, Timeline)
├── model          # Data Classes (User, Problem, Notification)
├── repository     # Firebase Logic & Data Source
├── ui
│   ├── activities # Entry points (Main, Auth, Splash)
│   └── fragments  # UI Screens (Home, Profile, Create, Details)
├── utils          # Helper classes (Resource, ImageUtils)
└── viewmodel      # Logic & State Management
```

---

## 🤝 Contributing

Contributions are welcome! If you'd like to improve the app:
1. Fork the Project.
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`).
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`).
4. Push to the Branch (`git push origin feature/AmazingFeature`).
5. Open a Pull Request.

---

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.

---

**JanVoice** — *Empowering Citizens, Improving Cities.*
