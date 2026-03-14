# EV Grid Balancer — Java OOP Course Project

## Overview
A comprehensive full-stack project demonstrating Object-Oriented Programming (OOP) principles using a real-world scenario: Smart EV Grid Balancing in India. 

The project intelligently recommends when to charge your EV based on AI-generated time-series load forecasting.

### Architecture
1. **Frontend**: HTML/CSS/JS glassmorphism dashboard (runs directly in browser)
2. **Java Backend**: OOP Core built with Spark Java REST API
3. **Python ML Service**: Flask API running Prophet & XGBoost models on synthetic data

## Object-Oriented Principles Demonstrated
This project is built explicitly to demonstrate the four pillars of OOP. Please refer to the source code under `evgrid/` for detailed comments.

1. **Encapsulation**: 
   - `GridLoad`, `User`, `ChargingStation`, `EVVehicle`. Data is private and strictly accessed through getters/setters or controlled business logic methods (e.g., `user.awardGreenPoints()`).

2. **Inheritance**: 
   - `SmartHomeCharger` (Base Class)
   - `FastCharger` (extends SmartHomeCharger)
   - `SlowCharger` (extends SmartHomeCharger)

3. **Polymorphism**: 
   - `Predictor` interface implemented by `ProphetPredictor`, `XGBoostPredictor`, and `EnsemblePredictor`. The `RecommendationEngine` calls `predictor.predict()` without knowing *which* algorithm is running.
   - Overriding `getChargingRate()` in the charger subclasses.

4. **Abstraction**: 
   - Interfaces like `Predictor`, `ChargingStrategy`, and `Notifier` hide complex implementation details from the rest of the application.

## How to Run the Project

### 1. Start the Machine Learning Service (Python)
Ensure Python 3.9+ is installed.
```bash
cd ml-service
# Install dependencies
pip install flask pandas numpy prophet xgboost scikit-learn

# Training models is already done! (synthetic_grid_data.csv generated)
# Start the Flask API:
python app.py
```
*The ML server will run on `http://localhost:5000`*

### 2. Start the Java Backend
Ensure **Java 17+** and **Apache Maven** are installed.
```bash
cd backend-java
# Compile and run
mvn clean compile exec:java
```
*The Java REST API will run on `http://localhost:4567`*

*(If using an IDE like IntelliJ or Eclipse, simply open the `backend-java/pom.xml` file as a project and run `evgrid.Main.main()`.)*

### 3. Open the Frontend Dashboard
Simply double-click `frontend/login.html` to open it in your web browser. 

* The Login page demonstrates Firebase Auth logic (currently running in Mock mode for demo purposes). Click "Login" or "Signup".
* The dashboard connects to the Java API (`localhost:4567`) which in turn queries the Python ML API (`localhost:5000`).

## Key Features
* 🔋 **Smart Charging Recommendation**: Evaluates grid load and gives a RED/YELLOW/GREEN signal on whether to charge now.
* 📈 **Time-Series ML Forecasting**: Prophet + XGBoost predicts load for the next 24 hours.
* 🗺️ **EV Trip Planner**: Check if your EV can reach a destination and map nearby stations using the Haversine formula over OpenStreetMap coordinates.
* 🎉 **Festival-Aware**: Grid predictions react to Indian festivals (Diwali, Holi, Eid) causing load spikes.
* 🌳 **Eco Impact Tracker**: Estimates kg of CO2 saved compared to a petrol car.
