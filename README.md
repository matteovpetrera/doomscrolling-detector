# 🧠 Doomscrolling Detector  
### *Unhooked From the Smartphone — Leveraging LLM to Detect Attention Traps*

<p align="center">
  A mobile system designed to detect <b>doomscrolling</b> through behavioral metrics, adaptive thresholds, and awareness-oriented feedback.
</p>

---

## 🚀 Overview

Doomscrolling has become one of the most common patterns of problematic social media use: people continue consuming content in an automatic, passive loop, often beyond their original intention.

**Doomscrolling Detector** is a research-driven mobile system that aims to identify this behavior in real time by combining:

- **behavioral interaction metrics**
- **Large Language Models (LLMs)**
- **lightweight digital wellbeing interventions**

Instead of blocking or restricting users, the project explores a different approach:  
**helping people become aware of their ongoing behavior at the right moment.**

---

## ✨ Key Features

### 📱 Real-Time Behavior Tracking
The application monitors user interaction patterns during social media sessions and extracts meaningful behavioral signals such as:

- **Impulsive Scroll Rate**
- **Content Skipped Rate**
- **Interaction Rate**
- **Average Scroll Velocity**
- **Average Watch Time**
- **Depth of Engagement**

### 🧠 LLM-Based Thresholding
The system uses an LLM to support the definition of **personalized detection thresholds** based on previously observed user sessions.

This allows the detector to move beyond static rules and toward a more adaptive, user-centered approach.

### 🔔 Awareness-Oriented Feedback
When a potential doomscrolling episode is detected, the app shows a lightweight overlay designed to promote reflection without being overly disruptive.

Users can choose between actions such as:

- **Learn more**
- **Take a break**
- **Ignore for now**

### ☁️ Cloud Synchronization
Session data and behavioral metrics are synchronized through a cloud database, enabling:

- structured storage of session-level data
- threshold updates over time
- support for longitudinal analysis

---

## 🏗️ System Architecture

The project is built around three main components:

### 1. Mobile App (Android)
Responsible for:

- tracking interaction events
- computing session metrics
- running the real-time detection logic
- showing awareness overlays

### 2. Backend Service
Responsible for:

- preparing session datasets
- prompting the LLM
- generating or updating personalized thresholds

### 3. Cloud Database
Responsible for:

- storing user sessions
- organizing daily data
- synchronizing thresholds and analytics

---

## 🔬 Research Context

This project was developed as part of a Master's thesis in **Software Engineering** at **Politecnico di Torino**.

### Thesis Title
**"Unhooked From the Smartphone: Leveraging Large Language Models to Detect Attention Traps"**

The work lies at the intersection of:

- **Human-Computer Interaction**
- **Digital Wellbeing**
- **Behavioral Analytics**
- **Applied AI**

---

## 🧪 Study Design

The system was evaluated through a **14-day in-the-wild study**, divided into two phases:

### Warm-up Phase (7 days)
During this phase:

- users freely used the app in everyday conditions
- sessions were collected and labeled
- initial personalized thresholds were computed

### Detection Phase (7 days)
During this phase:

- real-time detection was activated
- awareness feedback was shown
- behavioral changes and reflections were observed over time

---

## ❓ Research Questions

The project was guided by three main research questions:

- **RQ1:** Can doomscrolling be characterized through recurring behavioral patterns during real-world social media use?
- **RQ2:** Does awareness-oriented feedback influence users’ reflection on their social media usage during a longitudinal in-the-wild study?
- **RQ3:** Can a Large Language Model support the definition of threshold values for doomscrolling detection based on behavioral metrics?

---

## 📊 Main Contributions

This project contributes to the broader discussion on digital wellbeing by showing that:

- doomscrolling is not only about **time spent**, but also about **how users interact**
- behavioral signals can help identify attention traps in everyday usage
- lightweight interventions may encourage reflection without forcing interruption
- LLMs can support adaptive threshold definition in an interpretable way

---

## 🛠️ Tech Stack

### Mobile
- **Kotlin**
- **Android SDK**
- **Accessibility Service**
- **Overlay-based UI feedback**

### Backend
- **Node.js**
- **Express**

### Cloud
- **Firebase Firestore**

### AI
- **GPT-4.1** for threshold definition
- **GPT-4.1 mini** for coarse content categorization from periodic screenshots

### Data Analysis
- **Python**
- **Pandas**
- **Scikit-learn**
- **Matplotlib**

---

## ⚙️ How It Works

At a high level, the system follows this pipeline:

1. **Capture interaction events** during social media sessions  
2. **Aggregate behavioral metrics** from raw events  
3. **Compute or update personalized thresholds** through the backend  
4. **Evaluate real-time conditions** during ongoing sessions  
5. **Trigger awareness feedback** when a potential doomscrolling pattern is detected  

This design keeps the detection logic both **interpretable** and **adaptive**.

---

## 🎯 Design Philosophy

A central idea behind this project is that problematic digital behavior should not always be addressed through restriction alone.

Instead, this system is built around three principles:

- **Reflection over restriction**
- **Awareness over punishment**
- **Personalization over one-size-fits-all rules**

The goal is not to force users to stop, but to help them notice when they may be slipping into an automatic, unintentional loop.

---

## 📌 Future Work

Possible directions for future development include:

- training specialized models on larger behavioral datasets
- extending the system beyond TikTok-like interaction patterns
- improving personalization strategies across different user profiles
- evaluating long-term effects on digital wellbeing
- refining threshold computation with more robust hybrid AI approaches

---

## 👨‍💻 Author

**Matteo Vincenzo Petrera**  
MSc in Software Engineering  
**Politecnico di Torino**

---

## 📄 License

This project is intended for academic and research purposes.

---

## ⭐ Final Note

This project was born from a simple but important question:

**Can technology help people recognize when technology is capturing too much of their attention?**

This repository represents an attempt to answer that question through a combination of behavioral analysis, human-centered design, and AI-supported adaptation.
