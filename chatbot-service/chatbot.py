# -*- coding: utf-8 -*-
"""
EV Grid Balancer - AI Chatbot Service
======================================
SDK  : groq  (pip install groq)
Model: llama3-8b-8192
Port : 5001
"""

from flask import Flask, request, jsonify
from flask_cors import CORS
from datetime import datetime
import requests
import os

from groq import Groq

app = Flask(__name__)
CORS(app)

# -----------------------------------------------------------------------
# Config
# -----------------------------------------------------------------------
JAVA_API   = os.environ.get("JAVA_API_URL",  "http://localhost:4567/api")
GROQ_API_KEY = os.environ.get("GROQ_API_KEY", "")
MODEL      = "llama-3.1-8b-instant"

# Initialise client once (if key is set)
_client = Groq(api_key=GROQ_API_KEY) if GROQ_API_KEY else None

# -----------------------------------------------------------------------
# Java backend helpers
# -----------------------------------------------------------------------

def safe_get(url, params=None, timeout=8):
    try:
        r = requests.get(url, params=params, timeout=timeout)
        r.raise_for_status()
        return r.json()
    except Exception as e:
        print(f"[WARN] GET {url} -> {e}")
        return None

def safe_post(url, body, timeout=8):
    try:
        r = requests.post(url, json=body, timeout=timeout)
        r.raise_for_status()
        return r.json()
    except Exception as e:
        print(f"[WARN] POST {url} -> {e}")
        return None

def fetch_grid_snapshot():
    grid = safe_get(f"{JAVA_API}/grid/current")
    rec  = safe_get(f"{JAVA_API}/recommendation", {"charger": "smart"})
    wins = safe_get(f"{JAVA_API}/windows",        {"count": 3})
    return grid, rec, wins

def fetch_stations(lat, lng, radius=200):
    return safe_get(f"{JAVA_API}/stations",
                    {"lat": lat, "lng": lng, "radius": radius}) or []

def fetch_forecast():
    return safe_get(f"{JAVA_API}/grid/forecast", {"hours": 24}) or []

def plan_trip(cur_lat, cur_lng, dest_lat, dest_lng,
              battery_pct, battery_kwh=40.5, range_per_kwh=7.0):
    body = {
        "currentLat":       cur_lat,
        "currentLng":       cur_lng,
        "destLat":          float(dest_lat),
        "destLng":          float(dest_lng),
        "currentChargeKWh": (float(battery_pct) / 100.0) * battery_kwh,
        "batteryKWh":       battery_kwh,
        "rangePerKWh":      range_per_kwh,
    }
    return safe_post(f"{JAVA_API}/range", body)

# -----------------------------------------------------------------------
# Prompt builder  (injects all live data into a single text block)
# -----------------------------------------------------------------------

def build_prompt(message, grid, rec, wins, forecast, stations,
                 trip=None, battery_pct=None, battery_kwh=40.5):

    now = datetime.now().strftime("%A, %d %B %Y  %H:%M IST")

    lines = [
        "You are an intelligent EV Grid Assistant embedded in a smart EV charging dashboard.",
        "Answer ONLY using the real-time data below. Be concise, friendly, practical.",
        "Use emojis sparingly. Always end with a concrete actionable tip.",
        "",
        f"Current time: {now}",
        "",
    ]

    # Grid status
    if grid:
        lines += [
            "== LIVE GRID STATUS ==",
            f"Load        : {grid.get('loadKW','?')} kW  ({grid.get('loadPercent','?')}%)",
            f"Level       : {grid.get('levelDisplay','?')}",
            f"Capacity    : {grid.get('maxCapacityKW', 15000)} kW",
            f"Festival    : {grid.get('isFestival', False)} ({grid.get('festivalName','none')})",
            f"Alert       : {grid.get('alertLevel','NONE')} - {grid.get('alertMessage','')}",
            f"Grid advice : {grid.get('advice','')}",
            "",
        ]
    else:
        lines += ["== GRID STATUS: backend offline ==", ""]

    # Charging recommendation
    if rec:
        now_flag = rec.get("shouldChargeNow", False)
        lines += [
            "== CHARGING RECOMMENDATION ==",
            f"Charge now  : {'YES' if now_flag else 'NO'}",
            f"Reason      : {rec.get('advice', '')}",
            f"Rate        : {rec.get('recommendedRateKW','?')} kW",
            f"Best window : {rec.get('nextOptimalWindow','?')}",
            f"Green bonus : +{rec.get('estimatedGreenPointsBonus', 0)} pts",
            "",
        ]

    # Optimal charging windows
    if wins:
        lines.append("== BEST WINDOWS TODAY ==")
        for w in wins:
            lines.append(
                f"  {w.get('timeRange','?')}  |  avg {w.get('avgLoadPercent','?')}%"
                f"  ({w.get('level','?')})  +{w.get('greenPointsBonus',0)} pts"
            )
        lines.append("")

    # 24-h forecast summary
    if forecast:
        low  = [f"{e['hour']}:00" for e in forecast if e.get("level") == "LOW"]
        high = [f"{e['hour']}:00" for e in forecast if e.get("level") == "HIGH"]
        lines += [
            "== 24-HOUR FORECAST ==",
            f"Best hours (low load)  : {', '.join(low)  or 'none today'}",
            f"Avoid hours (high load): {', '.join(high) or 'none today'}",
            "",
        ]

    # Nearest EV stations
    if stations:
        lines.append("== NEAREST EV STATIONS ==")
        for s in stations[:6]:
            avail = s.get('availablePorts', '?')
            total = s.get('totalPorts', '?')
            price = s.get('pricePerKWh', '?')
            dist  = s.get('distanceKm', '?')
            speed = s.get('speedKW', '?')
            lines.append(
                f"  {s['name']} | {s['type']} | {speed} kW | "
                f"{avail}/{total} ports | Rs.{price}/kWh | {dist} km"
            )
        lines.append("")

    # Trip feasibility (only when user gave battery% + destination)
    if trip and battery_pct is not None:
        can = trip.get("canReach", False)
        kwh = round((float(battery_pct) / 100.0) * battery_kwh, 1)
        lines += [
            "== TRIP FEASIBILITY ==",
            f"Battery     : {battery_pct}%  -> {kwh} kWh",
            f"Range avail : {trip.get('currentRangeKm','?')} km",
            f"Distance    : {trip.get('distanceKm','?')} km",
            f"Can reach   : {'YES' if can else 'NO'}",
            f"Detail      : {trip.get('message','')}",
        ]
        nearby = trip.get("nearbyStations") or []
        if nearby:
            cnt = trip.get("nearbyStationsCount", 0)
            lines.append(f"Stations at destination ({cnt}):")
            for s in nearby[:3]:
                lines.append(
                    f"  {s['name']} | {s['type']} | "
                    f"{s.get('availablePorts','?')} ports | {s.get('distanceKm','?')} km"
                )
        lines.append("")

    lines += ["---", f"User question: {message}"]
    return "\n".join(lines)

# -----------------------------------------------------------------------
# Groq call
# -----------------------------------------------------------------------

def call_groq(prompt: str, history: list) -> str:
    if not _client:
        raise RuntimeError("GROQ_API_KEY environment variable not set")

    messages = []
    
    for h in history[-6:]:      # keep last 6 turns for context window
        role = "user" if h.get("role") == "user" else "assistant"
        messages.append({"role": role, "content": h.get("text", "")})
    
    # Current enriched prompt as the latest user turn
    messages.append({"role": "user", "content": prompt})

    resp = _client.chat.completions.create(
        model=MODEL,
        messages=messages,
        temperature=0.35,
        max_tokens=800,
    )
    return resp.choices[0].message.content

# -----------------------------------------------------------------------
# Fallback  (used when Groq is unreachable)
# -----------------------------------------------------------------------
def fallback_response(message, grid, rec, stations, trip):
    msg = message.lower()

    if any(k in msg for k in ("charge", "load", "now", "good time", "when")):
        if grid:
            pct   = grid.get("loadPercent", "?")
            level = grid.get("levelDisplay", "Unknown")
            if rec and rec.get("shouldChargeNow"):
                rate = rec.get("recommendedRateKW", "?")
                return (
                    f"Grid load is {pct}% ({level}) -- YES, good time to charge!\n"
                    f"Recommended rate: {rate} kW\n\n"
                    f"Tip: Use Auto Smart Charge to let the system pick the best moment."
                )
            else:
                window = rec.get("nextOptimalWindow", "later tonight") if rec else "later tonight"
                return (
                    f"Grid load is {pct}% ({level}) -- Not ideal right now.\n"
                    f"Best window: {window}\n\n"
                    f"Tip: Schedule charging for the next low-load window to earn Green Points."
                )

    if any(k in msg for k in ("station", "nearest", "nearby", "charging point", "charger")):
        if stations:
            top3 = [f"{s['name']} ({s.get('distanceKm','?')} km)" for s in stations[:3]]
            return "Nearest EV stations:\n- " + "\n- ".join(top3)
        return "No stations found nearby. Check the Stations Map tab."

    if any(k in msg for k in ("reach", "range", "battery", "destination", "trip", "travel", "far", "distance", "km")):
        if trip:
            can  = trip.get("canReach", False)
            km   = trip.get("currentRangeKm", "?")
            dist = trip.get("distanceKm", "?")
            tag  = "YES -- You can reach the destination." if can else "NO -- Insufficient charge."
            return f"{tag}\nRange available: {km} km | Distance needed: {dist} km"
        return (
            "Tell me your battery % and destination coordinates to check trip feasibility!\n"
            "Fill in the vehicle panel below the quick-action chips."
        )

    if any(k in msg for k in ("forecast", "best time", "window", "schedule", "peak")):
        if rec:
            pct = grid.get("loadPercent", "?") if grid else "?"
            return (
                f"Best charging window today: {rec.get('nextOptimalWindow','?')}\n"
                f"Current grid load: {pct}%\n\n"
                f"Tip: Check the Load Forecast tab for a full 24-hour heatmap."
            )

    return (
        "AI engine is temporarily unavailable (fallback mode).\n"
        "You can still use: charging advice, grid status, stations, trip planning "
        "via the quick-action chips above."
    )

# -----------------------------------------------------------------------
# POST /chat
# -----------------------------------------------------------------------
@app.route("/chat", methods=["POST"])
def chat():
    data = request.get_json(force=True)

    message       = data.get("message", "").strip()
    history       = data.get("history", [])
    user_lat      = float(data.get("lat",         28.6315))
    user_lng      = float(data.get("lng",         77.2167))
    battery_pct   = data.get("batteryPct")          # optional
    dest_lat      = data.get("destLat")             # optional
    dest_lng      = data.get("destLng")             # optional
    battery_kwh   = float(data.get("batteryKWh",   40.5))
    range_per_kwh = float(data.get("rangePerKWh",  7.0))

    if not message:
        return jsonify({"error": "Empty message"}), 400

    # Fetch live data from Java backend
    grid, rec, wins = fetch_grid_snapshot()
    forecast        = fetch_forecast()
    stations        = fetch_stations(user_lat, user_lng)

    trip = None
    if battery_pct is not None and dest_lat is not None and dest_lng is not None:
        trip = plan_trip(
            user_lat, user_lng,
            dest_lat, dest_lng,
            battery_pct, battery_kwh, range_per_kwh,
        )

    prompt = build_prompt(
        message, grid, rec, wins, forecast, stations,
        trip=trip, battery_pct=battery_pct, battery_kwh=battery_kwh,
    )

    try:
        reply = call_groq(prompt, history)
    except Exception as e:
        print(f"[ERROR] Groq failed: {e}")
        reply = fallback_response(message, grid, rec, stations, trip)

    return jsonify({
        "reply":     reply,
        "gridData":  grid,      
        "recData":   rec,       
        "tripData":  trip,      
        "timestamp": datetime.now().isoformat(),
    })

# -----------------------------------------------------------------------
# GET /health
# -----------------------------------------------------------------------
@app.route("/health", methods=["GET"])
def health():
    java_ok = safe_get(f"{JAVA_API}/health") is not None
    return jsonify({
        "status":      "UP",
        "model":       MODEL,
        "sdk":         "groq",
        "groqKey":     bool(GROQ_API_KEY),
        "javaBackend": java_ok,
        "timestamp":   datetime.now().isoformat(),
    })

if __name__ == "__main__":
    print(f"  SDK    : groq  |  Model: {MODEL}")
    app.run(host="0.0.0.0", port=5001, debug=False)