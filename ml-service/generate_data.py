"""
generate_data.py
─────────────────
Generates 2 years of synthetic hourly grid load data for India.
Features used for ML training:
  - hour_of_day (0-23)
  - day_of_week (0=Mon, 6=Sun)
  - month (1-12)
  - season (1=Winter, 2=Summer, 3=Monsoon, 4=Autumn)
  - is_festival (0/1)
  - is_weekend (0/1)
  - lag_1h, lag_24h (autoregressive features for XGBoost)

Output: synthetic_grid_data.csv
"""

import pandas as pd
import numpy as np
from datetime import datetime, timedelta
import os

# ── Festival dates (simplified fixed dates for demo) ─────────────────────────
FESTIVALS = {
    # MM-DD format
    "01-01": ("New Year",         1.30),
    "01-26": ("Republic Day",     1.10),
    "03-13": ("Holika Dahan",     1.15),
    "03-14": ("Holi",             1.20),
    "03-30": ("Eid-ul-Fitr",      1.12),
    "04-14": ("Baisakhi",         1.10),
    "06-07": ("Eid-ul-Adha",      1.12),
    "08-15": ("Independence Day", 1.10),
    "08-26": ("Janmashtami",      1.12),
    "09-07": ("Ganesh Chaturthi", 1.18),
    "09-17": ("Ganesh Visarjan",  1.20),
    "10-02": ("Gandhi Jayanti",   1.08),
    "10-18": ("Dhanteras",        1.22),
    "10-19": ("Chhoti Diwali",    1.28),
    "10-20": ("Diwali",           1.40),
    "10-21": ("Diwali",           1.35),
    "10-22": ("Bhai Dooj",        1.20),
    "11-15": ("Guru Nanak",       1.10),
    "12-25": ("Christmas",        1.25),
}

MAX_CAPACITY_KW = 15000.0
SEED = 42
np.random.seed(SEED)


def get_season(month: int) -> int:
    """Return season code: 1=Winter, 2=Summer, 3=Monsoon, 4=Autumn"""
    if month in [12, 1, 2]:  return 1  # Winter
    if month in [3, 4, 5, 6]: return 2  # Summer
    if month in [7, 8, 9]:   return 3  # Monsoon
    return 4  # Autumn (Oct-Nov)


def hourly_pattern(hour: int) -> float:
    """Indian grid load pattern by hour (as % of base)"""
    patterns = {
        0: -18, 1: -20, 2: -22, 3: -22, 4: -18, 5: -12,
        6: -5,  7: 2,   8: 8,   9: 12,  10: 14, 11: 13,
        12: 8,  13: 6,  14: 5,  15: 4,  16: 5,  17: 10,
        18: 16, 19: 22, 20: 24, 21: 20, 22: 12, 23: 2
    }
    return patterns.get(hour, 0)


def seasonal_boost(month: int) -> float:
    """Seasonal load boost (India)"""
    boosts = {1: -2, 2: 0, 3: 8, 4: 12, 5: 18, 6: 16,
              7: 5,  8: 5, 9: 8, 10: 5, 11: 2, 12: 0}
    return boosts.get(month, 0)


def generate_row(dt: datetime) -> dict:
    hour    = dt.hour
    dow     = dt.weekday()   # 0=Monday
    month   = dt.month
    is_weekend = 1 if dow >= 5 else 0

    # Base load: 45% of capacity
    base_pct = 45.0

    # Add patterns
    base_pct += hourly_pattern(hour)
    base_pct += seasonal_boost(month)
    base_pct += 7 if not is_weekend else 4  # Weekday industrial load

    # Festival boost
    key = dt.strftime("%m-%d")
    is_festival = 1 if key in FESTIVALS else 0
    festival_multiplier = FESTIVALS[key][1] if is_festival else 1.0
    festival_name = FESTIVALS[key][0] if is_festival else ""

    base_pct *= festival_multiplier

    # Gaussian noise ±4%
    noise = np.random.normal(0, 4.0)
    load_pct = np.clip(base_pct + noise, 12.0, 97.0)

    load_kw = (load_pct / 100.0) * MAX_CAPACITY_KW

    return {
        "datetime":       dt.isoformat(),
        "hour_of_day":    hour,
        "day_of_week":    dow,
        "month":          month,
        "season":         get_season(month),
        "is_weekend":     is_weekend,
        "is_festival":    is_festival,
        "festival_name":  festival_name,
        "load_kw":        round(load_kw, 2),
        "load_percent":   round(load_pct, 2),
        "max_capacity_kw": MAX_CAPACITY_KW,
    }


def generate_dataset(start_date: str = "2024-01-01",
                     end_date:   str = "2025-12-31") -> pd.DataFrame:
    start = datetime.fromisoformat(start_date)
    end   = datetime.fromisoformat(end_date)

    rows = []
    current = start
    while current <= end:
        rows.append(generate_row(current))
        current += timedelta(hours=1)

    df = pd.DataFrame(rows)

    # Add lag features (for XGBoost)
    df["lag_1h"]  = df["load_kw"].shift(1).fillna(df["load_kw"].mean())
    df["lag_24h"] = df["load_kw"].shift(24).fillna(df["load_kw"].mean())
    df["lag_168h"]= df["load_kw"].shift(168).fillna(df["load_kw"].mean())  # 1 week

    # Add load level label
    df["load_level"] = df["load_percent"].apply(
        lambda x: "LOW" if x < 40 else ("MEDIUM" if x < 70 else "HIGH")
    )

    return df


if __name__ == "__main__":
    print("🔄 Generating synthetic grid load data...")
    df = generate_dataset("2024-01-01", "2025-12-31")

    out_path = os.path.join(os.path.dirname(__file__), "synthetic_grid_data.csv")
    df.to_csv(out_path, index=False)

    print(f"✅ Dataset generated: {len(df)} hourly rows")
    print(f"   Saved to: {out_path}")
    print(f"\n📊 Data summary:")
    print(f"   Load range: {df['load_kw'].min():.0f} – {df['load_kw'].max():.0f} kW")
    print(f"   Load %  range: {df['load_percent'].min():.1f}% – {df['load_percent'].max():.1f}%")
    print(f"\n   Load level distribution:")
    print(df["load_level"].value_counts().to_string())
    print(f"\n   Festival days: {df[df['is_festival']==1]['festival_name'].nunique()} unique festivals")
    print(f"   Festival rows: {df['is_festival'].sum()} hours")
