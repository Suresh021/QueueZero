# 🎟️ QueueZero - Virtual Queue Manager

> **Stop standing in line. Get a token, go about your day, and leave home exactly when it's time.** ⏰

QueueZero is a console-based Java application that replaces physical queues at hospitals, banks and government offices with a smart virtual queue. It tells every customer **when their turn will come** and **when they should leave home**, based on their own travel time.

---

## 📌 Table of Contents

- [🚨 The Problem](#-the-problem)
- [💡 The Solution](#-the-solution)
- [✨ Features](#-features)
- [🛠️ Tech Stack](#️-tech-stack)
- [📋 Requirements](#-requirements)
- [🚀 How to Run](#-how-to-run)
- [🎮 Quick Demo](#-quick-demo)
- [🧠 How It Works](#-how-it-works)
- [📁 Project Structure](#-project-structure)
- [🔮 Future Improvements](#-future-improvements)
- [👤 Author](#-author)

---

## 🚨 The Problem

People lose hours standing in lines at hospitals, banks and offices. They can't leave, because they might miss their turn, and they have no idea how long the wait will be.

## 💡 The Solution

QueueZero lets a customer take a token remotely and gives them:

- 📍 their **position** in the queue
- ⏱️ a **live wait estimate**
- 🚗 a personal **"leave home at" time**, calculated from their travel time
- 📱 an **alert** when it's time to go

---

## ✨ Features

| Feature | Description |
|---------|-------------|
| 🏥 **Multiple departments** | Hospital OPD, Bank Services and Passport Office, each with its own counters |
| 🎫 **Token system** | Unique token IDs such as `OPD-001`, `BNK-014` |
| 🚑 **Priority queueing** | Emergency, Senior citizen / disabled and Normal categories |
| ⚖️ **Fairness (ageing)** | Priority customers go ahead, but long-waiting normal customers are never starved |
| 🎯 **Smart wait estimate** | Simulates every counter forward instead of just multiplying people by an average |
| 🚗 **Leave-by time** | Travel time plus a 5-minute safety buffer |
| 📱 **Simulated SMS alerts** | Fires once when it's time to leave, and again when it's your turn |
| 🧠 **Self-learning** | Average service time updates itself from real service durations |
| 👩‍💼 **Staff controls** | Call next, complete service, skip no-shows |
| ❌ **Cancel tokens** | Free up your slot if your plans change |
| 📊 **Live board and statistics** | See counters, who's next, and daily totals |
| ⏩ **Demo clock** | Jump time forward to simulate a whole day in a minute |
| 💾 **Auto-save** | State is saved to `queuezero.dat` on exit and loaded on start |

---

## 🛠️ Tech Stack

- ☕ **Java** (core Java only, no external libraries)
- 📦 Java Collections, `java.time`, and Serialization for persistence
- 🖥️ Console (text menu) interface

---

## 📋 Requirements

- ☕ **Java JDK 8 or newer**

Check your version:

```bash
java -version
javac -version
```

No JDK? Download one free from [Adoptium](https://adoptium.net).

---

## 🚀 How to Run

```bash
# 1️⃣ Clone the repository
git clone https://github.com/Suresh021/<your-repo-name>.git
cd <your-repo-name>

# 2️⃣ Compile
javac QueueZero.java

# 3️⃣ Run
java QueueZero
```

> 💡 Replace `<your-repo-name>` with the name of your repository.

---

## 🎮 Quick Demo

1. Choose **`1`** → pick a service → enter name, phone, travel time and category.
2. Add 3 or 4 more customers the same way.
3. Choose **`2`** → enter a token ID (e.g. `OPD-003`) to see the wait estimate and leave-by time.
4. Choose **`4`** → call the next customer to a counter.
5. Choose **`8`** → jump the clock forward 20 minutes and watch the SMS alerts appear.
6. Choose **`5`** → complete service and watch the average service time adapt.
7. Choose **`7`** for the live board and **`9`** for statistics.
8. Choose **`0`** → save and exit.

### 🖥️ Menu

```
--- Customer ---          --- Staff ---
1. Take a token           4. Call next customer
2. Check my token         5. Complete current service
3. Cancel my token        6. Skip (no-show)
--- General ---
7. Live board   8. Advance time (demo)   9. Statistics   0. Save & exit
```

### 📱 Sample Output

```
Token issued: OPD-003  (Hospital OPD)
Name: Meena | Category: NORMAL | Status: WAITING
People ahead of you: 2
Estimated turn: 19:55  (about 7 min from now)
Leave home at: 19:20  (travel 30 min + 5 min buffer)

[SMS to 9993] Hi Meena, token OPD-003: time to leave now! Your turn is around 19:55.
```

---

## 🧠 How It Works

### 🎯 Wait estimation

Rather than `people ahead × average time`, QueueZero **simulates the counters**:

1. Work out when each counter becomes free (busy counters finish after the average service time).
2. Walk through the waiting list in order, giving each person to the earliest free counter.
3. When it reaches your token, that counter's free time is your **estimated start time**.

### ⚖️ Priority with fairness

Each token gets a ranking time equal to its arrival time minus a priority bonus:

| Category | Bonus |
|----------|-------|
| 🚑 Emergency | 120 min |
| 👴 Senior / disabled | 15 min |
| 🙂 Normal | 0 min |

Priority customers jump ahead, but a normal customer who has waited long enough eventually outranks a newly arrived senior. Nobody waits forever.

### 🚗 Leave-by time

```
leave-by = estimated start − (travel time + 5 min buffer)
```

### 🧠 Self-learning service time

After every completed service:

```
new average = 0.7 × old average + 0.3 × actual duration
```

so estimates improve as the day goes on.

---

## 📁 Project Structure

```
📦 QueueZero
 ┣ 📄 QueueZero.java   ← the complete application (single file)
 ┣ 📄 README.md
 ┗ 📄 .gitignore
```

Inside `QueueZero.java`:

- `Priority`, `Status`: enums for token category and state
- `Token`: a customer's ticket
- `ServiceQueue`: one department with its counters, estimation and serving logic
- `State`: everything saved to disk
- Menu and helper methods for the console interface

---

## 🔮 Future Improvements

- 🖼️ JavaFX / Swing graphical interface
- 🌐 Spring Boot REST API with a web or mobile front end
- 🗄️ MySQL / PostgreSQL database instead of file storage
- 📲 Real SMS / WhatsApp alerts (Twilio)
- ⏳ Automatic no-show timeout
- 📍 Live travel time from a maps API
- 📈 Admin analytics dashboard

---

## 👤 Author

Made with ☕ and ❤️ by **[Suresh021](https://github.com/Suresh021)**

⭐ If you like this project, give it a star!
