/**
 * app.js - Main Dashboard Logic
 * Calls the Java backend REST API and updates the UI.
 */

const API_BASE = "http://localhost:4567/api";

// DOM Elements
const el = {
    loadGauge: document.getElementById('load-gauge'),
    currentLoadVal: document.getElementById('current-load-val'),
    statusLevel: document.getElementById('status-level'),
    statusDetail: document.getElementById('status-detail'),
    festivalBadge: document.getElementById('festival-badge'),
    festivalName: document.getElementById('festival-name'),
    
    alertBanner: document.getElementById('alert-banner'),
    alertMessage: document.getElementById('alert-message'),
    
    recIcon: document.getElementById('rec-icon'),
    recTitle: document.getElementById('rec-title'),
    recDesc: document.getElementById('rec-desc'),
    recRate: document.getElementById('rec-rate'),
    recWindow: document.getElementById('rec-window'),
    recBonus: document.getElementById('rec-bonus'),
    
    co2Saved: document.getElementById('co2-saved'),
    treesPlanted: document.getElementById('trees-planted'),
    userPoints: document.getElementById('user-points'),
    userTier: document.getElementById('user-tier-badge')
};

// Global State
let gaugeChart = null;
let forecastChart = null;
let map = null;
let markers = [];

// --- API Calls ---

async function fetchAPI(endpoint, options = {}) {
    try {
        const res = await fetch(`${API_BASE}${endpoint}`, options);
        if (!res.ok) throw new Error(`HTTP error! status: ${res.status}`);
        return await res.json();
    } catch (error) {
        console.error(`Error fetch ${endpoint}:`, error);
        return null;
    }
}

// 1. Grid Status and Alert
async function loadGridStatus() {
    const data = await fetchAPI('/grid/current');
    if (!data) return;
    
    // Update Gauge
    el.currentLoadVal.textContent = `${data.loadPercent.toFixed(1)}%`;
    el.statusLevel.textContent = data.levelDisplay;
    el.statusDetail.textContent = `${data.loadKW} kW / ${data.maxCapacityKW} kW`;
    
    // Change colors based on level
    let color = '#f59e0b'; // Medium
    if (data.level === 'LOW') color = '#10b981';
    else if (data.level === 'HIGH') color = '#ef4444';
    
    el.statusLevel.style.color = color;
    updateGaugeChart(data.loadPercent, color);
    
    // Festival
    if (data.isFestival) {
        el.festivalBadge.classList.remove('hidden');
        el.festivalName.textContent = data.festivalName;
    } else {
        el.festivalBadge.classList.add('hidden');
    }
    
    // Alerts
    if (data.alertLevel === 'HIGH' || data.alertLevel === 'CRITICAL') {
        el.alertBanner.classList.remove('hidden');
        el.alertMessage.textContent = data.alertMessage;
        el.alertBanner.style.backgroundColor = data.alertLevel === 'CRITICAL' ? 'rgba(239, 68, 68, 0.2)' : 'rgba(245, 158, 11, 0.2)';
        el.alertBanner.style.borderColor = data.alertLevel === 'CRITICAL' ? '#ef4444' : '#f59e0b';
        el.alertBanner.style.color = data.alertLevel === 'CRITICAL' ? '#fca5a5' : '#fcd34d';
    } else {
        el.alertBanner.classList.add('hidden');
    }
}

// 2. Charging Recommendation
async function loadRecommendation() {
    const data = await fetchAPI('/recommendation?charger=smart');
    if (!data) return;
    
    if (data.shouldChargeNow) {
        el.recIcon.textContent = "✅";
        el.recTitle.textContent = "Charge Now";
        el.recTitle.style.color = "#10b981";
    } else {
        el.recIcon.textContent = data.currentLevel === 'HIGH' ? "🛑" : "⏳";
        el.recTitle.textContent = data.currentLevel === 'HIGH' ? "Delay Charging" : "Wait to Charge";
        el.recTitle.style.color = data.currentLevel === 'HIGH' ? "#ef4444" : "#f59e0b";
    }
    
    el.recDesc.textContent = data.advice;
    el.recRate.textContent = `${data.recommendedRateKW.toFixed(1)} kW`;
    el.recWindow.textContent = data.nextOptimalWindow;
    el.recBonus.textContent = `+${data.estimatedGreenPointsBonus}`;
}

// 3. User Data & CO2
async function loadUserData() {
    const data = await fetchAPI('/user/U001');
    if (!data) return;
    
    el.userPoints.innerHTML = `<span class="star">⭐</span> ${data.greenPoints} pts`;
    el.userTier.textContent = data.tier;
    
    const co2 = await fetchAPI('/co2');
    if (co2) {
        el.co2Saved.textContent = co2.totalCO2SavedKg;
        el.treesPlanted.textContent = co2.equivalentTrees;
    }
}

// 4. Forecast Chart
async function loadForecast() {
    const data = await fetchAPI('/grid/forecast?hours=24');
    if (!data) return;
    
    const labels = data.map(d => {
        const dt = new Date(d.timestamp);
        return `${dt.getHours()}:00`;
    });
    
    const values = data.map(d => d.loadPercent);
    const colors = data.map(d => {
        if (d.level === 'LOW') return '#10b981';
        if (d.level === 'HIGH') return '#ef4444';
        return '#f59e0b';
    });
    
    const ctx = document.getElementById('forecast-chart').getContext('2d');
    
    if (forecastChart) forecastChart.destroy();
    
    forecastChart = new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels,
            datasets: [{
                label: 'Grid Load %',
                data: values,
                borderColor: '#3b82f6',
                backgroudColor: 'rgba(59, 130, 246, 0.1)',
                borderWidth: 2,
                pointBackgroundColor: colors,
                pointRadius: 4,
                tension: 0.4,
                fill: true
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: { beginAtZero: true, max: 100, grid: { color: 'rgba(255,255,255,0.05)' } },
                x: { grid: { display: false } }
            },
            plugins: {
                legend: { display: false }
            }
        }
    });
}

// 5. Heatmap
async function loadHeatmap() {
    const data = await fetchAPI('/heatmap');
    if (!data) return;
    
    const container = document.getElementById('heatmap-container');
    container.innerHTML = '';
    
    // Add hour headers (top row)
    container.innerHTML += `<div></div>`; // Empty top-left
    for(let h = 0; h < 24; h++) {
        container.innerHTML += `<div style="text-align:center; color:#64748b;">${h}</div>`;
    }
    
    // Add rows
    const days = ["Mon","Tue","Wed","Thu","Fri","Sat","Sun"];
    for (let d = 0; d < 7; d++) {
        // Day label
        container.innerHTML += `<div class="hm-label">${days[d]}</div>`;
        
        // Hour cells
        for (let h = 0; h < 24; h++) {
            const cellData = data.find(x => x.dayIndex === d && x.hour === h);
            const val = cellData ? cellData.loadPercent : 0;
            
            // Color interpolation (Green -> Yellow -> Red based on load%)
            let bg = '#10b981'; // LOW
            if (val > 70) bg = '#ef4444'; // HIGH
            else if (val > 40) bg = '#f59e0b'; // MED
            
            // Add opacity based on intensity
            const opacity = 0.3 + (val / 100) * 0.7;
            
            container.innerHTML += `<div class="hm-cell" style="background-color: ${bg}; opacity: ${opacity};" title="${days[d]} ${h}:00 - Load: ${val}%"></div>`;
        }
    }
}

// 6. Map and Stations
async function initMap() {
    // Center roughly on India
    map = L.map('map').setView([22.5, 79.0], 5);
    
    // Dark theme map tiles
    L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    }).addTo(map);
    
    // Load Stations
    const stations = await fetchAPI('/stations?lat=22.5&lng=79.0&radius=5000'); // large radius to get all
    if (!stations) return;
    
    stations.forEach(s => {
        let color = '#3b82f6'; // AC Slow
        if (s.type === 'DC_FAST') color = '#ef4444';
        else if (s.type === 'AC_FAST') color = '#f59e0b';
        
        const circle = L.circleMarker([s.lat, s.lng], {
            radius: 6,
            fillColor: color,
            color: '#fff',
            weight: 1,
            opacity: 1,
            fillOpacity: 0.8
        }).addTo(map);
        
        circle.bindPopup(`
            <b style="color:black">${s.name}</b><br>
            <span style="color:black">Type: ${s.type} (${s.speedKW} kW)</span><br>
            <span style="color:black">Ports Available: ${s.availablePorts}/${s.totalPorts}</span><br>
            <span style="color:black">₹${s.pricePerKWh}/KWh</span>
        `);
        
        markers.push(circle);
    });
}

// 7. Range Planner
document.getElementById('plan-route-btn').addEventListener('click', async () => {
    const lat = document.getElementById('dest-lat').value;
    const lng = document.getElementById('dest-lng').value;
    const btn = document.getElementById('plan-route-btn');
    const resultDiv = document.getElementById('planner-result');
    
    btn.textContent = "Planning...";
    btn.disabled = true;
    
    try {
        const body = {
            currentLat: 28.6315, // Delhi (demo start)
            currentLng: 77.2167,
            destLat: parseFloat(lat),
            destLng: parseFloat(lng),
            currentChargeKWh: 28.0, // demo
            batteryKWh: 40.5
        };
        
        const res = await fetch(`${API_BASE}/range`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        
        const data = await res.json();
        
        resultDiv.classList.remove('hidden');
        resultDiv.style.borderLeftColor = data.canReach ? '#10b981' : '#ef4444';
        
        let html = `
            <h4 style="margin-bottom: 5px; color: ${data.canReach ? '#10b981' : '#ef4444'}">
                ${data.canReach ? '✅ Trip Possible' : '❌ Insufficient Charge'}
            </h4>
            <p style="font-size: 0.9rem; margin-bottom: 10px;">${data.message}</p>
            <div style="font-size: 0.85rem; color: #94a3b8;">
                Distance: ~${data.distanceKm} km <br>
                Current Range: ${data.currentRangeKm} km
            </div>
        `;
        
        if (data.nearbyStationsCount > 0) {
            html += `<h5 style="margin-top: 10px; color:white;">Nearby Stations (${data.nearbyStationsCount})</h5>`;
            data.nearbyStations.forEach(s => {
                html += `<div style="font-size: 0.8rem; margin-top:3px; color:#cbd5e1;">• ${s.name} (${s.distanceKm} km) - ${s.type}</div>`;
            });
        }
        
        resultDiv.innerHTML = html;
        
    } catch(err) {
        resultDiv.classList.remove('hidden');
        resultDiv.innerHTML = `<p style="color:#ef4444">Error calculating route.</p>`;
    } finally {
        btn.textContent = "Check Feasibility";
        btn.disabled = false;
    }
});


// Charts Helpers Worker
function updateGaugeChart(value, color) {
    const ctx = el.loadGauge.getContext('2d');
    
    if (gaugeChart) gaugeChart.destroy();
    
    gaugeChart = new Chart(ctx, {
        type: 'doughnut',
        data: {
            datasets: [{
                data: [value, 100 - value],
                backgroundColor: [color, 'rgba(255,255,255,0.05)'],
                borderWidth: 0,
                cutout: '75%',
                circumference: 180,
                rotation: -90
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: { tooltip: { enabled: false }, legend: { display: false } },
            animation: { animateScale: true, animateRotate: true }
        }
    });
}

// Tab Switching Logic
document.querySelectorAll('.tab-btn').forEach(btn => {
    btn.addEventListener('click', (e) => {
        // Remove active from all
        document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
        document.querySelectorAll('.tab-pane').forEach(p => p.classList.add('hidden'));
        
        // Add active to clicked
        const targetId = e.target.getAttribute('data-target');
        e.target.classList.add('active');
        document.getElementById(targetId).classList.remove('hidden');
        
        // Redraw map if needed (leaflet bug)
        if (targetId === 'tab-map' && map) {
            setTimeout(() => map.invalidateSize(), 100);
        }
    });
});

// Initialization
document.addEventListener('DOMContentLoaded', () => {
    // Only run if on dashboard
    if (document.body.classList.contains('dashboard-page')) {
        loadGridStatus();
        loadRecommendation();
        loadUserData();
        loadForecast();
        loadHeatmap();
        initMap();
        
        // Auto refresh every 5 minutes
        setInterval(() => {
            loadGridStatus();
            loadRecommendation();
        }, 300000);
    }
});
