# 🎮 Gesture-Controlled Zombie Survival Game

## 📌 Overview

This project is a **gesture-controlled mobile game** where players interact using real-time hand gestures captured through the device camera.

The system combines **Computer Vision** and **Computer Graphics** to create a touchless gaming experience. Zombies are rendered on screen over the live camera feed, and the player performs actions such as attacking and defending using hand gestures.

---

## 🚀 Features

* Real-time camera-based gameplay
* Hand gesture recognition using MediaPipe
* Gesture-based controls (no touch input)
* Zombie spawning and movement
* Health and score system
* Smooth and responsive gameplay

---

## ✋ Gesture Controls

| Gesture     | Action          |
| ----------- | --------------- |
| Fist        | Attack / Shoot  |
| Open Palm   | Shield / Defend |
| Two Fingers | Special Attack  |

---

## 🏗️ System Architecture

```
Camera → Hand Detection → Gesture Recognition → Game Logic → Rendering → Display
```

### Modules:

* **Camera Module** – Captures real-time frames
* **Gesture Detection** – Extracts hand landmarks using MediaPipe
* **Gesture Recognition** – Classifies gestures
* **Game Logic** – Controls zombies, score, and health
* **Rendering** – Displays game elements on screen

---

## 🛠️ Tech Stack

* **Platform:** Android
* **Language:** Kotlin / Java
* **Gesture Detection:** MediaPipe Hands
* **Rendering:** Android Canvas / OpenGL
* **Version Control:** Git & GitHub

---

## ⚙️ Project Setup

### 1. Clone the Repository

```bash
git clone <repo-link>
```

### 2. Open in Android Studio

* Open Android Studio
* Click **Open Project**
* Select the cloned folder

---

### 3. Sync Project

* Wait for Gradle sync to complete
* Install required SDKs if prompted

---

### 4. Run the App

* Connect Android device or emulator
* Click **Run ▶️**

---

## 📂 Project Structure

```
/app
   /camera        → Camera handling
   /gesture       → Gesture detection & recognition
   /game          → Game logic
   /ui            → UI components
   /utils         → Helper functions
```

---

## 👥 Team Workflow

* Version control managed using GitHub
* Each member works on separate modules
* Feature branches are used for development
* Code is merged after testing

---

## 📅 Development Plan

### 🔹 Phase 1: Foundation

* Setup Android project
* Integrate camera using CameraX
* Implement MediaPipe hand detection

### 🔹 Phase 2: Gesture System

* Extract hand landmarks
* Implement gesture recognition logic
* Stabilize gesture detection

### 🔹 Phase 3: Game Development

* Implement zombie spawning and movement
* Add player health system
* Add scoring system

### 🔹 Phase 4: Integration

* Connect gesture system with game actions
* Integrate rendering with camera feed

### 🔹 Phase 5: Testing & Optimization

* Fix bugs and crashes
* Improve performance (target 30 FPS)
* Test under different lighting conditions

---

## ⚠️ Challenges

* Gesture detection instability
* Lighting variations
* Real-time performance constraints
* Integration of multiple modules

---

## 🔮 Future Improvements

* Voice command integration
* Advanced enemy behavior
* Multiple game modes
* Enhanced visual effects

---

## 📌 Conclusion

This project demonstrates how gesture-based interaction can be used to build immersive applications by combining Computer Vision and Computer Graphics.

---

## 🧑‍💻 Contributors

* Team Members (Add names here)

---

## 📄 License

This project is for academic purposes.
