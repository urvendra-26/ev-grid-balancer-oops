/**
 * chatbot.js  —  EV Grid Balancer AI Chatbot Widget
 * =====================================================
 * Talks to the Python chatbot-service on port 5001.
 * Sends real-time context (battery %, destination) with every message.
 */

const CHATBOT_API = "http://localhost:5001";

// ── State ──────────────────────────────────────────────────────────────────
const chatState = {
    history:     [],          // [{role, text}]
    isOpen:      false,
    isTyping:    false,
    userLat:     28.6315,     // Default: New Delhi
    userLng:     77.2167,
    batteryPct:  null,
    destLat:     null,
    destLng:     null,
    batteryKWh:  40.5,
    rangePerKWh: 7.0,
};

// ── Build HTML ──────────────────────────────────────────────────────────────
function buildChatbotWidget() {
    const widget = document.createElement("div");
    widget.id = "chatbot-widget-root";
    widget.innerHTML = `
        <!-- Trigger Button -->
        <button id="chatbot-trigger" title="Ask EV Assistant" aria-label="Open EV Chatbot">
            <span id="chatbot-trigger-icon">⚡</span>
        </button>

        <!-- Chat Panel -->
        <div id="chatbot-panel" class="hidden" role="dialog" aria-label="EV Assistant Chat">

            <!-- Header -->
            <div class="chat-header">
                <div class="chat-header-icon">🤖</div>
                <div class="chat-header-info">
                    <h4>EV Grid Assistant</h4>
                    <span>Live data · Powered by Gemini</span>
                </div>
                <button class="chat-close-btn" id="chat-close-btn" title="Close">✕</button>
            </div>

            <!-- Live stats bar -->
            <div class="chat-live-bar" id="chat-live-bar">
                <div class="live-stat">⚡ <strong id="lb-load">--</strong>%</div>
                <div class="live-stat">🔋 <strong id="lb-level">---</strong></div>
                <div class="live-stat">🏆 Window: <strong id="lb-window">--</strong></div>
                <div class="live-stat">🌿 Rate: <strong id="lb-rate">--</strong> kW</div>
            </div>

            <!-- Quick-action chips -->
            <div class="chat-chips">
                <button class="chat-chip" data-prompt="Should I charge my EV right now?">⚡ Charge now?</button>
                <button class="chat-chip" data-prompt="When is the best time to charge today?">🕐 Best time</button>
                <button class="chat-chip" data-prompt="Show me the nearest EV charging stations">🗺️ Stations</button>
                <button class="chat-chip" data-prompt="What is the current grid load?">📊 Grid load</button>
                <button class="chat-chip" data-prompt="Help me plan a trip — I need range info">🚗 Trip planner</button>
            </div>

            <!-- Vehicle info panel (hidden until needed) -->
            <div class="chat-vehicle-panel" id="chat-vehicle-panel">
                <div class="vehicle-row">
                    <label>🔋 Battery %</label>
                    <input type="number" id="chat-battery-pct" placeholder="e.g. 65" min="0" max="100">
                    <label>📍 Dest Lat</label>
                    <input type="number" id="chat-dest-lat" placeholder="e.g. 28.49" step="0.0001">
                    <label>Lng</label>
                    <input type="number" id="chat-dest-lng" placeholder="e.g. 77.08" step="0.0001">
                </div>
            </div>

            <!-- Messages -->
            <div id="chat-messages" aria-live="polite">
                <!-- Welcome message injected by JS -->
            </div>

            <!-- Input area -->
            <div class="chat-input-area">
                <textarea
                    id="chat-input"
                    placeholder="Ask about charging, range, stations…"
                    rows="1"
                    aria-label="Type your message"
                    maxlength="500"
                ></textarea>
                <button id="chat-send-btn" title="Send" aria-label="Send message" disabled>➤</button>
            </div>
        </div>
    `;
    document.body.appendChild(widget);
}

// ── DOM References ────────────────────────────────────────────────────────
let chatPanel, chatMessages, chatInput, chatSendBtn, chatTrigger;

function initDOMRefs() {
    chatPanel    = document.getElementById("chatbot-panel");
    chatMessages = document.getElementById("chat-messages");
    chatInput    = document.getElementById("chat-input");
    chatSendBtn  = document.getElementById("chat-send-btn");
    chatTrigger  = document.getElementById("chatbot-trigger");
}

// ── Panel Open / Close ──────────────────────────────────────────────────────
function openChat() {
    chatState.isOpen = true;
    chatPanel.classList.remove("hidden");
    document.getElementById("chatbot-trigger-icon").textContent = "✕";
    chatInput.focus();
    scrollToBottom();
}

function closeChat() {
    chatState.isOpen = false;
    chatPanel.classList.add("hidden");
    document.getElementById("chatbot-trigger-icon").textContent = "⚡";
}

function toggleChat() {
    chatState.isOpen ? closeChat() : openChat();
}

// ── Render helpers ────────────────────────────────────────────────────────
function appendMsg(role, text) {
    const isBot  = role === "bot";
    const avatar = isBot ? "🤖" : "👤";

    // Render markdown-ish: bold (**text**)
    const htmlText = text
        .replace(/\*\*(.*?)\*\*/g, "<strong>$1</strong>")
        .replace(/\*(.*?)\*/g,     "<em>$1</em>");

    const div = document.createElement("div");
    div.className = `chat-msg ${role}`;
    div.innerHTML = `
        <div class="msg-avatar">${avatar}</div>
        <div class="bubble">${htmlText}</div>
    `;
    chatMessages.appendChild(div);
    scrollToBottom();

    // Store in history
    chatState.history.push({ role: role === "bot" ? "assistant" : "user", text });
    return div;
}

function appendTyping() {
    const div = document.createElement("div");
    div.className = "chat-msg bot";
    div.id = "chat-typing";
    div.innerHTML = `
        <div class="msg-avatar">🤖</div>
        <div class="bubble typing-bubble">
            <div class="typing-dot"></div>
            <div class="typing-dot"></div>
            <div class="typing-dot"></div>
        </div>
    `;
    chatMessages.appendChild(div);
    scrollToBottom();
    return div;
}

function removeTyping() {
    const el = document.getElementById("chat-typing");
    if (el) el.remove();
}

function scrollToBottom() {
    chatMessages.scrollTop = chatMessages.scrollHeight;
}

// ── Live stats bar update ─────────────────────────────────────────────────
function updateLiveBar(gridData, recData) {
    const loadEl   = document.getElementById("lb-load");
    const levelEl  = document.getElementById("lb-level");
    const windowEl = document.getElementById("lb-window");
    const rateEl   = document.getElementById("lb-rate");

    if (gridData) {
        loadEl.textContent  = gridData.loadPercent ?? "--";
        levelEl.textContent = gridData.levelDisplay ?? "---";
        levelEl.style.color =
            gridData.level === "LOW"  ? "#10b981" :
            gridData.level === "HIGH" ? "#ef4444" : "#f59e0b";
    }
    if (recData) {
        windowEl.textContent = recData.nextOptimalWindow ?? "--";
        rateEl.textContent   = recData.recommendedRateKW?.toFixed(1) ?? "--";
    }
}

// ── Send message ──────────────────────────────────────────────────────────
async function sendMessage(text) {
    text = text.trim();
    if (!text || chatState.isTyping) return;

    // Read optional vehicle inputs
    const bpctEl = document.getElementById("chat-battery-pct");
    const dlatEl = document.getElementById("chat-dest-lat");
    const dlngEl = document.getElementById("chat-dest-lng");

    if (bpctEl && bpctEl.value) chatState.batteryPct = parseFloat(bpctEl.value);
    if (dlatEl && dlatEl.value) chatState.destLat    = parseFloat(dlatEl.value);
    if (dlngEl && dlngEl.value) chatState.destLng    = parseFloat(dlngEl.value);

    // Show user message
    appendMsg("user", text);
    chatInput.value = "";
    autoResizeTextarea();

    // UI state
    chatState.isTyping = true;
    chatSendBtn.disabled = true;
    const typingEl = appendTyping();

    try {
        const payload = {
            message:     text,
            history:     chatState.history.slice(-6),
            lat:         chatState.userLat,
            lng:         chatState.userLng,
            batteryPct:  chatState.batteryPct,
            destLat:     chatState.destLat,
            destLng:     chatState.destLng,
            batteryKWh:  chatState.batteryKWh,
            rangePerKWh: chatState.rangePerKWh,
        };

        const res  = await fetch(`${CHATBOT_API}/chat`, {
            method:  "POST",
            headers: { "Content-Type": "application/json" },
            body:    JSON.stringify(payload),
        });

        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const data = await res.json();

        removeTyping();
        appendMsg("bot", data.reply || "Sorry, I couldn't get a response.");
        updateLiveBar(data.gridData, data.recData);

        // Show trip result inline if present
        if (data.tripData) {
            showTripBadge(data.tripData);
        }
    } catch (err) {
        console.error("[Chatbot] Error:", err);
        removeTyping();
        appendMsg("bot",
            "⚠️ I'm having trouble connecting to the AI service. " +
            "Make sure the chatbot-service is running on port 5001.\n\n" +
            "Run: `python chatbot-service/chatbot.py`"
        );
    } finally {
        chatState.isTyping = false;
        chatSendBtn.disabled = false;
        chatInput.focus();
    }
}

// ── Trip badge (inline result card) ──────────────────────────────────────
function showTripBadge(tripData) {
    const canReach = tripData.canReach;
    const div = document.createElement("div");
    div.className = "chat-msg bot";
    div.innerHTML = `
        <div class="msg-avatar">🚗</div>
        <div class="bubble" style="background: ${canReach ? 'rgba(16,185,129,0.15)' : 'rgba(239,68,68,0.15)'}; border: 1px solid ${canReach ? 'rgba(16,185,129,0.3)' : 'rgba(239,68,68,0.3)'}; max-width:90%;">
            <strong>${canReach ? '✅ Can Reach Destination' : '❌ Insufficient Range'}</strong>
            <br><small style="color:#94a3b8;">
                Range: ${tripData.currentRangeKm} km &nbsp;|&nbsp; 
                Distance: ${tripData.distanceKm} km &nbsp;|&nbsp;
                Stations nearby: ${tripData.nearbyStationsCount}
            </small>
        </div>
    `;
    chatMessages.appendChild(div);
    scrollToBottom();
}


// ── Auto-resize textarea ──────────────────────────────────────────────────
function autoResizeTextarea() {
    chatInput.style.height = "auto";
    chatInput.style.height = Math.min(chatInput.scrollHeight, 100) + "px";
}

// ── Show vehicle panel when trip-related question typed ──────────────────
const TRIP_KEYWORDS = ["reach", "trip", "destination", "range", "battery", "travel", "far", "planner", "km"];

function checkShowVehiclePanel(text) {
    const lower = text.toLowerCase();
    const needsPanel = TRIP_KEYWORDS.some(k => lower.includes(k));
    const panel = document.getElementById("chat-vehicle-panel");
    if (needsPanel) {
        panel.classList.add("show");
    }
}

// ── Welcome message ───────────────────────────────────────────────────────
function showWelcome() {
    const hour = new Date().getHours();
    const greeting =
        hour < 12 ? "Good morning" :
        hour < 17 ? "Good afternoon" : "Good evening";
    appendMsg("bot",
        `${greeting}! ⚡ I'm your **EV Grid Assistant**.\n\n` +
        `I can help you with:\n` +
        `• **Charging advice** — is now a good time?\n` +
        `• **Grid load** — current & forecast\n` +
        `• **Trip planning** — can your battery reach the destination?\n` +
        `• **Nearest EV stations** — with availability & pricing\n\n` +
        `Ask me anything or tap a quick-action chip! 🔋`
    );
}

// ── Initialize ────────────────────────────────────────────────────────────
function initChatbot() {
    buildChatbotWidget();
    initDOMRefs();

    // Events
    chatTrigger.addEventListener("click", toggleChat);
    document.getElementById("chat-close-btn").addEventListener("click", closeChat);

    chatSendBtn.disabled = false;

    chatSendBtn.addEventListener("click", () => {
        const text = chatInput.value.trim();
        if (text) sendMessage(text);
    });

    chatInput.addEventListener("keydown", (e) => {
        if (e.key === "Enter" && !e.shiftKey) {
            e.preventDefault();
            const text = chatInput.value.trim();
            if (text) sendMessage(text);
        }
    });

    chatInput.addEventListener("input", () => {
        autoResizeTextarea();
        chatSendBtn.disabled = chatInput.value.trim() === "";
        checkShowVehiclePanel(chatInput.value);
    });

    // Quick-action chips
    document.querySelectorAll(".chat-chip").forEach(chip => {
        chip.addEventListener("click", () => {
            sendMessage(chip.dataset.prompt);
        });
    });

    // Fetch live data initially
    fetchAndUpdateLiveBar();

    // Show welcome
    showWelcome();

    // Periodically refresh live bar
    setInterval(fetchAndUpdateLiveBar, 60000);
}

async function fetchAndUpdateLiveBar() {
    try {
        const [grid, rec] = await Promise.all([
            fetch(`${API_BASE}/grid/current`).then(r => r.ok ? r.json() : null),
            fetch(`${API_BASE}/recommendation?charger=smart`).then(r => r.ok ? r.json() : null),
        ]);
        updateLiveBar(grid, rec);
    } catch (e) {
        console.warn("[Chatbot] Live bar update failed:", e);
    }
}

// Boot after DOM ready
if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initChatbot);
} else {
    initChatbot();
}
