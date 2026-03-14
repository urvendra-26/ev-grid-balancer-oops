"""
train_model.py
──────────────
Trains two models on the synthetic grid load data:

1. Prophet   — captures trend + weekly + yearly seasonality
2. XGBoost   — uses engineered features (hour, dow, month, season, festival, lags)

Both models are saved as pickle files for the Flask API to load.
"""

import pandas as pd
import numpy as np
import pickle
import os

print("📦 Loading libraries...")

from prophet import Prophet
import xgboost as xgb
from sklearn.preprocessing import LabelEncoder
from sklearn.metrics import mean_absolute_error, mean_squared_error
from sklearn.model_selection import train_test_split

DATA_PATH   = os.path.join(os.path.dirname(__file__), "synthetic_grid_data.csv")
MODEL_DIR   = os.path.dirname(__file__)
MAX_CAP     = 15000.0


# ── 1. Load Data ──────────────────────────────────────────────────────────────
def load_data() -> pd.DataFrame:
    df = pd.read_csv(DATA_PATH, parse_dates=["datetime"])
    df = df.sort_values("datetime").reset_index(drop=True)
    print(f"✅ Loaded {len(df)} rows from {DATA_PATH}")
    return df


# ── 2. Train Prophet ──────────────────────────────────────────────────────────
def train_prophet(df: pd.DataFrame):
    print("\n🔮 Training Prophet model...")

    prophet_df = df[["datetime", "load_kw"]].rename(columns={
        "datetime": "ds", "load_kw": "y"
    })

    model = Prophet(
        daily_seasonality=True,
        weekly_seasonality=True,
        yearly_seasonality=True,
        seasonality_mode="multiplicative",
        changepoint_prior_scale=0.05,
    )

    # Add festival as regressor
    model.add_regressor("is_festival")

    prophet_df_with_reg = prophet_df.copy()
    prophet_df_with_reg["is_festival"] = df["is_festival"].values

    model.fit(prophet_df_with_reg)

    # Evaluate on last 30 days
    cutoff    = df["datetime"].max() - pd.Timedelta(days=30)
    train_end = df[df["datetime"] <= cutoff]
    test_part = df[df["datetime"] > cutoff]

    future = model.make_future_dataframe(periods=len(test_part), freq="h")
    future["is_festival"] = 0  # approximate for evaluation
    forecast = model.predict(future)

    preds = forecast.tail(len(test_part))["yhat"].values
    actuals = test_part["load_kw"].values
    mae  = mean_absolute_error(actuals, preds)
    rmse = np.sqrt(mean_squared_error(actuals, preds))
    print(f"   Prophet eval  — MAE: {mae:.2f} kW | RMSE: {rmse:.2f} kW")

    path = os.path.join(MODEL_DIR, "prophet_model.pkl")
    with open(path, "wb") as f:
        pickle.dump(model, f)
    print(f"   Model saved → {path}")
    return model


# ── 3. Train XGBoost ─────────────────────────────────────────────────────────
def train_xgboost(df: pd.DataFrame):
    print("\n🌳 Training XGBoost model...")

    FEATURES = ["hour_of_day", "day_of_week", "month", "season",
                "is_weekend", "is_festival", "lag_1h", "lag_24h", "lag_168h"]
    TARGET   = "load_kw"

    X = df[FEATURES].fillna(0)
    y = df[TARGET]

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.15, shuffle=False  # time-series: no shuffle
    )

    model = xgb.XGBRegressor(
        n_estimators=300,
        max_depth=6,
        learning_rate=0.05,
        subsample=0.8,
        colsample_bytree=0.8,
        random_state=42,
        n_jobs=-1,
    )
    model.fit(X_train, y_train,
              eval_set=[(X_test, y_test)],
              verbose=False)

    preds   = model.predict(X_test)
    mae     = mean_absolute_error(y_test, preds)
    rmse    = np.sqrt(mean_squared_error(y_test, preds))
    print(f"   XGBoost eval — MAE: {mae:.2f} kW | RMSE: {rmse:.2f} kW")

    # Feature importance
    importance = dict(zip(FEATURES, model.feature_importances_))
    top = sorted(importance.items(), key=lambda x: -x[1])[:5]
    print("   Top features:", ", ".join(f"{k}={v:.3f}" for k, v in top))

    path = os.path.join(MODEL_DIR, "xgboost_model.pkl")
    with open(path, "wb") as f:
        pickle.dump(model, f)
    print(f"   Model saved → {path}")
    return model


# ── 4. Train Classifier (Load Level) ─────────────────────────────────────────
def train_classifier(df: pd.DataFrame):
    """XGBoost classifier to predict LOW/MEDIUM/HIGH directly."""
    print("\n🔖 Training Load Level Classifier...")

    FEATURES = ["hour_of_day", "day_of_week", "month", "season",
                "is_weekend", "is_festival"]
    TARGET   = "load_level"

    le = LabelEncoder()
    y = le.fit_transform(df[TARGET])
    X = df[FEATURES].fillna(0)

    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.15, shuffle=False)

    clf = xgb.XGBClassifier(
        n_estimators=200, max_depth=5, learning_rate=0.1,
        random_state=42, n_jobs=-1,
    )
    clf.fit(X_train, y_train)
    acc = (clf.predict(X_test) == y_test).mean()
    print(f"   Classifier accuracy: {acc*100:.1f}%")

    path_clf = os.path.join(MODEL_DIR, "classifier_model.pkl")
    path_le  = os.path.join(MODEL_DIR, "label_encoder.pkl")
    with open(path_clf, "wb") as f: pickle.dump(clf, f)
    with open(path_le, "wb")  as f: pickle.dump(le, f)
    print(f"   Classifier saved → {path_clf}")
    return clf, le


if __name__ == "__main__":
    print("=" * 55)
    print("   EV Grid Balancer — ML Model Training")
    print("=" * 55)

    df = load_data()

    prophet_model     = train_prophet(df)
    xgb_model         = train_xgboost(df)
    clf, le           = train_classifier(df)

    print("\n✅ All models trained and saved successfully!")
    print("   prophet_model.pkl   — Time-series forecasting")
    print("   xgboost_model.pkl   — Feature-based regression")
    print("   classifier_model.pkl — Load level classification")
    print("\nRun 'python app.py' to start the Flask prediction API.")
