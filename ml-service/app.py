from flask import Flask, request, jsonify
from datetime import datetime, timedelta
import pandas as pd
import numpy as np
import pickle
import os

app = Flask(__name__)

# --- Load Models ---
MODEL_DIR = os.path.dirname(__file__)

try:
    with open(os.path.join(MODEL_DIR, "prophet_model.pkl"), "rb") as f:
        prophet_model = pickle.load(f)
    print("✅ Prophet model loaded.")
except FileNotFoundError:
    print("⚠️ Prophet model not found. Run train_model.py first.")
    prophet_model = None

try:
    with open(os.path.join(MODEL_DIR, "xgboost_model.pkl"), "rb") as f:
        xgb_model = pickle.load(f)
    print("✅ XGBoost model loaded.")
except FileNotFoundError:
    print("⚠️ XGBoost model not found.")
    xgb_model = None


def get_season(month: int) -> int:
    if month in [12, 1, 2]:  return 1
    if month in [3, 4, 5, 6]: return 2
    if month in [7, 8, 9]:   return 3
    return 4


def prepare_xgb_features(dt: datetime, is_festival: int) -> pd.DataFrame:
    """Prepare feature row for XGBoost prediction."""
    dow = dt.weekday()
    month = dt.month
    
    # We don't have real-time lag data in this simple API, so we use heuristic defaults
    # based on the hour to simulate recent load
    base_load = 15000 * 0.45 
    
    features = {
        "hour_of_day": [dt.hour],
        "day_of_week": [dow],
        "month":       [month],
        "season":      [get_season(month)],
        "is_weekend":  [1 if dow >= 5 else 0],
        "is_festival": [is_festival],
        "lag_1h":      [base_load], # Simulated
        "lag_24h":     [base_load],
        "lag_168h":    [base_load]
    }
    return pd.DataFrame(features)


@app.route('/health', methods=['GET'])
def health():
    return jsonify({
        "status": "UP",
        "models": {
            "prophet": prophet_model is not None,
            "xgboost": xgb_model is not None
        }
    })


@app.route('/predict', methods=['GET'])
def predict():
    """
    Predict grid load for a specific datetime.
    Query params:
      - datetime: ISO format string (e.g. 2025-01-15T10:00:00)
      - model: 'prophet' or 'xgboost' (default 'prophet')
      - is_festival: 0 or 1 (default 0)
    """
    dt_str = request.args.get('datetime')
    model_type = request.args.get('model', 'prophet').lower()
    is_festival = int(request.args.get('is_festival', 0))
    
    if not dt_str:
        return jsonify({"error": "Missing 'datetime' parameter"}), 400
        
    try:
        target_dt = datetime.fromisoformat(dt_str)
    except ValueError:
        return jsonify({"error": "Invalid datetime format. Use ISO format."}), 400

    load_kw = 0.0

    if model_type == 'xgboost' and xgb_model is not None:
        features = prepare_xgb_features(target_dt, is_festival)
        load_kw = float(xgb_model.predict(features)[0])
        
    elif prophet_model is not None:
        # Create a single-row dataframe for Prophet
        future = pd.DataFrame({
            'ds': [target_dt],
            'is_festival': [is_festival]
        })
        forecast = prophet_model.predict(future)
        load_kw = float(forecast['yhat'].iloc[0])
        
    else:
        return jsonify({"error": f"Model '{model_type}' not loaded"}), 500

    # Ensure load is within realistic bounds (10% to 100% of 15000)
    load_kw = max(1500.0, min(15000.0, load_kw))

    return jsonify({
        "datetime": target_dt.isoformat(),
        "model_used": model_type,
        "is_festival": is_festival,
        "load_kw": load_kw,
        "capacity_kw": 15000.0,
        "load_percent": round((load_kw / 15000.0) * 100, 1)
    })

if __name__ == '__main__':
    print("🚀 Starting ML Prediction API on port 5000...")
    app.run(host='0.0.0.0', port=5000, debug=True)
